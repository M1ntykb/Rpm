package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmMilestoneRemindLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.mapper.RpmMilestoneRemindLogMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.message.RpmMessageDispatchService;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 里程碑临期提醒：计划日前 7/3/1 天，未完成则推送；完成后不再提醒。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmMilestoneReminderScheduler {

    private static final String MEMBER_ROLE_DECL = "DECL";
    private static final List<Integer> DAYS_BEFORE = List.of(7, 3, 1);

    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_SUSPENDED = "SUSPENDED";
    private static final String STATUS_PENDING_ACCEPTANCE = "PENDING_ACCEPTANCE";

    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectMemberMapper memberMapper;
    private final RpmMilestoneRemindLogMapper remindLogMapper;
    private final IRpmUserMessageService userMessageService;
    private final RpmMessageDispatchService messageDispatchService;

    @Scheduled(cron = "${rpm.milestone-remind.cron:0 0 9 * * ?}")
    public void remindApproachingMilestones() {
        if (!messageDispatchService.isMilestoneRemindEnabled()) {
            log.info("[milestoneRemind] 无可用消息通道，跳过提醒");
            return;
        }

        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Date nowDate = new Date();

        List<String> projectStatuses = List.of(
            STATUS_IN_PROGRESS, STATUS_SUSPENDED, STATUS_PENDING_ACCEPTANCE);

        List<RpmProject> projects = RpmDataPermissionIgnores.ignore(() ->
            projectMapper.selectList(
                Wrappers.<RpmProject>lambdaQuery()
                    .in(RpmProject::getProjectStatus, projectStatuses)));
        if (projects.isEmpty()) {
            return;
        }

        Map<Long, RpmProject> projectById = projects.stream()
            .filter(p -> p.getProjectId() != null)
            .collect(Collectors.toMap(RpmProject::getProjectId, p -> p, (a, b) -> a));
        List<Long> projectIds = new ArrayList<>(projectById.keySet());

        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .in(RpmProjectMilestone::getProjectId, projectIds)
                .ne(RpmProjectMilestone::getMilestoneStatus, RpmMessageBizTypes.MILESTONE_STATUS_COMPLETED)
                .isNotNull(RpmProjectMilestone::getPlanDate));
        if (milestones.isEmpty()) {
            return;
        }

        List<Long> milestoneIds = milestones.stream()
            .map(RpmProjectMilestone::getMilestoneId)
            .filter(id -> id != null)
            .toList();

        List<RpmMilestoneRemindLog> existingLogs = remindLogMapper.selectList(
            Wrappers.<RpmMilestoneRemindLog>lambdaQuery()
                .in(RpmMilestoneRemindLog::getMilestoneId, milestoneIds));
        Set<String> remindedKeys = existingLogs.stream()
            .map(l -> l.getMilestoneId() + ":" + l.getDaysBefore())
            .collect(Collectors.toSet());

        List<RpmProjectMember> declMembers = memberMapper.selectList(
            Wrappers.<RpmProjectMember>lambdaQuery()
                .in(RpmProjectMember::getProjectId, projectIds)
                .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        Map<Long, Set<Long>> declUserIdsByProjectId = new HashMap<>();
        for (RpmProjectMember m : declMembers) {
            if (m.getProjectId() == null || m.getUserId() == null) {
                continue;
            }
            declUserIdsByProjectId
                .computeIfAbsent(m.getProjectId(), _k -> new HashSet<>())
                .add(m.getUserId());
        }

        for (RpmProjectMilestone ms : milestones) {
            if (ms.getMilestoneId() == null || ms.getPlanDate() == null || ms.getProjectId() == null) {
                continue;
            }
            // 提醒提前量：里程碑自定义（remind_days_before，如 14,7,1）优先，否则默认 7/3/1
            List<Integer> daysBeforeList = resolveDaysBefore(ms.getRemindDaysBefore());
            LocalDate planDate = toLocalDate(ms.getPlanDate());
            long days = ChronoUnit.DAYS.between(today, planDate);
            if (!daysBeforeList.contains((int) days)) {
                continue;
            }
            int daysBefore = (int) days;
            String key = ms.getMilestoneId() + ":" + daysBefore;
            if (remindedKeys.contains(key)) {
                continue;
            }

            RpmProject project = projectById.get(ms.getProjectId());
            if (project == null) {
                continue;
            }

            Set<Long> userIds = new HashSet<>();
            if (project.getLeaderUserId() != null) {
                userIds.add(project.getLeaderUserId());
            }
            userIds.addAll(declUserIdsByProjectId.getOrDefault(ms.getProjectId(), Set.of()));
            List<Long> userIdList = new ArrayList<>(userIds);

            String message = buildMessage(project, ms, daysBefore);
            String title = "里程碑临期提醒（" + daysBefore + "天）";
            String link = "/rpm/execution/milestone?projectId=" + ms.getProjectId();
            String tenantId = project.getTenantId() == null ? "000000" : project.getTenantId();

            try {
                userMessageService.fanoutMessages(
                    RpmMessageBizTypes.MILESTONE_REMIND,
                    ms.getMilestoneId(),
                    daysBefore,
                    title,
                    message,
                    link,
                    userIdList,
                    tenantId);

                if (!userIdList.isEmpty()) {
                    messageDispatchService.dispatchMilestoneRemind(userIdList, message);
                }

                RpmMilestoneRemindLog logRow = new RpmMilestoneRemindLog();
                logRow.setTenantId(tenantId);
                logRow.setMilestoneId(ms.getMilestoneId());
                logRow.setProjectId(ms.getProjectId());
                logRow.setDaysBefore(daysBefore);
                logRow.setRemindTime(nowDate);
                logRow.setCreateTime(nowDate);
                logRow.setUpdateTime(nowDate);
                logRow.setRemark("milestone approaching remind");
                remindLogMapper.insert(logRow);
                remindedKeys.add(key);
            } catch (Exception ex) {
                log.error("[milestoneRemind] 推送失败 milestoneId={} daysBefore={} error={}",
                    ms.getMilestoneId(), daysBefore, ex.getMessage(), ex);
            }
        }
    }

    private static LocalDate toLocalDate(Date date) {
        if (date instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** 解析自定义提醒提前量（逗号分隔天数，非法项忽略）；空则回退默认 7/3/1。 */
    private static List<Integer> resolveDaysBefore(String remindDaysBefore) {
        if (remindDaysBefore == null || remindDaysBefore.isBlank()) {
            return DAYS_BEFORE;
        }
        List<Integer> parsed = new ArrayList<>();
        for (String part : remindDaysBefore.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                int v = Integer.parseInt(trimmed);
                if (v > 0 && v <= 365) {
                    parsed.add(v);
                }
            } catch (NumberFormatException ignored) {
                // 非法项忽略
            }
        }
        return parsed.isEmpty() ? DAYS_BEFORE : parsed;
    }

    private String buildMessage(RpmProject p, RpmProjectMilestone ms, int daysBefore) {
        String projectNo = p.getProjectNo() == null ? "" : p.getProjectNo();
        String projectName = p.getProjectName() == null ? "" : p.getProjectName();
        String projectLine = (projectNo.isBlank() ? "" : projectNo + " ") + projectName;
        String milestoneName = ms.getMilestoneName() == null ? "" : ms.getMilestoneName();
        return "里程碑临期：" + projectLine + "\n"
            + "节点「" + milestoneName + "」将在 " + daysBefore + " 天后到期，请尽快推进。\n"
            + "跳转：/rpm/project/milestone?projectId=" + ms.getProjectId();
    }
}
