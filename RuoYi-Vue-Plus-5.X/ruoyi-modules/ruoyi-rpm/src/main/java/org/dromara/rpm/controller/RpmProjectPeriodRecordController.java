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
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.service.IRpmProjectPeriodRecordService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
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
}
