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
import java.util.function.Supplier;

/**
 * 按配置向多个消息通道并行投递（单通道失败不阻断其余通道）。
 */
@Slf4j
@Service
public class RpmMessageDispatchService {

    public static final String BIZ_PERIOD_REMIND = "RPM_PERIOD_REMIND";
    public static final String BIZ_ANNOUNCEMENT = "RPM_ANNOUNCEMENT";
    public static final String BIZ_MILESTONE_REMIND = "RPM_MILESTONE_REMIND";
    public static final String BIZ_BUDGET_WARN = "RPM_BUDGET_WARN";
    public static final String BIZ_APPROVAL_URGE = "RPM_APPROVAL_URGE";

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
        return resolveChannels(messageProperties.getPeriodRemind()::getChannels).stream()
            .anyMatch(RpmMessageChannel::isAvailable);
    }

    public boolean isAnnouncementEnabled() {
        return resolveChannels(messageProperties.getAnnouncement()::getChannels).stream()
            .anyMatch(RpmMessageChannel::isAvailable);
    }

    public boolean isMilestoneRemindEnabled() {
        return resolveChannels(messageProperties.getMilestoneRemind()::getChannels).stream()
            .anyMatch(RpmMessageChannel::isAvailable);
    }

    public boolean isBudgetWarnEnabled() {
        return resolveChannels(messageProperties.getBudgetWarn()::getChannels).stream()
            .anyMatch(RpmMessageChannel::isAvailable);
    }

    public boolean isApprovalUrgeEnabled() {
        return resolveChannels(messageProperties.getApprovalUrge()::getChannels).stream()
            .anyMatch(RpmMessageChannel::isAvailable);
    }

    public List<RpmMessageChannelStatusVo> listPeriodRemindChannelStatuses() {
        return listChannelStatuses(messageProperties.getPeriodRemind()::getChannels);
    }

    public void dispatchPeriodRemind(List<Long> userIds, String message) {
        dispatch(BIZ_PERIOD_REMIND, "月度填报提醒", userIds, message,
            messageProperties.getPeriodRemind()::getChannels);
    }

    public List<RpmMessageChannelDispatchResultVo> dispatchPeriodRemindWithResults(List<Long> userIds, String message) {
        return dispatchWithResults(BIZ_PERIOD_REMIND, "月度填报提醒", userIds, message,
            messageProperties.getPeriodRemind()::getChannels);
    }

    public void dispatchAnnouncement(List<Long> userIds, String message) {
        dispatch(BIZ_ANNOUNCEMENT, "公告通知", userIds, message,
            messageProperties.getAnnouncement()::getChannels);
    }

    public void dispatchMilestoneRemind(List<Long> userIds, String message) {
        dispatch(BIZ_MILESTONE_REMIND, "里程碑临期提醒", userIds, message,
            messageProperties.getMilestoneRemind()::getChannels);
    }

    public void dispatchBudgetWarn(List<Long> userIds, String subject, String message) {
        dispatch(BIZ_BUDGET_WARN, subject, userIds, message,
            messageProperties.getBudgetWarn()::getChannels);
    }

    public void dispatchApprovalUrge(List<Long> userIds, String subject, String message) {
        dispatch(BIZ_APPROVAL_URGE, subject, userIds, message,
            messageProperties.getApprovalUrge()::getChannels);
    }

    private void dispatch(String bizType, String subject, List<Long> userIds, String message,
                          Supplier<List<String>> channelCodes) {
        RpmMessageDispatchRequest request = RpmMessageDispatchRequest.builder()
            .bizType(bizType)
            .subject(subject)
            .message(message)
            .userIds(userIds)
            .build();
        for (RpmMessageChannel channel : resolveChannels(channelCodes)) {
            if (!channel.isAvailable()) {
                continue;
            }
            try {
                channel.send(request);
            } catch (Exception ex) {
                log.error("[rpm-msg] channel={} bizType={} dispatch failed: {}",
                    channel.type(), bizType, ex.getMessage(), ex);
            }
        }
    }

    private List<RpmMessageChannelDispatchResultVo> dispatchWithResults(
        String bizType, String subject, List<Long> userIds, String message,
        Supplier<List<String>> channelCodes) {
        Set<RpmMessageChannelType> configuredTypes = resolveConfiguredTypes(channelCodes);
        List<RpmMessageChannelDispatchResultVo> results = new ArrayList<>();
        for (RpmMessageChannel channel : resolveChannels(channelCodes)) {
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
                channel.send(RpmMessageDispatchRequest.builder()
                    .bizType(bizType)
                    .subject(subject)
                    .message(message)
                    .userIds(userIds)
                    .build());
                result.setSuccess(true);
            } catch (Exception ex) {
                log.error("[rpm-msg] channel={} bizType={} dispatch failed: {}",
                    channel.type(), bizType, ex.getMessage(), ex);
                result.setSuccess(false);
                result.setErrorMessage(ex.getMessage());
            }
            results.add(result);
        }
        return results;
    }

    private List<RpmMessageChannelStatusVo> listChannelStatuses(Supplier<List<String>> channelCodes) {
        Set<RpmMessageChannelType> configuredTypes = resolveConfiguredTypes(channelCodes);
        return channelMap.values().stream()
            .sorted(Comparator.comparing(ch -> ch.type().name()))
            .map(channel -> toStatusVo(channel, configuredTypes.contains(channel.type())))
            .toList();
    }

    private RpmMessageChannelStatusVo toStatusVo(RpmMessageChannel channel, boolean configured) {
        RpmMessageChannelStatusVo vo = new RpmMessageChannelStatusVo();
        vo.setChannel(channel.type().name());
        vo.setConfigured(configured);
        vo.setAvailable(channel.isAvailable());
        vo.setUnavailableReason(channel.isAvailable() ? null : channel.unavailableReason());
        return vo;
    }

    private Set<RpmMessageChannelType> resolveConfiguredTypes(Supplier<List<String>> channelCodes) {
        List<String> codes = channelCodes.get();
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

    private List<RpmMessageChannel> resolveChannels(Supplier<List<String>> channelCodes) {
        List<String> codes = channelCodes.get();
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
