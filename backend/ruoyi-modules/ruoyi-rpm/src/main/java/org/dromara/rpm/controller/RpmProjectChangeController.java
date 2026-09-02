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
import org.dromara.rpm.domain.bo.RpmProjectChangeApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectChangeBo;
import org.dromara.rpm.domain.bo.RpmProjectCollectionSubmitBo;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;
import org.dromara.rpm.service.IRpmProjectChangeService;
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
 * 项目字段变更申请
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/changeRequest")
public class RpmProjectChangeController extends BaseController {

    private final IRpmProjectChangeService projectChangeService;

    @SaCheckPermission("rpm:changeReq:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectChangeVo> list(@Validated(QueryGroup.class) RpmProjectChangeBo bo, PageQuery pageQuery) {
        return projectChangeService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:changeReq:query")
    @GetMapping("/{changeId}")
    public R<RpmProjectChangeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long changeId) {
        return R.ok(projectChangeService.queryById(changeId));
    }

    @SaCheckPermission("rpm:changeReq:add")
    @Log(title = "项目字段变更申请", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> submit(@Validated(AddGroup.class) @RequestBody RpmProjectChangeBo bo) {
        return toAjax(projectChangeService.submitByBo(bo));
    }

    @SaCheckPermission("rpm:collectionSubmit:add")
    @Log(title = "归集报批申请", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping("/collectionSubmit")
    public R<Void> submitCollection(@Validated(AddGroup.class) @RequestBody RpmProjectCollectionSubmitBo bo) {
        return toAjax(projectChangeService.submitCollectionByBo(bo));
    }

    @SaCheckPermission("rpm:changeReq:approve")
    @Log(title = "项目字段变更审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve")
    public R<Void> approve(@Validated @RequestBody RpmProjectChangeApproveBo bo) {
        return toAjax(projectChangeService.approveByBo(bo));
    }

    /**
     * 批量审批（逐条容错：单条失败不影响其余；Controller 层循环调用使每条走独立事务）
     */
    @SaCheckPermission("rpm:changeReq:approve")
    @Log(title = "项目字段变更批量审批", businessType = BusinessType.UPDATE)
    @PutMapping("/batchApprove")
    public R<RpmBatchApproveResultVo> batchApprove(@Validated @RequestBody RpmBatchApproveBo bo) {
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmBatchApproveResultVo result = new RpmBatchApproveResultVo();
        result.setTotalCount(bo.getIds().size());
        for (Long id : bo.getIds()) {
            try {
                RpmProjectChangeApproveBo single = new RpmProjectChangeApproveBo();
                single.setChangeId(id);
                single.setApproved(bo.getApproved());
                single.setApproveRemark(bo.getApproveRemark());
                projectChangeService.approveByBo(single);
                result.addSuccess();
            } catch (Exception ex) {
                result.addFailure(id, ex.getMessage());
            }
        }
        return R.ok(result);
    }
}

