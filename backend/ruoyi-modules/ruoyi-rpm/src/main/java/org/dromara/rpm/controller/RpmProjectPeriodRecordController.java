package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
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
import org.dromara.rpm.domain.bo.RpmProjectPeriodGenerateStageBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodEquipmentLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectReportPreviewBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.service.IRpmProjectPeriodRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 项目月度/阶段填报
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/periodRecord")
public class RpmProjectPeriodRecordController extends BaseController {

    private final IRpmProjectPeriodRecordService periodRecordService;

    @SaCheckPermission("rpm:periodRecord:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectPeriodRecordVo> list(@Validated(QueryGroup.class) RpmProjectPeriodRecordBo bo, PageQuery pageQuery) {
        return periodRecordService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:periodRecord:query")
    @GetMapping("/{recordId}")
    public R<RpmProjectPeriodRecordVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long recordId) {
        return R.ok(periodRecordService.queryById(recordId));
    }

    @SaCheckPermission("rpm:periodRecord:add")
    @Log(title = "月度阶段填报", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectPeriodRecordBo bo) {
        return toAjax(periodRecordService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:periodRecord:add")
    @Log(title = "阶段报告自动生成", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping("/generateStage")
    public R<Long> generateStage(@Validated @RequestBody RpmProjectPeriodGenerateStageBo bo) {
        Long recordId = periodRecordService.generateStageReport(bo.getProjectId(), bo.getPhaseName(), bo.getBizYearMonth());
        return R.ok(recordId);
    }

    @SaCheckPermission("rpm:periodRecord:add")
    @PostMapping("/previewReport")
    public R<RpmProjectPeriodRecordVo> previewReport(@Validated @RequestBody RpmProjectReportPreviewBo bo) {
        return R.ok(periodRecordService.previewReport(bo));
    }

    @SaCheckPermission("rpm:periodRecord:add")
    @GetMapping("/reusePrevious")
    public R<RpmProjectPeriodRecordVo> reusePrevious(@NotNull Long projectId, String bizYearMonth) {
        return R.ok(periodRecordService.reusePrevious(projectId, bizYearMonth));
    }

    @SaCheckPermission(value = {"rpm:periodRecord:add", "rpm:periodRecord:edit"}, mode = SaMode.OR)
    @Log(title = "周期填报确认保存", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/saveDraft")
    public R<Long> saveDraft(@Validated(AddGroup.class) @RequestBody RpmProjectPeriodRecordBo bo) {
        // 新增和修改分别校验权限，不能用 OR 权限绕过编辑限制。
        StpUtil.checkPermission(bo.getRecordId() == null ? "rpm:periodRecord:add" : "rpm:periodRecord:edit");
        return R.ok(periodRecordService.saveDraft(bo));
    }

    @SaCheckPermission("rpm:periodRecord:edit")
    @Log(title = "月度阶段填报", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectPeriodRecordBo bo) {
        return toAjax(periodRecordService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:periodRecord:remove")
    @Log(title = "月度阶段填报", businessType = BusinessType.DELETE)
    @DeleteMapping("/{recordIds}")
    public R<Void> remove(@PathVariable Long[] recordIds) {
        return toAjax(periodRecordService.deleteWithValidByIds(Arrays.asList(recordIds), true));
    }

    @SaCheckPermission("rpm:periodRecord:query")
    @GetMapping("/{recordId}/personnel/list")
    public R<List<RpmProjectPeriodPersonnelVo>> listPersonnel(@NotNull @PathVariable Long recordId) {
        return R.ok(periodRecordService.listPersonnelLines(recordId));
    }

    @SaCheckPermission("rpm:periodRecord:edit")
    @Log(title = "月度阶段填报-人员工时", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{recordId}/personnel")
    public R<Void> savePersonnel(@NotNull @PathVariable Long recordId,
                                   @RequestBody List<RpmProjectPeriodPersonnelLineBo> lines) {
        return toAjax(periodRecordService.savePersonnelLines(recordId, lines));
    }

    @SaCheckPermission("rpm:periodRecord:query")
    @GetMapping("/{recordId}/equipment/list")
    public R<List<RpmProjectPeriodEquipmentVo>> listEquipment(@NotNull @PathVariable Long recordId) {
        return R.ok(periodRecordService.listEquipmentLines(recordId));
    }

    @SaCheckPermission("rpm:periodRecord:edit")
    @Log(title = "月度阶段填报-设备使用", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{recordId}/equipment")
    public R<Void> saveEquipment(@NotNull @PathVariable Long recordId,
                                  @RequestBody List<RpmProjectPeriodEquipmentLineBo> lines) {
        return toAjax(periodRecordService.saveEquipmentLines(recordId, lines));
    }
}
