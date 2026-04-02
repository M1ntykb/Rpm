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
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;
import org.dromara.rpm.service.IRpmBudgetExecutionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 预算执行记录
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/budgetExecution")
public class RpmBudgetExecutionController extends BaseController {

    private final IRpmBudgetExecutionService budgetExecutionService;

    @SaCheckPermission("rpm:budgetExec:list")
    @GetMapping("/list")
    public TableDataInfo<RpmBudgetExecutionVo> list(@Validated(QueryGroup.class) RpmBudgetExecutionBo bo, PageQuery pageQuery) {
        return budgetExecutionService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:budgetExec:query")
    @GetMapping("/{executionId}")
    public R<RpmBudgetExecutionVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long executionId) {
        return R.ok(budgetExecutionService.queryById(executionId));
    }

    @SaCheckPermission("rpm:budgetExec:add")
    @Log(title = "预算执行记录", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmBudgetExecutionBo bo) {
        return toAjax(budgetExecutionService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:budgetExec:edit")
    @Log(title = "预算执行记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmBudgetExecutionBo bo) {
        return toAjax(budgetExecutionService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:budgetExec:remove")
    @Log(title = "预算执行记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{executionIds}")
    public R<Void> remove(@PathVariable Long[] executionIds) {
        return toAjax(budgetExecutionService.deleteWithValidByIds(Arrays.asList(executionIds), true));
    }
}
