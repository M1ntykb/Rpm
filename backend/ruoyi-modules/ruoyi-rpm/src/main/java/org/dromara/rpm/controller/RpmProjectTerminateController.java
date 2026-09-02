package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmBatchApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateRestoreBo;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.dromara.rpm.domain.vo.RpmProjectTerminateVo;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTerminateService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/**
 * 项目终止申请
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/terminate")
public class RpmProjectTerminateController extends BaseController {

    private final IRpmProjectTerminateService terminateService;
    private final IRpmProjectService projectService;

    @SaCheckPermission("rpm:terminate:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectTerminateVo> list(@Validated(QueryGroup.class) RpmProjectTerminateBo bo, PageQuery pageQuery) {
        return terminateService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:terminate:query")
    @GetMapping("/{terminateId}")
    public R<RpmProjectTerminateVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long terminateId) {
        return R.ok(terminateService.queryById(terminateId));
    }

    @SaCheckPermission("rpm:terminate:add")
    @Log(title = "项目终止申请", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> submit(@Validated(AddGroup.class) @RequestBody RpmProjectTerminateBo bo) {
        return toAjax(terminateService.submitByBo(bo));
    }

    @SaCheckPermission("rpm:terminate:approve")
    @Log(title = "项目终止审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve")
    public R<Void> approve(@Validated @RequestBody RpmProjectTerminateApproveBo bo) {
        return toAjax(terminateService.approveByBo(bo));
    }

    /**
     * 批量审批（逐条容错：单条失败不影响其余；Controller 层循环调用使每条走独立事务）
     */
    @SaCheckPermission("rpm:terminate:approve")
    @Log(title = "项目终止批量审批", businessType = BusinessType.UPDATE)
    @PutMapping("/batchApprove")
    public R<RpmBatchApproveResultVo> batchApprove(@Validated @RequestBody RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmBatchApproveResultVo result = new RpmBatchApproveResultVo();
        result.setTotalCount(bo.getIds().size());
        for (Long id : bo.getIds()) {
            try {
                RpmProjectTerminateApproveBo single = new RpmProjectTerminateApproveBo();
                single.setTerminateId(id);
                single.setApproved(bo.getApproved());
                single.setApproveRemark(bo.getApproveRemark());
                terminateService.approveByBo(single);
                result.addSuccess();
            } catch (Exception ex) {
                result.addFailure(id, ex.getMessage());
            }
        }
        return R.ok(result);
    }

    /**
     * 科研管理员将已终止项目恢复为在研（产品口径：终止为终态但可逆，业务数据保留）
     */
    @SaCheckPermission("rpm:terminate:approve")
    @Log(title = "恢复在研", businessType = BusinessType.UPDATE)
    @PutMapping("/restore/{projectId}")
    public R<Void> restore(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        @RequestBody(required = false) RpmProjectTerminateRestoreBo bo) {
        String remark = bo != null ? bo.getRestoreRemark() : null;
        return toAjax(projectService.restoreFromTerminate(projectId, remark, LoginHelper.getUserId()));
    }
}
