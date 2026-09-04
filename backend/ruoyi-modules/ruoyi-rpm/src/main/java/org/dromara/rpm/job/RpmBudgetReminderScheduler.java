package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.config.RpmBudgetWarnProperties;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmBudgetWarnLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmBudgetWarnLogMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.message.RpmMessageDispatchService;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 预算执行主动预警（业务优化 5.1）：
 * 执行率达到档位（默认 80%，另始终含 100% 用尽档）提醒负责人与申报成员；
 * 项目进入在研超过 N 个月（默认 3）且窗口内零执行额时发「预算未启动」提醒。
 * 同一项目同一类型同一档位仅提醒一次（rpm_budget_warn_log 幂等）。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmBudgetReminderScheduler {

    private static final String MEMBER_ROLE_DECL = "DECL";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String BUDGET_STATUS_LOCKED = "2";
    private static final String WARN_TYPE_RATE = "RATE";
    private static final String WARN_TYPE_IDLE = "IDLE";

    private final RpmProjectMapper projectMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectMemberMapper memberMapper;
    private final RpmBudgetWarnLogMapper warnLogMapper;
    private final IRpmUserMessageService userMessageService;
    private final RpmMessageDispatchService messageDispatchService;
    private final RpmBudgetWarnProperties warnProperties;

    @Scheduled(cron = "${rpm.budget-warn.cron:0 30 9 * * ?}")
    public void warnBudgetExecution() {
        if (!warnProperties.isEnabled()) {
            return;
        }
        if (!messageDispatchService.isBudgetWarnEnabled()) {
            log.info("[budgetWarn] 无可用消息通道，跳过预警扫描");
            return;
        }

        List<RpmProject> projects = RpmDataPermissionIgnores.ignore(() ->
            projectMapper.selectList(Wrappers.<RpmProject>lambdaQuery()
                .eq(RpmProject::getProjectStatus, STATUS_IN_PROGRESS)));
        if (projects.isEmpty()) {
            return;
        }
        Map<Long, RpmProject> projectById = projects.stream()
            .filter(p -> p.getProjectId() != null)
            .collect(Collectors.toMap(RpmProject::getProjectId, p -> p, (a, b) -> a));
        List<Long> projectIds = new ArrayList<>(projectById.keySet());

        Map<Long, BigDecimal> lockedBudgetByProject = sumLockedBudgetByProject(projectIds);
        Map<Long, BigDecimal> executedByProject = sumExecutionByProject(projectIds, null);
        LocalDate idleWindowStart = LocalDate.now(ZoneId.systemDefault())
            .minusMonths(Math.max(1, warnProperties.getIdleMonths()));
        Map<Long, BigDecimal> recentExecutedByProject = sumExecutionByProject(projectIds, idleWindowStart);

        List<RpmBudgetWarnLog> existingLogs = warnLogMapper.selectList(
            Wrappers.<RpmBudgetWarnLog>lambdaQuery().in(RpmBudgetWarnLog::getProjectId, projectIds));
        Set<String> warnedKeys = existingLogs.stream()
            .map(l -> warnKey(l.getProjectId(), l.getWarnType(), l.getWarnKey()))
            .collect(Collectors.toSet());

        Map<Long, Set<Long>> declUserIdsByProjectId = loadDeclMembers(projectIds);

        // 执行率档位升序去重：配置档 + 100 用尽档
        Set<Integer> buckets = new TreeSet<>();
        if (warnProperties.getRateThresholdPercent() > 0 && warnProperties.getRateThresholdPercent() < 100) {
            buckets.add(warnProperties.getRateThresholdPercent());
        }
        buckets.add(100);

        Date now = new Date();
        for (RpmProject project : projects) {
            Long projectId = project.getProjectId();
            if (projectId == null) {
                continue;
            }
            BigDecimal totalBudget = lockedBudgetByProject.get(projectId);
            BigDecimal executed = executedByProject.getOrDefault(projectId, BigDecimal.ZERO);
            try {
                warnRateIfNeeded(project, totalBudget, executed, buckets, warnedKeys,
                    declUserIdsByProjectId, now);
                warnIdleIfNeeded(project, recentExecutedByProject.getOrDefault(projectId, BigDecimal.ZERO),
                    idleWindowStart, warnedKeys, declUserIdsByProjectId, now);
            } catch (Exception ex) {
                log.error("[budgetWarn] 项目预警推送失败 projectId={} error={}", projectId, ex.getMessage(), ex);
            }
        }
    }

    private void warnRateIfNeeded(RpmProject project, BigDecimal totalBudget, BigDecimal executed,
                                  Set<Integer> buckets, Set<String> warnedKeys,
                                  Map<Long, Set<Long>> declUserIdsByProjectId, Date now) {
        if (totalBudget == null || totalBudget.signum() <= 0) {
            return;
        }
        BigDecimal rate = executed.multiply(BigDecimal.valueOf(100))
            .divide(totalBudget, 2, RoundingMode.HALF_UP);
        for (Integer bucket : buckets) {
            if (rate.compareTo(BigDecimal.valueOf(bucket)) < 0) {
                continue;
            }
            String key = WARN_TYPE_RATE + "_" + bucket;
            if (!warnedKeys.add(warnKey(project.getProjectId(), WARN_TYPE_RATE, key))) {
                continue;
            }
            String subject = "预算执行预警（" + bucket + "%档）";
            String message = "预算执行预警：" + projectLine(project) + "\n"
                + "累计执行 " + executed.stripTrailingZeros().toPlainString() + " 元，"
                + "占锁定预算 " + rate.stripTrailingZeros().toPlainString() + "%（已达 " + bucket + "% 档位），"
                + "请项目负责人与财务关注执行进度与剩余额度。";
            push(project, subject, message, WARN_TYPE_RATE, key, rate, now, declUserIdsByProjectId);
        }
    }

    private void warnIdleIfNeeded(RpmProject project, BigDecimal recentExecuted, LocalDate idleWindowStart,
                                  Set<String> warnedKeys, Map<Long, Set<Long>> declUserIdsByProjectId, Date now) {
        Date anchor = project.getApprovePassTime() != null ? project.getApprovePassTime() : project.getCreateTime();
        if (anchor == null) {
            return;
        }
        LocalDate inProgressSince = anchor.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        // 进入在研时间需早于预警窗口起点，才判定「窗口内零执行」
        if (inProgressSince.isAfter(idleWindowStart)) {
            return;
        }
        if (recentExecuted.signum() > 0) {
            return;
        }
        int months = warnProperties.getIdleMonths();
        String key = WARN_TYPE_IDLE + "_" + months + "M";
        if (!warnedKeys.add(warnKey(project.getProjectId(), WARN_TYPE_IDLE, key))) {
            return;
        }
        String subject = "预算未启动提醒";
        String message = "预算未启动提醒：" + projectLine(project) + "\n"
            + "项目已进入在研超过 " + months + " 个月，近 " + months + " 个月无预算执行记录，"
            + "请确认预算执行计划是否按期启动。";
        push(project, subject, message, WARN_TYPE_IDLE, key, null, now, declUserIdsByProjectId);
    }

    private void push(RpmProject project, String subject, String message, String warnType, String key,
                      BigDecimal rateSnapshot, Date now, Map<Long, Set<Long>> declUserIdsByProjectId) {
        Set<Long> userIds = new HashSet<>();
        if (project.getLeaderUserId() != null) {
            userIds.add(project.getLeaderUserId());
        }
        userIds.addAll(declUserIdsByProjectId.getOrDefault(project.getProjectId(), Set.of()));
        if (userIds.isEmpty()) {
            return;
        }
        List<Long> userIdList = new ArrayList<>(userIds);
        String tenantId = project.getTenantId() == null ? "000000" : project.getTenantId();
        String link = "/rpm/funding/budgetManage?projectId=" + project.getProjectId();

        userMessageService.fanoutMessages(
            RpmMessageBizTypes.BUDGET_WARN, project.getProjectId(), 0,
            subject, message + "\n跳转：" + link, link, userIdList, tenantId);
        messageDispatchService.dispatchBudgetWarn(userIdList, subject, message);

        RpmBudgetWarnLog logRow = new RpmBudgetWarnLog();
        logRow.setTenantId(tenantId);
        logRow.setProjectId(project.getProjectId());
        logRow.setWarnType(warnType);
        logRow.setWarnKey(key);
        logRow.setRatePercent(rateSnapshot);
        logRow.setRemindTime(now);
        logRow.setCreateTime(now);
        logRow.setUpdateTime(now);
        logRow.setRemark("budget warn " + warnType + " " + key);
        warnLogMapper.insert(logRow);
    }

    private Map<Long, BigDecimal> sumLockedBudgetByProject(List<Long> projectIds) {
        List<RpmProjectBudget> budgets = RpmDataPermissionIgnores.ignore(() ->
            budgetMapper.selectList(Wrappers.<RpmProjectBudget>lambdaQuery()
                .in(RpmProjectBudget::getProjectId, projectIds)
                .eq(RpmProjectBudget::getBudgetStatus, BUDGET_STATUS_LOCKED)));
        Map<Long, BigDecimal> result = new HashMap<>();
        for (RpmProjectBudget b : budgets) {
            if (b.getProjectId() == null || b.getTotalAmount() == null) {
                continue;
            }
            result.merge(b.getProjectId(), b.getTotalAmount(), BigDecimal::add);
        }
        return result;
    }

    /** 按项目汇总执行额；windowStart 非空时仅累计该日期（含）之后的执行记录。 */
    private Map<Long, BigDecimal> sumExecutionByProject(List<Long> projectIds, LocalDate windowStart) {
        QueryWrapper<RpmBudgetExecution> qw = Wrappers.query();
        qw.select("project_id AS projectId", "COALESCE(SUM(amount),0) AS totalAmount");
        qw.in("project_id", projectIds);
        if (windowStart != null) {
            qw.ge("occur_date", java.sql.Date.valueOf(windowStart));
        }
        qw.groupBy("project_id");
        List<Map<String, Object>> rows = RpmDataPermissionIgnores.ignore(() -> executionMapper.selectMaps(qw));
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object pid = row.get("projectId");
            Object total = row.get("totalAmount");
            if (pid == null || total == null) {
                continue;
            }
            result.put(Long.parseLong(pid.toString()), new BigDecimal(total.toString()));
        }
        return result;
    }

    private Map<Long, Set<Long>> loadDeclMembers(List<Long> projectIds) {
        List<RpmProjectMember> declMembers = memberMapper.selectList(
            Wrappers.<RpmProjectMember>lambdaQuery()
                .in(RpmProjectMember::getProjectId, projectIds)
                .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        Map<Long, Set<Long>> map = new HashMap<>();
        for (RpmProjectMember m : declMembers) {
            if (m.getProjectId() == null || m.getUserId() == null) {
                continue;
            }
            map.computeIfAbsent(m.getProjectId(), k -> new HashSet<>()).add(m.getUserId());
        }
        return map;
    }

    private static String warnKey(Long projectId, String warnType, String key) {
        return projectId + ":" + warnType + ":" + key;
    }

    private static String projectLine(RpmProject p) {
        String projectNo = p.getProjectNo() == null ? "" : p.getProjectNo();
        String projectName = p.getProjectName() == null ? "" : p.getProjectName();
        return (projectNo.isBlank() ? "" : projectNo + " ") + projectName;
    }
}
