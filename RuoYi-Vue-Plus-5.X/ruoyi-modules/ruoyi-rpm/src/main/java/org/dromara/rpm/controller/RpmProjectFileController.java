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
import org.dromara.rpm.domain.bo.RpmProjectFileBo;
import org.dromara.rpm.domain.vo.RpmProjectDocTypeVo;
import org.dromara.rpm.domain.vo.RpmProjectFileVo;
import org.dromara.rpm.service.IRpmProjectDocTypeService;
import org.dromara.rpm.service.IRpmProjectFileService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 项目材料附件（类型配置 + OSS 元数据）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/file")
public class RpmProjectFileController extends BaseController {

    private final IRpmProjectFileService projectFileService;
    private final IRpmProjectDocTypeService docTypeService;

    @SaCheckPermission("rpm:projectFile:list")
    @GetMapping("/docTypes")
    public R<List<RpmProjectDocTypeVo>> listDocTypes() {
        return R.ok(docTypeService.listEnabledTypes());
    }

    @SaCheckPermission("rpm:projectFile:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectFileVo> list(@Validated(QueryGroup.class) RpmProjectFileBo bo, PageQuery pageQuery) {
        return projectFileService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:projectFile:query")
    @GetMapping("/{fileId}")
    public R<RpmProjectFileVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long fileId) {
        return R.ok(projectFileService.queryById(fileId));
    }

    @SaCheckPermission("rpm:projectFile:add")
    @Log(title = "项目材料", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectFileBo bo) {
        return toAjax(projectFileService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:projectFile:edit")
    @Log(title = "项目材料", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectFileBo bo) {
        return toAjax(projectFileService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:projectFile:remove")
    @Log(title = "项目材料", businessType = BusinessType.DELETE)
    @DeleteMapping("/{fileIds}")
    public R<Void> remove(@PathVariable Long[] fileIds) {
        return toAjax(projectFileService.deleteWithValidByIds(Arrays.asList(fileIds), true));
    }
}
