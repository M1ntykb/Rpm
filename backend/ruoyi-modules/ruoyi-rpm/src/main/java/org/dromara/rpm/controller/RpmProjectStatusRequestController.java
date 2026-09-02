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
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestBo;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;
import org.dromara.rpm.service.IRpmProjectStatusRequestService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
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
 * 项目状态变更申请
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/statusRequest")
public class RpmProjectStatusRequestController extends BaseController {

    private final IRpmProjectStatusRequestService statusRequestService;

    @SaCheckPermission("rpm:statusReq:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectStatusRequestVo> list(@Validated(QueryGroup.class) RpmProjectStatusRequestBo bo, PageQuery pageQuery) {
        return statusRequestService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:statusReq:query")
    @GetMapping("/{requestId}")
    public R<RpmProjectStatusRequestVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long requestId) {
        return R.ok(statusRequestService.queryById(requestId));
    }

    @SaCheckPermission("rpm:statusReq:add")
    @Log(title = "项目状态变更申请", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> submit(@Validated(AddGroup.class) @RequestBody RpmProjectStatusRequestBo bo) {
        return toAjax(statusRequestService.submitByBo(bo));
    }

    @SaCheckPermission("rpm:statusReq:approve")
    @Log(title = "项目状态变更审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve")
    public R<Void> approve(@Validated @RequestBody RpmProjectStatusRequestApproveBo bo) {
        return toAjax(statusRequestService.approveByBo(bo));
    }

    /**
     * 批量审批（逐条容错：单条失败不影响其余；Controller 层循环调用使每条走独立事务）
     */
    @SaCheckPermission("rpm:statusReq:approve")
    @Log(title = "项目状态变更批量审批", businessType = BusinessType.UPDATE)
    @PutMapping("/batchApprove")
    public R<RpmBatchApproveResultVo> batchApprove(@Validated @RequestBody RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmBatchApproveResultVo result = new RpmBatchApproveResultVo();
        result.setTotalCount(bo.getIds().size());
        for (Long id : bo.getIds()) {
            try {
                RpmProjectStatusRequestApproveBo single = new RpmProjectStatusRequestApproveBo();
                single.setRequestId(id);
                single.setApproved(bo.getApproved());
                single.setApproveRemark(bo.getApproveRemark());
                statusRequestService.approveByBo(single);
                result.addSuccess();
            } catch (Exception ex) {
                result.addFailure(id, ex.getMessage());
            }
        }
        return R.ok(result);
    }
}
