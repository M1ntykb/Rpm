package org.dromara.rpm.service.support;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * RPM 流程变量装配：承担组织、是否跳过组织负责人审批。
 */
@Component
@RequiredArgsConstructor
public class RpmWorkflowVariableSupport {

    public static final String VAR_UNDERTAKING_DEPT_ID = "undertakingDeptId";
    public static final String VAR_SKIP_DEPT_LEADER = "skipDeptLeader";

    private final RpmSysUserDeptMasterHelper sysUserDeptMasterHelper;

    /**
     * 写入 v2 拓扑所需变量。
     * <ul>
     *   <li>{@code undertakingDeptId}：优先申请/项目承担组织，否则当前登录主组织</li>
     *   <li>{@code skipDeptLeader}：发起人已是该组织负责人则为 {@code "1"}，否则 {@code "0"}</li>
     * </ul>
     * <p>组织负责人查询经 {@link RpmSysUserDeptMasterHelper} 走主库新事务，避免外层
     * RPM {@code @DS("slave")} 事务把 {@code sys_user_dept} 打到从库。</p>
     */
    public void putDeptRouteVars(Map<String, Object> vars, Long undertakingDeptId) {
        Long deptId = ObjectUtil.defaultIfNull(undertakingDeptId, LoginHelper.getDeptId());
        vars.put(VAR_UNDERTAKING_DEPT_ID, deptId);

        boolean skip = false;
        Long userId = LoginHelper.getUserId();
        if (ObjectUtil.isNotNull(deptId) && ObjectUtil.isNotNull(userId)) {
            List<Long> leaderIds = sysUserDeptMasterHelper.selectDeptLeaderIdsById(deptId);
            skip = CollUtil.isNotEmpty(leaderIds) && leaderIds.contains(userId);
        }
        vars.put(VAR_SKIP_DEPT_LEADER, skip ? "1" : "0");
    }

    public void putDeptRouteVars(Map<String, Object> vars, RpmProject project) {
        Long deptId = project == null ? null : project.getUndertakingDeptId();
        putDeptRouteVars(vars, deptId);
    }
}
