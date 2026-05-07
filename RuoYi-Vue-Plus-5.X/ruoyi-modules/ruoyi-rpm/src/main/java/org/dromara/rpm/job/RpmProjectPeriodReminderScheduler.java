package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.sse.dto.SseMessageDto;
import org.dromara.common.sse.utils.SseMessageUtils;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectPeriodRemindLog;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRemindLogMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 月度/阶段填报提醒（缺失月度填报则推送站内信）
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmProjectPeriodReminderScheduler {

    private static final String MODE_MONTHLY = "MONTHLY";
    private static final String MEMBER_ROLE_DECL = "DECL";

    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_SUSPENDED = "SUSPENDED";
    private static final String STATUS_PENDING_ACCEPTANCE = "PENDING_ACCEPTANCE";

    private static final DateTimeFormatter BIZ_YM_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final RpmProjectMapper projectMapper;
    private final RpmProjectPeriodRecordMapper recordMapper;
    private final RpmProjectMemberMapper memberMapper;
    private final RpmProjectPeriodRemindLogMapper remindLogMapper;

    /**
     * 首次提醒：默认每月 5 日 09:00（生产）。
     * 开发联调可在 application-dev.yml 配置 rpm.period-remind.first-cron 覆盖为分钟级。
     */
    @Scheduled(cron = "${rpm.period-remind.first-cron:0 0 9 5 * ?}")
    public void remindMonthlyFirst() {
        doRemind(1);
    }

    /**
     * 二次提醒：默认每月 10 日 09:00（生产）。
     * 开发联调可在 application-dev.yml 配置 rpm.period-remind.second-cron 覆盖为分钟级。
     */
    @Scheduled(cron = "${rpm.period-remind.second-cron:0 0 9 10 * ?}")
    public void remindMonthlySecond() {
        doRemind(2);
    }

    private void doRemind(int remindSeq) {
        if (!SseMessageUtils.isEnable()) {
            log.info("[periodRemind] SSE未开启，跳过提醒。remindSeq={}", remindSeq);
            return;
        }

        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        YearMonth targetYm = YearMonth.from(now).minusMonths(1);
        String bizYearMonth = targetYm.format(BIZ_YM_FMT);

        Date nowDate = new Date();
        List<String> statuses = List.of(
            STATUS_IN_PROGRESS,
            STATUS_SUSPENDED,
            STATUS_PENDING_ACCEPTANCE
        );

        // 1) 找出目标状态下的在研项目
        // 定时任务执行时没有登录态，项目 mapper 上的 @DataPermission 可能导致过滤/异常
        // 因此这里显式忽略数据权限，确保全量扫描。
        List<RpmProject> projects = DataPermissionHelper.ignore(() ->
            projectMapper.selectList(
                Wrappers.<RpmProject>lambdaQuery()
                    .in(RpmProject::getProjectStatus, statuses)));
        if (projects.isEmpty()) {
            return;
        }

        List<Long> projectIds = projects.stream()
            .map(RpmProject::getProjectId)
            .filter(id -> id != null)
            .collect(Collectors.toList());
        if (projectIds.isEmpty()) {
            return;
        }

        // 2) 这些项目里，哪些已经有“目标月份”的月度填报
        List<RpmProjectPeriodRecord> existedRecords = recordMapper.selectList(
            Wrappers.<RpmProjectPeriodRecord>lambdaQuery()
                .in(RpmProjectPeriodRecord::getProjectId, projectIds)
                .eq(RpmProjectPeriodRecord::getRecordMode, MODE_MONTHLY)
                .eq(RpmProjectPeriodRecord::getBizYearMonth, bizYearMonth));
        Set<Long> existedProjectIds = existedRecords.stream()
            .map(RpmProjectPeriodRecord::getProjectId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        // 3) 幂等：查“目标月份 + 当前提醒序号”已经推送过的项目
        List<RpmProjectPeriodRemindLog> existingLogs = remindLogMapper.selectList(
            Wrappers.<RpmProjectPeriodRemindLog>lambdaQuery()
                .in(RpmProjectPeriodRemindLog::getProjectId, projectIds)
                .eq(RpmProjectPeriodRemindLog::getBizYearMonth, bizYearMonth)
                .eq(RpmProjectPeriodRemindLog::getRemindSeq, remindSeq));
        Set<Long> remindedProjectIds = existingLogs.stream()
            .map(RpmProjectPeriodRemindLog::getProjectId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        // 4) 预拉取 DECL 成员，减少 N+1 查询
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

        // 5) 逐项目推送并写幂等日志
        for (RpmProject p : projects) {
            if (p.getProjectId() == null) {
                continue;
            }
            Long projectId = p.getProjectId();
            if (existedProjectIds.contains(projectId)) {
                continue;
            }
            if (remindedProjectIds.contains(projectId)) {
                continue;
            }

            // 发送给：项目负责人 + DECL 成员（去重）
            Set<Long> userIds = new HashSet<>();
            if (p.getLeaderUserId() != null) {
                userIds.add(p.getLeaderUserId());
            }
            userIds.addAll(declUserIdsByProjectId.getOrDefault(projectId, Set.of()));
            List<Long> userIdList = new ArrayList<>(userIds);

            String message = buildMessage(p, bizYearMonth, remindSeq, projectId);
            try {
                if (!userIdList.isEmpty()) {
                    SseMessageDto dto = new SseMessageDto();
                    dto.setUserIds(userIdList);
                    dto.setMessage(message);
                    SseMessageUtils.publishMessage(dto);
                }

                // 无论是否成功投递到用户（也可能用户未在线），都先写入日志避免重复轰炸
                // 若希望“投递失败才写日志”，可在这里把 publishMessage 放进更细粒度的 try/catch 决定是否写日志。
                RpmProjectPeriodRemindLog log = new RpmProjectPeriodRemindLog();
                log.setTenantId(p.getTenantId() == null ? "000000" : p.getTenantId());
                log.setProjectId(projectId);
                log.setBizYearMonth(bizYearMonth);
                log.setRemindSeq(remindSeq);
                log.setRemindTime(nowDate);
                log.setCreateTime(nowDate);
                log.setUpdateTime(nowDate);
                log.setRemark("period monthly remind");
                remindLogMapper.insert(log);
            } catch (Exception ex) {
                log.error("[periodRemind] 推送失败 projectId={} bizYearMonth={} remindSeq={} error={}", projectId, bizYearMonth, remindSeq, ex.getMessage());
            }
        }
    }

    private String buildMessage(RpmProject p, String bizYearMonth, int remindSeq, Long projectId) {
        String projectNo = p.getProjectNo() == null ? "" : p.getProjectNo();
        String projectName = p.getProjectName() == null ? "" : p.getProjectName();
        String projectNameLine = (projectNo.isBlank() ? "" : projectNo + " ") + projectName;

        String suffix;
        if (remindSeq == 1) {
            suffix = "首次提醒：请尽快补齐该项目在 " + bizYearMonth + " 的月度填报（截止 10 日 09:00）。";
        } else {
            suffix = "二次提醒：仍未完成该项目在 " + bizYearMonth + " 的月度填报，请尽快补齐（截止当日）。";
        }

        return "月度填报待完成：" + projectNameLine + "\n" +
            suffix + "\n" +
            "跳转：/rpm/periodRecord?projectId=" + projectId;
    }
}

