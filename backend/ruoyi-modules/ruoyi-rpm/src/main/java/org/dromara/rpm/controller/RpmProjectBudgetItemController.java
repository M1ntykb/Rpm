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
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBatchSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetItemVo;
import org.dromara.rpm.service.IRpmProjectBudgetItemService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 项目预算明细
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/budget/item")
public class RpmProjectBudgetItemController extends BaseController {

    private final IRpmProjectBudgetItemService budgetItemService;

    @SaCheckPermission("rpm:budgetItem:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectBudgetItemVo> list(@Validated(QueryGroup.class) RpmProjectBudgetItemBo bo, PageQuery pageQuery) {
        return budgetItemService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:budgetItem:query")
    @GetMapping("/{itemId}")
    public R<RpmProjectBudgetItemVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long itemId) {
        return R.ok(budgetItemService.queryById(itemId));
    }

    @SaCheckPermission("rpm:budgetItem:add")
    @Log(title = "项目预算明细", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectBudgetItemBo bo) {
        return toAjax(budgetItemService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:budgetItem:edit")
    @Log(title = "项目预算明细", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectBudgetItemBo bo) {
        return toAjax(budgetItemService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:budgetItem:edit")
    @Log(title = "项目预算明细(费用预算表)", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/applyTable")
    public R<Void> saveApplyTable(@Validated @RequestBody RpmProjectBudgetItemBatchSaveBo bo) {
        return toAjax(budgetItemService.saveApplyBudgetTable(bo));
    }

    @SaCheckPermission("rpm:budgetItem:remove")
    @Log(title = "项目预算明细", businessType = BusinessType.DELETE)
    @DeleteMapping("/{itemIds}")
    public R<Void> remove(@PathVariable Long[] itemIds) {
        return toAjax(budgetItemService.deleteWithValidByIds(Arrays.asList(itemIds), true));
    }
}
