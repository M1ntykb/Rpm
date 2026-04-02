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
import org.dromara.rpm.domain.bo.RpmApplyRuleBo;
import org.dromara.rpm.domain.vo.RpmApplyRuleVo;
import org.dromara.rpm.service.IRpmApplyRuleService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 申报规则
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/apply/rule")
public class RpmApplyRuleController extends BaseController {

    private final IRpmApplyRuleService applyRuleService;

    @SaCheckPermission("rpm:rule:list")
    @GetMapping("/list")
    public TableDataInfo<RpmApplyRuleVo> list(@Validated(QueryGroup.class) RpmApplyRuleBo bo, PageQuery pageQuery) {
        return applyRuleService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:rule:query")
    @GetMapping("/{ruleId}")
    public R<RpmApplyRuleVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long ruleId) {
        return R.ok(applyRuleService.queryById(ruleId));
    }

    @SaCheckPermission("rpm:rule:add")
    @Log(title = "申报规则", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmApplyRuleBo bo) {
        return toAjax(applyRuleService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:rule:edit")
    @Log(title = "申报规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmApplyRuleBo bo) {
        return toAjax(applyRuleService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:rule:remove")
    @Log(title = "申报规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ruleIds}")
    public R<Void> remove(@PathVariable Long[] ruleIds) {
        return toAjax(applyRuleService.deleteWithValidByIds(Arrays.asList(ruleIds), true));
    }
}
