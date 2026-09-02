package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmUserNotifyPreferenceVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户通知偏好（按业务类型开关站内信/SSE；无记录 = 开启）
 */
public interface IRpmUserNotifyPreferenceService {

    /** 我的偏好列表（未设置过的 bizType 以默认开启返回） */
    List<RpmUserNotifyPreferenceVo> listMy();

    /** 保存我对某业务类型的开关 */
    void saveMy(String bizType, boolean enabled);

    /** 单个用户某业务类型是否接收（无记录 = true） */
    boolean isEnabled(Long userId, String bizType);

    /** 批量判定：返回 userIds 中对 bizType 开启的用户（无记录 = 开启） */
    Set<Long> filterEnabled(String bizType, Collection<Long> userIds);

    /** 当前租户下某业务类型的全部「关闭」映射：userId -> false */
    Map<Long, Boolean> disabledMap(String bizType, String tenantId);
}
