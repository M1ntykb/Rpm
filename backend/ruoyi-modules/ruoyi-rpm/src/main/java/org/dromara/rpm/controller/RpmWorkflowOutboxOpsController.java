package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.TenantConstants;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmWorkflowOutboxAdminVo;
import org.dromara.rpm.service.IRpmWorkflowOutboxOpsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作流 Outbox 运维（超管或科研管理员 rpm_admin）。
 * <p>列表与回执不含 last_error / payload_json，避免内部异常经 API 泄漏。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/workflow/outbox")
public class RpmWorkflowOutboxOpsController extends BaseController {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final IRpmWorkflowOutboxOpsService outboxOpsService;

    @SaCheckRole(value = {TenantConstants.SUPER_ADMIN_ROLE_KEY, ROLE_RPM_ADMIN}, mode = SaMode.OR)
    @GetMapping("/dead")
    public TableDataInfo<RpmWorkflowOutboxAdminVo> deadList(PageQuery pageQuery) {
        return outboxOpsService.listDead(pageQuery);
    }

    /**
     * 人工重试：待发送、失败或死信命令重新投递，默认重置 attempt_count。
     * 已有关联实例时仅恢复业务回写，不重复起流。
     */
    @SaCheckRole(value = {TenantConstants.SUPER_ADMIN_ROLE_KEY, ROLE_RPM_ADMIN}, mode = SaMode.OR)
    @Log(title = "工作流Outbox重放", businessType = BusinessType.UPDATE)
    @PostMapping("/{outboxId}/replay")
    public R<RpmWorkflowOutboxAdminVo> replay(
        @NotNull(message = "Outbox主键不能为空") @PathVariable Long outboxId,
        @RequestParam(defaultValue = "true") boolean resetAttemptCount) {
        return R.ok(outboxOpsService.replay(outboxId, resetAttemptCount));
    }

    /**
     * 死信业务回退：预申报回草稿、正式申报回预申报+筹备、升类回草稿，并释放幂等键。
     */
    @SaCheckRole(value = {TenantConstants.SUPER_ADMIN_ROLE_KEY, ROLE_RPM_ADMIN}, mode = SaMode.OR)
    @Log(title = "工作流Outbox业务回退", businessType = BusinessType.UPDATE)
    @PostMapping("/{outboxId}/revert-business")
    public R<RpmWorkflowOutboxAdminVo> revertBusiness(
        @NotNull(message = "Outbox主键不能为空") @PathVariable Long outboxId) {
        return R.ok(outboxOpsService.revertBusiness(outboxId));
    }
}
