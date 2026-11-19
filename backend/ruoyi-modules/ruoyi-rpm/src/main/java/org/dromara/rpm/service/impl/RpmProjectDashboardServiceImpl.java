package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.service.IRpmProjectDashboardService;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 首页仪表盘只读查询（从 {@code RpmProjectServiceImpl} 绞杀抽出，接口仍由项目服务门面转发）。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectDashboardServiceImpl implements IRpmProjectDashboardService {

    private final RpmProjectMapper projectMapper;
    private final RpmApplyPlanMapper applyPlanMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;

    public RpmDashboardSummaryVo getDashboardSummary() {
        RpmDashboardSummaryVo vo = new RpmDashboardSummaryVo();
        vo.setTotalProjectCount(projectMapper.selectCount(Wrappers.<RpmProject>lambdaQuery()));
        vo.setPendingApprovalCount(projectMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectStatus, RpmProjectStatus.APPROVING)));
        vo.setInProgressCount(projectMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectStatus, RpmProjectStatus.IN_PROGRESS)));

        LocalDate firstDay = LocalDate.now().withDayOfMonth(1);
        Date firstDayDate = Date.from(firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant());
        vo.setMonthNewCount(projectMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().ge(RpmProject::getCreateTime, firstDayDate)));

        vo.setAchievementCount(achievementMapper.selectCount(RpmActiveProjectQueries.lambdaQuery(RpmAchievement::getProjectId)));
        vo.setMilestoneCount(milestoneMapper.selectCount(RpmActiveProjectQueries.lambdaQuery(RpmProjectMilestone::getProjectId)));

        Date now = new Date();
        vo.setOverdueMilestoneCount(milestoneMapper.selectCount(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectMilestone::getProjectId)
                .lt(RpmProjectMilestone::getPlanDate, now)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2")));

        List<Object> sumResult = budgetExecutionMapper.selectObjs(
            RpmActiveProjectQueries.<RpmBudgetExecution>query()
                .select("COALESCE(SUM(amount), 0)"));
        BigDecimal totalExecAmount = BigDecimal.ZERO;
        if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
            totalExecAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
        }
        vo.setBudgetExecutionTotalAmount(totalExecAmount);
        return vo;
    }

    public List<RpmDashboardTodoVo> getDashboardTodos() {
        List<RpmDashboardTodoVo> list = new ArrayList<>(8);
        Date now = new Date();

        List<RpmProjectMilestone> overdueMilestones = milestoneMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectMilestone::getProjectId)
                .lt(RpmProjectMilestone::getPlanDate, now)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2")
                .orderByAsc(RpmProjectMilestone::getPlanDate)
                .last("limit 3"));
        if (!overdueMilestones.isEmpty()) {
            Set<Long> overdueProjectIds = overdueMilestones.stream()
                .map(RpmProjectMilestone::getProjectId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
            Map<Long, String> projectNameById = projectMapper.selectList(
                    Wrappers.<RpmProject>lambdaQuery().in(RpmProject::getProjectId, overdueProjectIds))
                .stream()
                .collect(Collectors.toMap(RpmProject::getProjectId,
                    p -> StringUtils.blankToDefault(p.getProjectName(), ""), (a, b) -> a));
            for (RpmProjectMilestone ms : overdueMilestones) {
                RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
                String projectName = projectNameById.getOrDefault(ms.getProjectId(), "");
                vo.setTitle("里程碑「" + StringUtils.blankToDefault(ms.getMilestoneName(), "") + "」已逾期"
                    + (StringUtils.isNotBlank(projectName) ? "（" + projectName + "）" : ""));
                vo.setTime("计划日期：" + (ms.getPlanDate() == null ? "-"
                    : new java.text.SimpleDateFormat("yyyy-MM-dd").format(ms.getPlanDate())));
                vo.setType("danger");
                list.add(vo);
            }
        }

        List<RpmApplyPlan> plans = applyPlanMapper.selectList(
            Wrappers.<RpmApplyPlan>lambdaQuery()
                .eq(RpmApplyPlan::getPlanStatus, "1")
                .isNotNull(RpmApplyPlan::getApplyEndTime)
                .orderByAsc(RpmApplyPlan::getApplyEndTime));
        for (RpmApplyPlan plan : plans) {
            long days = ChronoUnit.DAYS.between(now.toInstant(), plan.getApplyEndTime().toInstant());
            if (days < 0 || days > 7) {
                continue;
            }
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("计划「" + plan.getPlanName() + "」将在 " + days + " 天后截止");
            vo.setTime("截止日期：" + plan.getApplyEndTime());
            vo.setType(days <= 2 ? "danger" : "warning");
            list.add(vo);
            if (list.size() >= 5) {
                return list;
            }
        }

        List<RpmProject> approving = projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .eq(RpmProject::getProjectStatus, RpmProjectStatus.APPROVING)
                .orderByDesc(RpmProject::getFormalApplyTime)
                .last("limit 5"));
        for (RpmProject p : approving) {
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("项目「" + p.getProjectName() + "」待立项审批");
            vo.setTime("提交时间：" + p.getFormalApplyTime());
            vo.setType("primary");
            list.add(vo);
            if (list.size() >= 8) {
                break;
            }
        }
        if (list.isEmpty()) {
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("暂无紧急待办，系统运行正常");
            vo.setTime("当前");
            vo.setType("success");
            list.add(vo);
        }
        return list;
    }

    public List<RpmDashboardTrendVo> getDashboardTrends(Integer months) {
        int range = normalizeTrendMonths(months);
        List<RpmDashboardTrendVo> list = new ArrayList<>(range);
        LocalDate now = LocalDate.now().withDayOfMonth(1);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        for (int i = range - 1; i >= 0; i--) {
            LocalDate monthStart = now.minusMonths(i);
            LocalDate nextMonthStart = monthStart.plusMonths(1);

            Date monthStartDate = Date.from(monthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date nextMonthStartDate = Date.from(nextMonthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());

            Long projectCount = projectMapper.selectCount(
                Wrappers.<RpmProject>lambdaQuery()
                    .ge(RpmProject::getCreateTime, monthStartDate)
                    .lt(RpmProject::getCreateTime, nextMonthStartDate));

            List<Object> sumResult = budgetExecutionMapper.selectObjs(
                RpmActiveProjectQueries.<RpmBudgetExecution>query()
                    .select("COALESCE(SUM(amount), 0)")
                    .ge("occur_date", monthStartDate)
                    .lt("occur_date", nextMonthStartDate));
            BigDecimal execAmount = BigDecimal.ZERO;
            if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
                execAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
            }

            RpmDashboardTrendVo vo = new RpmDashboardTrendVo();
            vo.setMonth(monthStart.atStartOfDay().format(fmt));
            vo.setProjectCount(projectCount);
            vo.setBudgetExecutionAmount(execAmount);
            list.add(vo);
        }
        return list;
    }

    static int normalizeTrendMonths(Integer months) {
        if (months == null) {
            return 12;
        }
        if (months == 6 || months == 12 || months == 24) {
            return months;
        }
        return 12;
    }
}
