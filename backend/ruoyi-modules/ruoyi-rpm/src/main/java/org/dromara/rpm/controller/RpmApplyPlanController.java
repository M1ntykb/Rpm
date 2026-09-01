package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmApplyPlanBo;
import org.dromara.rpm.domain.vo.RpmApplyPlanVo;
import org.dromara.rpm.service.IRpmApplyPlanService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 申报计划
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/apply/plan")
public class RpmApplyPlanController extends BaseController {

    private final IRpmApplyPlanService applyPlanService;

    /**
     * 已发布计划列表（项目申报表单选用）
     */
    @SaCheckPermission("rpm:project:query")
    @GetMapping("/publishedOptions")
    public R<List<RpmApplyPlanVo>> publishedOptions(
        @RequestParam(required = false) String planPurpose) {
        return R.ok(applyPlanService.listPublishedOptions(planPurpose));
    }

    @SaCheckPermission("rpm:plan:list")
    @GetMapping("/list")
    public TableDataInfo<RpmApplyPlanVo> list(@Validated(QueryGroup.class) RpmApplyPlanBo bo, PageQuery pageQuery) {
        return applyPlanService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:plan:query")
    @GetMapping("/{planId}")
    public R<RpmApplyPlanVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long planId) {
        return R.ok(applyPlanService.queryById(planId));
    }

    @SaCheckPermission("rpm:plan:add")
    @Log(title = "申报计划", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmApplyPlanBo bo) {
        return toAjax(applyPlanService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:plan:edit")
    @Log(title = "申报计划", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmApplyPlanBo bo) {
        return toAjax(applyPlanService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:plan:remove")
    @Log(title = "申报计划", businessType = BusinessType.DELETE)
    @DeleteMapping("/{planIds}")
    public R<Void> remove(@PathVariable Long[] planIds) {
        return toAjax(applyPlanService.deleteWithValidByIds(Arrays.asList(planIds), true));
    }

    @SaCheckPermission("rpm:plan:edit")
    @Log(title = "申报计划发布", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{planId}")
    public R<Void> publish(@PathVariable Long planId) {
        return toAjax(applyPlanService.publishPlan(planId));
    }

    @SaCheckPermission("rpm:plan:edit")
    @Log(title = "申报计划截止", businessType = BusinessType.UPDATE)
    @PutMapping("/close/{planId}")
    public R<Void> close(@PathVariable Long planId) {
        return toAjax(applyPlanService.closePlan(planId));
    }

    @SaCheckPermission("rpm:plan:edit")
    @Log(title = "申报计划停用", businessType = BusinessType.UPDATE)
    @PutMapping("/disable/{planId}")
    public R<Void> disable(@PathVariable Long planId) {
        return toAjax(applyPlanService.disablePlan(planId));
    }

    @SaCheckPermission("rpm:plan:edit")
    @Log(title = "申报计划恢复草稿", businessType = BusinessType.UPDATE)
    @PutMapping("/reopenDraft/{planId}")
    public R<Void> reopenDraft(@PathVariable Long planId) {
        return toAjax(applyPlanService.reopenDraft(planId));
    }

}
