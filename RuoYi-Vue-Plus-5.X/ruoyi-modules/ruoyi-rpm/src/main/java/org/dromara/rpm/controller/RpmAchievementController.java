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
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;
import org.dromara.rpm.service.IRpmAchievementService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 项目成果登记
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/achievement")
public class RpmAchievementController extends BaseController {

    private final IRpmAchievementService achievementService;

    @SaCheckPermission("rpm:achievement:list")
    @GetMapping("/list")
    public TableDataInfo<RpmAchievementVo> list(@Validated(QueryGroup.class) RpmAchievementBo bo, PageQuery pageQuery) {
        return achievementService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("rpm:achievement:query")
    @GetMapping("/stats/{projectId}")
    public R<RpmAchievementStatsVo> stats(@NotNull(message = "项目不能为空") @PathVariable Long projectId) {
        return R.ok(achievementService.queryStatsByProjectId(projectId));
    }

    @Log(title = "项目成果", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:achievement:export")
    @PostMapping("/export/{projectId}")
    public void exportCollection(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        HttpServletResponse response) {
        RpmAchievementBo bo = new RpmAchievementBo();
        bo.setProjectId(projectId);
        List<RpmAchievementCollectionExportVo> list = achievementService.buildCollectionExport(bo);
        ExcelUtil.exportExcel(list, "成果归集", RpmAchievementCollectionExportVo.class, response);
    }

    @SaCheckPermission("rpm:achievement:query")
    @GetMapping("/{achievementId}")
    public R<RpmAchievementVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long achievementId) {
        return R.ok(achievementService.queryById(achievementId));
    }

    @SaCheckPermission("rpm:achievement:add")
    @Log(title = "项目成果", businessType = BusinessType.INSERT)
    @RepeatSubmit(interval = 2, timeUnit = TimeUnit.SECONDS, message = "{repeat.submit.message}")
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody RpmAchievementBo bo) {
        return toAjax(achievementService.insertByBo(bo));
    }

    @SaCheckPermission("rpm:achievement:edit")
    @Log(title = "项目成果", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody RpmAchievementBo bo) {
        return toAjax(achievementService.updateByBo(bo));
    }

    @SaCheckPermission("rpm:achievement:remove")
    @Log(title = "项目成果", businessType = BusinessType.DELETE)
    @DeleteMapping("/{achievementIds}")
    public R<Void> remove(@PathVariable Long[] achievementIds) {
        return toAjax(achievementService.deleteWithValidByIds(Arrays.asList(achievementIds), true));
    }

    @SaCheckPermission("rpm:achievement:publish")
    @Log(title = "项目成果发布", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{achievementId}")
    public R<Void> publish(@NotNull(message = "主键不能为空") @PathVariable Long achievementId) {
        return toAjax(achievementService.publishAchievement(achievementId));
    }

    @SaCheckPermission("rpm:achievementPublish:list")
    @GetMapping("/published/list")
    public TableDataInfo<RpmAchievementVo> publishedList(RpmAchievementBo bo, PageQuery pageQuery) {
        return achievementService.queryPublishedPageList(bo, pageQuery);
    }
}
