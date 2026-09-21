package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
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
import org.dromara.rpm.domain.bo.RpmProjectUpgradeBo;
import org.dromara.rpm.domain.vo.RpmProjectUpgradeVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.service.IRpmProjectUpgradeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 项目升级申报
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/upgrade")
public class RpmProjectUpgradeController extends BaseController {

    private final IRpmProjectUpgradeService upgradeService;

    @SaCheckPermission("rpm:upgrade:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectUpgradeVo> list(@Validated(QueryGroup.class) RpmProjectUpgradeBo bo, PageQuery pageQuery) {
        return upgradeService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:upgrade:query")
    @GetMapping("/eligible")
    public R<List<RpmProjectVo>> eligible(@NotBlank(message = "目标类别不能为空") @RequestParam String targetCategory) {
        return R.ok(upgradeService.listEligible(targetCategory));
    }

    @SaCheckPermission("rpm:upgrade:query")
    @GetMapping("/{upgradeId}")
    public R<RpmProjectUpgradeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long upgradeId) {
        return R.ok(upgradeService.queryById(upgradeId));
    }

    @SaCheckPermission("rpm:upgrade:add")
    @Log(title = "升类申报", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Long> add(@Validated(AddGroup.class) @RequestBody RpmProjectUpgradeBo bo) {
        return R.ok(upgradeService.insertDraft(bo));
    }

    @SaCheckPermission("rpm:upgrade:edit")
    @Log(title = "升类申报", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectUpgradeBo bo) {
        return toAjax(upgradeService.updateDraft(bo));
    }

    @SaCheckPermission("rpm:upgrade:submit")
    @Log(title = "升类申报提交", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/submit/{upgradeId}")
    public R<Void> submit(@NotNull(message = "主键不能为空") @PathVariable Long upgradeId) {
        return toAjax(upgradeService.submit(upgradeId));
    }

    @SaCheckPermission("rpm:upgrade:remove")
    @Log(title = "升类申报删除", businessType = BusinessType.DELETE)
    @RepeatSubmit
    @DeleteMapping("/{upgradeId}")
    public R<Void> remove(@NotNull(message = "主键不能为空") @PathVariable Long upgradeId) {
        return toAjax(upgradeService.deleteDraft(upgradeId));
    }
}
