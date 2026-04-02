package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmApprovalManageBo;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.domain.vo.RpmApprovalManageVo;
import org.dromara.rpm.domain.vo.RpmProjectApprovalVo;
import org.dromara.rpm.service.IRpmApprovalManageService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 审批管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/approval/manage")
public class RpmApprovalManageController extends BaseController {

    private final IRpmApprovalManageService approvalManageService;

    @SaCheckPermission("rpm:approval:list")
    @GetMapping("/list")
    public TableDataInfo<RpmApprovalManageVo> list(RpmApprovalManageBo bo, PageQuery pageQuery) {
        return approvalManageService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:approval:query")
    @GetMapping("/{projectId}")
    public R<RpmApprovalManageVo> getInfo(@NotNull(message = "项目ID不能为空") @PathVariable Long projectId) {
        return R.ok(approvalManageService.queryDetail(projectId));
    }

    @SaCheckPermission("rpm:approval:query")
    @GetMapping("/history/{projectId}")
    public R<List<RpmProjectApprovalVo>> history(@NotNull(message = "项目ID不能为空") @PathVariable Long projectId) {
        return R.ok(approvalManageService.listApprovalHistory(projectId));
    }

    @SaCheckPermission("rpm:approval:approve")
    @Log(title = "项目审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PutMapping("/approve")
    public R<Void> approve(@Valid @RequestBody RpmApprovalSubmitBo bo) {
        return toAjax(approvalManageService.approve(bo));
    }
}
