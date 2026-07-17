package org.dromara.workflow.rule;

import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.DeptService;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.springframework.stereotype.Component;

/**
 * spel表达式规则组件
 * <p>
 *     通过该组件统一管理流程定义中的spel表达式
 * </p>
 *
 * @author Michelle.Chung
 */
@ConditionalOnEnable
@Slf4j
@Component
@RequiredArgsConstructor
public class SpelRuleComponent {

    private final DeptService deptService;

    /**
     * 通过组织 id 获取组织负责人（优先 sys_user_dept.is_leader，回退 sys_dept.leader）。
     * <p>RPM v2 节点 permission_flag 使用 {@code #undertakingDeptId}；历史 spel 仍可用 {@code #initiatorDeptId}。</p>
     */
    public Long selectDeptLeaderById(Long initiatorDeptId) {
        Long leaderId = deptService.selectDeptLeaderById(initiatorDeptId);
        if (ObjectUtil.isNull(leaderId)) {
            throw new ServiceException("当前部门未设置负责人，请联系管理员操作。");
        }
        return leaderId;
    }

}
