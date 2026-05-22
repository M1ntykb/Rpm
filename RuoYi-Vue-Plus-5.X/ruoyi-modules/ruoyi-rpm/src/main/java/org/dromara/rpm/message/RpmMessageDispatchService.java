package org.dromara.rpm.message;

import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.config.RpmMessageProperties;
import org.dromara.rpm.domain.vo.RpmMessageChannelDispatchResultVo;
import org.dromara.rpm.domain.vo.RpmMessageChannelStatusVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 按配置向多个消息通道并行投递（单通道失败不阻断其余通道）。
 */
@Slf4j
@Service
public class RpmMessageDispatchService {

    public static final String BIZ_PERIOD_REMIND = "RPM_PERIOD_REMIND";

    private final RpmMessageProperties messageProperties;
    private final Map<RpmMessageChannelType, RpmMessageChannel> channelMap;

    public RpmMessageDispatchService(RpmMessageProperties messageProperties, List<RpmMessageChannel> channels) {
        this.messageProperties = messageProperties;
        this.channelMap = new EnumMap<>(RpmMessageChannelType.class);
        for (RpmMessageChannel channel : channels) {
            this.channelMap.put(channel.type(), channel);
        }
    }

    public boolean isPeriodRemindEnabled() {
        return resolvePeriodRemindChannels().stream().anyMatch(RpmMessageChannel::isAvailable);
    }

    public List<RpmMessageChannelStatusVo> listPeriodRemindChannelStatuses() {
        Set<RpmMessageChannelType> configuredTypes = resolveConfiguredPeriodRemindChannelTypes();
        return channelMap.values().stream()
            .sorted(Comparator.comparing(ch -> ch.type().name()))
            .map(channel -> toStatusVo(channel, configuredTypes.contains(channel.type())))
            .toList();
    }

    public void dispatchPeriodRemind(List<Long> userIds, String message) {
        RpmMessageDispatchRequest request = buildPeriodRemindRequest(userIds, message);
        dispatchToPeriodRemindChannels(request);
    }

    public List<RpmMessageChannelDispatchResultVo> dispatchPeriodRemindWithResults(List<Long> userIds, String message) {
        RpmMessageDispatchRequest request = buildPeriodRemindRequest(userIds, message);
        return dispatchToPeriodRemindChannelsWithResults(request);
    }

    private RpmMessageDispatchRequest buildPeriodRemindRequest(List<Long> userIds, String message) {
        return RpmMessageDispatchRequest.builder()
            .bizType(BIZ_PERIOD_REMIND)
            .subject("月度填报提醒")
            .message(message)
            .userIds(userIds)
            .build();
    }

    private void dispatchToPeriodRemindChannels(RpmMessageDispatchRequest request) {
        for (RpmMessageChannel channel : resolvePeriodRemindChannels()) {
            if (!channel.isAvailable()) {
                continue;
            }
            try {
                channel.send(request);
            } catch (Exception ex) {
                log.error("[rpm-msg] channel={} dispatch failed: {}", channel.type(), ex.getMessage(), ex);
            }
        }
    }

    private List<RpmMessageChannelDispatchResultVo> dispatchToPeriodRemindChannelsWithResults(
        RpmMessageDispatchRequest request) {
        Set<RpmMessageChannelType> configuredTypes = resolveConfiguredPeriodRemindChannelTypes();
        List<RpmMessageChannelDispatchResultVo> results = new ArrayList<>();
        for (RpmMessageChannel channel : resolvePeriodRemindChannels()) {
            RpmMessageChannelDispatchResultVo result = new RpmMessageChannelDispatchResultVo();
            result.setChannel(channel.type().name());
            result.setConfigured(configuredTypes.contains(channel.type()));
            if (!channel.isAvailable()) {
                result.setAttempted(false);
                result.setSuccess(false);
                result.setErrorMessage(channel.unavailableReason());
                results.add(result);
                continue;
            }
            result.setAttempted(true);
            try {
                channel.send(request);
                result.setSuccess(true);
            } catch (Exception ex) {
                log.error("[rpm-msg] channel={} dispatch failed: {}", channel.type(), ex.getMessage(), ex);
                result.setSuccess(false);
                result.setErrorMessage(ex.getMessage());
            }
            results.add(result);
        }
        return results;
    }

    private RpmMessageChannelStatusVo toStatusVo(RpmMessageChannel channel, boolean configured) {
        RpmMessageChannelStatusVo vo = new RpmMessageChannelStatusVo();
        vo.setChannel(channel.type().name());
        vo.setConfigured(configured);
        vo.setAvailable(channel.isAvailable());
        vo.setUnavailableReason(channel.isAvailable() ? null : channel.unavailableReason());
        return vo;
    }

    private Set<RpmMessageChannelType> resolveConfiguredPeriodRemindChannelTypes() {
        List<String> codes = messageProperties.getPeriodRemind().getChannels();
        if (codes == null || codes.isEmpty()) {
            return Set.of();
        }
        Set<RpmMessageChannelType> types = new HashSet<>();
        for (String code : codes) {
            RpmMessageChannelType type = RpmMessageChannelType.fromCode(code);
            if (type != null) {
                types.add(type);
            }
        }
        return types;
    }

    private List<RpmMessageChannel> resolvePeriodRemindChannels() {
        List<String> codes = messageProperties.getPeriodRemind().getChannels();
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return codes.stream()
            .map(RpmMessageChannelType::fromCode)
            .filter(type -> type != null && channelMap.containsKey(type))
            .map(channelMap::get)
            .toList();
    }
}
