package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveQueryBo;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.domain.vo.RpmHistoricalArchiveDetailVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.service.IRpmHistoricalProjectArchiveService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 历史项目归档
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/projectArchive")
public class RpmHistoricalProjectArchiveController extends BaseController {

    private final IRpmHistoricalProjectArchiveService historicalArchiveService;

    @SaCheckPermission("rpm:projectArchive:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectVo> list(RpmHistoricalArchiveQueryBo bo, PageQuery pageQuery) {
        return historicalArchiveService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:projectArchive:query")
    @GetMapping("/{projectId}")
    public R<RpmHistoricalArchiveDetailVo> getInfo(@NotNull @PathVariable Long projectId) {
        return R.ok(historicalArchiveService.queryDetail(projectId));
    }

    @SaCheckPermission("rpm:projectArchive:add")
    @Log(title = "历史项目归档", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PostMapping("/draft")
    public R<Long> createDraft() {
        return R.ok(historicalArchiveService.createDraft());
    }

    @SaCheckPermission("rpm:projectArchive:edit")
    @Log(title = "历史项目归档", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PutMapping("/draft")
    public R<Void> updateDraft(@Validated(EditGroup.class) @RequestBody RpmHistoricalArchiveSaveBo bo) {
        return toAjax(historicalArchiveService.updateDraft(bo));
    }

    @SaCheckPermission("rpm:projectArchive:confirm")
    @Log(title = "历史项目归档确认", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PutMapping("/confirm/{projectId}")
    public R<Void> confirmArchive(@NotNull @PathVariable Long projectId) {
        return toAjax(historicalArchiveService.confirmArchive(projectId));
    }

    @SaCheckPermission("rpm:projectArchive:remove")
    @Log(title = "历史项目归档", businessType = BusinessType.DELETE)
    @DeleteMapping("/draft/{projectIds}")
    public R<Void> removeDraft(@NotEmpty @PathVariable Long[] projectIds) {
        return toAjax(historicalArchiveService.deleteDraftByIds(Arrays.asList(projectIds)));
    }

    @SaCheckPermission("rpm:projectArchive:supplement")
    @Log(title = "结题资料补全", businessType = BusinessType.UPDATE)
    @PostMapping("/supplement/open/{projectId}")
    public R<Void> openSupplement(@NotNull @PathVariable Long projectId) {
        return toAjax(historicalArchiveService.openSupplement(projectId));
    }

    @SaCheckPermission("rpm:projectArchive:supplement")
    @Log(title = "结题资料补全", businessType = BusinessType.UPDATE)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS)
    @PutMapping("/supplement/save")
    public R<Void> saveSupplement(@Validated(EditGroup.class) @RequestBody RpmHistoricalArchiveSaveBo bo) {
        return toAjax(historicalArchiveService.saveSupplement(bo));
    }

    @SaCheckPermission("rpm:projectArchive:supplement")
    @Log(title = "结题资料补全确认", businessType = BusinessType.UPDATE)
    @PutMapping("/supplement/confirm/{projectId}")
    public R<Void> confirmSupplement(@NotNull @PathVariable Long projectId) {
        return toAjax(historicalArchiveService.confirmSupplement(projectId));
    }
}
