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
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneSummaryVo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneVo;
import org.dromara.rpm.service.IRpmProjectMilestoneService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * 项目里程碑
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/milestone")
public class RpmProjectMilestoneController extends BaseController {

    private final IRpmProjectMilestoneService milestoneService;

    @SaCheckPermission("rpm:milestone:list")
    @GetMapping("/list")
    public TableDataInfo<RpmProjectMilestoneVo> list(@Validated(QueryGroup.class) RpmProjectMilestoneBo bo, PageQuery pageQuery) {
        return milestoneService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:milestone:query")
    @GetMapping("/summary/{projectId}")
    public R<RpmProjectMilestoneSummaryVo> summary(@NotNull(message = "项目不能为空") @PathVariable Long projectId) {
        return R.ok(milestoneService.querySummaryByProjectId(projectId));
    }

    @SaCheckPermission("rpm:milestone:query")
    @GetMapping("/{milestoneId}")
    public R<RpmProjectMilestoneVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long milestoneId) {
        return R.ok(milestoneService.queryById(milestoneId));
    }

    @SaCheckPermission("rpm:milestone:add")
    @Log(title = "项目里程碑", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmProjectMilestoneBo bo) {
        return toAjax(milestoneService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:milestone:edit")
    @Log(title = "项目里程碑", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmProjectMilestoneBo bo) {
        return toAjax(milestoneService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:milestone:remove")
    @Log(title = "项目里程碑", businessType = BusinessType.DELETE)
    @DeleteMapping("/{milestoneIds}")
    public R<Void> remove(@PathVariable Long[] milestoneIds) {
        return toAjax(milestoneService.deleteWithValidByIds(Arrays.asList(milestoneIds), true));
    }
}
