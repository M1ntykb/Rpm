package org.dromara.rpm.service.support;

import lombok.Data;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmBudgetOverviewVo;
import org.dromara.rpm.service.IRpmAchievementService;
import org.dromara.rpm.service.IRpmProjectBudgetService;
import org.springframework.stereotype.Component;

/**
 * 归集报批快照构建（经费总览 + 成果统计）
 */
@Component
public class RpmCollectionSubmitSnapshotHelper {

    private final IRpmProjectBudgetService budgetService;
    private final IRpmAchievementService achievementService;

    public RpmCollectionSubmitSnapshotHelper(IRpmProjectBudgetService budgetService,
                                             IRpmAchievementService achievementService) {
        this.budgetService = budgetService;
        this.achievementService = achievementService;
    }

    public Snapshot build(Long projectId, String collectionType, Long exportOssId) {
        Snapshot snap = new Snapshot();
        snap.setCollectionType(collectionType);
        snap.setExportOssId(exportOssId);
        if ("BUDGET".equals(collectionType) || "BOTH".equals(collectionType)) {
            snap.setBudgetOverview(budgetService.queryOverviewByProjectId(projectId));
        }
        if ("ACHIEVEMENT".equals(collectionType) || "BOTH".equals(collectionType)) {
            snap.setAchievementStats(achievementService.queryStatsByProjectId(projectId));
        }
        snap.setSummaryText(buildSummary(snap));
        return snap;
    }

    private static String buildSummary(Snapshot snap) {
        StringBuilder sb = new StringBuilder();
        if (snap.getBudgetOverview() != null) {
            RpmBudgetOverviewVo b = snap.getBudgetOverview();
            sb.append("经费：预算总额=").append(b.getBudgetTotalAmount())
                .append("，执行额=").append(b.getExecutedAmount())
                .append("，执行率=").append(b.getExecutionRatePercent()).append("%；");
        }
        if (snap.getAchievementStats() != null) {
            RpmAchievementStatsVo a = snap.getAchievementStats();
            sb.append("成果：合计=").append(a.getTotalCount()).append(" 项");
        }
        return sb.toString();
    }

    @Data
    public static class Snapshot {
        private String collectionType;
        private Long exportOssId;
        private RpmBudgetOverviewVo budgetOverview;
        private RpmAchievementStatsVo achievementStats;
        private String summaryText;
    }
}
