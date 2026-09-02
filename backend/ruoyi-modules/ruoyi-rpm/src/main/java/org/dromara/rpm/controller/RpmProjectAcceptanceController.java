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
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceBo;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.dromara.rpm.domain.vo.RpmProjectAcceptanceVo;
import org.dromara.rpm.service.IRpmProjectAcceptanceService;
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
 * 项目验收评审申请
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/acceptance")
public class RpmProjectAcceptanceController extends BaseController {

    private final IRpmProjectAcceptanceService acceptanceService;

    @SaCheckPermission("rpm:acceptance:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectAcceptanceVo> list(@Validated(QueryGroup.class) RpmProjectAcceptanceBo bo, PageQuery pageQuery) {
        return acceptanceService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:acceptance:query")
    @GetMapping("/{acceptanceId}")
    public R<RpmProjectAcceptanceVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long acceptanceId) {
        return R.ok(acceptanceService.queryById(acceptanceId));
    }

    @SaCheckPermission("rpm:acceptance:add")
    @Log(title = "项目验收评审申请", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> submit(@Validated(AddGroup.class) @RequestBody RpmProjectAcceptanceBo bo) {
        return toAjax(acceptanceService.submitByBo(bo));
    }

    @SaCheckPermission("rpm:acceptance:approve")
    @Log(title = "项目验收评审审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve")
    public R<Void> approve(@Validated @RequestBody RpmProjectAcceptanceApproveBo bo) {
        return toAjax(acceptanceService.approveByBo(bo));
    }

    /**
     * 批量审批（逐条容错：单条失败不影响其余；Controller 层循环调用使每条走独立事务）
     */
    @SaCheckPermission("rpm:acceptance:approve")
    @Log(title = "项目验收评审批量审批", businessType = BusinessType.UPDATE)
    @PutMapping("/batchApprove")
    public R<RpmBatchApproveResultVo> batchApprove(@Validated @RequestBody RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmBatchApproveResultVo result = new RpmBatchApproveResultVo();
        result.setTotalCount(bo.getIds().size());
        for (Long id : bo.getIds()) {
            try {
                RpmProjectAcceptanceApproveBo single = new RpmProjectAcceptanceApproveBo();
                single.setAcceptanceId(id);
                single.setApproved(bo.getApproved());
                single.setApproveRemark(bo.getApproveRemark());
                acceptanceService.approveByBo(single);
                result.addSuccess();
            } catch (Exception ex) {
                result.addFailure(id, ex.getMessage());
            }
        }
        return R.ok(result);
    }
}
