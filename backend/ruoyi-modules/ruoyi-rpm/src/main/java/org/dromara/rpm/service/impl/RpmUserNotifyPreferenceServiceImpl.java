package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmUserNotifyPreference;
import org.dromara.rpm.domain.vo.RpmUserNotifyPreferenceVo;
import org.dromara.rpm.mapper.RpmUserNotifyPreferenceMapper;
import org.dromara.rpm.service.IRpmUserNotifyPreferenceService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户通知偏好：按业务类型开关站内信/SSE；无记录视为开启。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmUserNotifyPreferenceServiceImpl implements IRpmUserNotifyPreferenceService {

    /** 偏好可选的业务类型白名单（防任意字符串写库） */
    private static final Set<String> SUPPORTED_BIZ_TYPES = Set.of(
        RpmMessageBizTypes.ANNOUNCEMENT,
        RpmMessageBizTypes.MILESTONE_REMIND,
        RpmMessageBizTypes.PERIOD_REMIND,
        RpmMessageBizTypes.BUDGET_WARN,
        RpmMessageBizTypes.APPROVAL_URGE);

    private final RpmUserNotifyPreferenceMapper preferenceMapper;

    @Override
    public List<RpmUserNotifyPreferenceVo> listMy() {
        Long userId = LoginHelper.getUserId();
        List<RpmUserNotifyPreference> rows = preferenceMapper.selectList(
            Wrappers.<RpmUserNotifyPreference>lambdaQuery().eq(RpmUserNotifyPreference::getUserId, userId));
        Map<String, Boolean> saved = new HashMap<>();
        for (RpmUserNotifyPreference row : rows) {
            saved.put(row.getBizType(), !"0".equals(row.getEnabled()));
        }
        List<RpmUserNotifyPreferenceVo> result = new ArrayList<>(SUPPORTED_BIZ_TYPES.size());
        for (String bizType : SUPPORTED_BIZ_TYPES) {
            RpmUserNotifyPreferenceVo vo = new RpmUserNotifyPreferenceVo();
            vo.setBizType(bizType);
            vo.setEnabled(saved.getOrDefault(bizType, Boolean.TRUE));
            result.add(vo);
        }
        return result;
    }

    @Override
    public void saveMy(String bizType, boolean enabled) {
        if (!SUPPORTED_BIZ_TYPES.contains(bizType)) {
            throw new IllegalArgumentException("不支持的通知业务类型");
        }
        Long userId = LoginHelper.getUserId();
        String tenantId = TenantHelper.getTenantId();
        Date now = new Date();
        RpmUserNotifyPreference existing = preferenceMapper.selectOne(
            Wrappers.<RpmUserNotifyPreference>lambdaQuery()
                .eq(RpmUserNotifyPreference::getUserId, userId)
                .eq(RpmUserNotifyPreference::getBizType, bizType)
                .last("limit 1"));
        if (existing == null) {
            RpmUserNotifyPreference row = new RpmUserNotifyPreference();
            row.setTenantId(StringUtils.isBlank(tenantId) ? "000000" : tenantId);
            row.setUserId(userId);
            row.setBizType(bizType);
            row.setEnabled(enabled ? "1" : "0");
            row.setCreateTime(now);
            row.setUpdateTime(now);
            preferenceMapper.insert(row);
        } else {
            existing.setEnabled(enabled ? "1" : "0");
            existing.setUpdateTime(now);
            preferenceMapper.updateById(existing);
        }
    }

    @Override
    public boolean isEnabled(Long userId, String bizType) {
        if (userId == null || StringUtils.isBlank(bizType)) {
            return true;
        }
        String enabled = preferenceMapper.selectObjs(Wrappers.<RpmUserNotifyPreference>lambdaQuery()
                .select(RpmUserNotifyPreference::getEnabled)
                .eq(RpmUserNotifyPreference::getUserId, userId)
                .eq(RpmUserNotifyPreference::getBizType, bizType)
                .last("limit 1"))
            .stream().findFirst().map(String::valueOf).orElse(null);
        return enabled == null || !"0".equals(enabled);
    }

    @Override
    public Set<Long> filterEnabled(String bizType, Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Set.of();
        }
        // 关闭记录通常远少于收件人：查出这些用户中的关闭者，再做差集
        List<RpmUserNotifyPreference> disabled = preferenceMapper.selectList(
            Wrappers.<RpmUserNotifyPreference>lambdaQuery()
                .eq(RpmUserNotifyPreference::getBizType, bizType)
                .eq(RpmUserNotifyPreference::getEnabled, "0")
                .in(RpmUserNotifyPreference::getUserId, userIds));
        Set<Long> disabledIds = new HashSet<>();
        for (RpmUserNotifyPreference row : disabled) {
            disabledIds.add(row.getUserId());
        }
        Set<Long> result = new HashSet<>(userIds);
        result.removeAll(disabledIds);
        return result;
    }

    @Override
    public Map<Long, Boolean> disabledMap(String bizType, String tenantId) {
        List<RpmUserNotifyPreference> disabled = preferenceMapper.selectList(
            Wrappers.<RpmUserNotifyPreference>lambdaQuery()
                .eq(RpmUserNotifyPreference::getTenantId, StringUtils.isBlank(tenantId) ? "000000" : tenantId)
                .eq(RpmUserNotifyPreference::getBizType, bizType)
                .eq(RpmUserNotifyPreference::getEnabled, "0"));
        Map<Long, Boolean> map = new HashMap<>();
        for (RpmUserNotifyPreference row : disabled) {
            map.put(row.getUserId(), Boolean.FALSE);
        }
        return map;
    }
}
