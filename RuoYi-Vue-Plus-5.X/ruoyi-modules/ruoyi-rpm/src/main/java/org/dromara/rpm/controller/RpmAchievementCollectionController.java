package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionSummaryVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;
import org.dromara.rpm.service.IRpmAchievementCollectionService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 成果归集（查询、导出；登记维护仍在成果登记菜单）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/achievementCollection")
public class RpmAchievementCollectionController extends BaseController {

    private final IRpmAchievementCollectionService achievementCollectionService;

    @SaCheckPermission("rpm:achievementCollection:query")
    @GetMapping("/portfolio/summary")
    public R<RpmAchievementCollectionSummaryVo> summaryPortfolio() {
        return R.ok(achievementCollectionService.queryPortfolioSummary());
    }

    @SaCheckPermission("rpm:achievementCollection:query")
    @GetMapping("/summary/{projectId}")
    public R<RpmAchievementCollectionSummaryVo> summary(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId) {
        return R.ok(achievementCollectionService.querySummary(projectId));
    }

    @SaCheckPermission("rpm:achievementCollection:list")
    @GetMapping("/list")
    public TableDataInfo<RpmAchievementVo> list(
        @Validated(QueryGroup.class) RpmAchievementBo bo,
        PageQuery pageQuery) {
        return achievementCollectionService.queryPageList(bo, pageQuery);
    }

    @Log(title = "成果归集", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:achievementCollection:export")
    @PostMapping("/export")
    public void exportCollection(
        @Validated(QueryGroup.class) RpmAchievementBo bo,
        HttpServletResponse response) {
        List<RpmAchievementCollectionExportVo> list = achievementCollectionService.buildCollectionExport(bo);
        ExcelUtil.exportExcel(list, "成果归集", RpmAchievementCollectionExportVo.class, response);
    }

    /**
     * 兼容旧调用路径：/export/{projectId}
     */
    @Log(title = "成果归集", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:achievementCollection:export")
    @PostMapping("/export/{projectId}")
    public void exportCollectionCompat(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        HttpServletResponse response) {
        RpmAchievementBo bo = new RpmAchievementBo();
        bo.setProjectId(projectId);
        List<RpmAchievementCollectionExportVo> list = achievementCollectionService.buildCollectionExport(bo);
        ExcelUtil.exportExcel(list, "成果归集", RpmAchievementCollectionExportVo.class, response);
    }
}
