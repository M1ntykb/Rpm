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
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmProjectBudgetBo;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderStatusVo;
import org.dromara.rpm.domain.vo.RpmBudgetHrLeaderSyncResultVo;
import org.dromara.rpm.domain.vo.RpmBudgetCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;
import org.dromara.rpm.service.IRpmProjectBudgetService;
import org.dromara.rpm.service.support.RpmBudgetHrSyncService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 项目预算主表
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/budget")
public class RpmProjectBudgetController extends BaseController {

    private final IRpmProjectBudgetService budgetService;
    private final RpmBudgetHrSyncService budgetHrSyncService;

    @SaCheckPermission("rpm:budget:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectBudgetVo> list(@Validated(QueryGroup.class) RpmProjectBudgetBo bo, PageQuery pageQuery) {
        return budgetService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:budget:query")
    @GetMapping("/overview/{projectId}")
    public R<RpmBudgetOverviewVo> overview(@NotNull(message = "项目不能为空") @PathVariable Long projectId) {
        return R.ok(budgetService.queryOverviewByProjectId(projectId));
    }

    @Log(title = "项目预算", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:budget:export")
    @PostMapping("/export/{projectId}")
    public void exportCollection(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        HttpServletResponse response) {
        List<RpmBudgetCollectionExportVo> list = budgetService.buildCollectionExport(projectId);
        ExcelUtil.exportExcel(list, "经费归集", RpmBudgetCollectionExportVo.class, response);
    }

    @SaCheckPermission("rpm:budget:query")
    @GetMapping("/hrLeader/status")
    public R<RpmBudgetHrLeaderStatusVo> hrLeaderStatus(@NotNull(message = "项目不能为空") @RequestParam Long projectId) {
        return R.ok(budgetHrSyncService.queryLeaderStatus(projectId));
    }

    @SaCheckPermission("rpm:budget:edit")
    @Log(title = "预算人事同步", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/hrLeader/sync")
    public R<RpmBudgetHrLeaderSyncResultVo> hrLeaderSync(@NotNull(message = "项目不能为空") @RequestParam Long projectId) {
        return R.ok(budgetHrSyncService.syncLeaderFromHr(projectId));
    }

    @SaCheckPermission("rpm:budget:query")
    @GetMapping("/{budgetId}")
    public R<RpmProjectBudgetVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long budgetId) {
        return R.ok(budgetService.queryById(budgetId));
    }

    @SaCheckPermission("rpm:budget:add")
    @Log(title = "项目预算主表", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectBudgetBo bo) {
        return toAjax(budgetService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:budget:edit")
    @Log(title = "项目预算主表", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectBudgetBo bo) {
        return toAjax(budgetService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:budget:remove")
    @Log(title = "项目预算主表", businessType = BusinessType.DELETE)
    @DeleteMapping("/{budgetIds}")
    public R<Void> remove(@PathVariable Long[] budgetIds) {
        return toAjax(budgetService.deleteWithValidByIds(Arrays.asList(budgetIds), true));
    }

    @SaCheckPermission("rpm:budget:edit")
    @Log(title = "项目预算版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{budgetId}/submit")
    public R<Void> submit(@NotNull(message = "主键不能为空") @PathVariable Long budgetId) {
        return toAjax(budgetService.submitVersion(budgetId));
    }

    @SaCheckPermission("rpm:budget:edit")
    @Log(title = "项目预算版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{budgetId}/lock")
    public R<Void> lock(@NotNull(message = "主键不能为空") @PathVariable Long budgetId) {
        return toAjax(budgetService.lockVersion(budgetId));
    }

    @SaCheckPermission("rpm:budget:edit")
    @Log(title = "项目预算版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{budgetId}/revise")
    public R<Long> revise(@NotNull(message = "主键不能为空") @PathVariable Long budgetId) {
        return R.ok(budgetService.reviseVersion(budgetId));
    }
}
