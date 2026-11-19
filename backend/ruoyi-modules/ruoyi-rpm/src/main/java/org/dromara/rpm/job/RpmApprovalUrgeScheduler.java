package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.config.RpmApprovalUrgeProperties;
import org.dromara.rpm.constant.RpmMessageBizTypes;
import org.dromara.rpm.domain.RpmApprovalUrgeLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
import org.dromara.rpm.domain.constant.RpmProjectClosureRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectTerminateStatus;
import org.dromara.rpm.mapper.RpmApprovalUrgeLogMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.message.RpmMessageDispatchService;
import org.dromara.rpm.service.IRpmUserMessageService;
import org.dromara.rpm.service.support.RpmApproverUserResolver;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 审批超时催办（业务优化 5.2）：申请提交超过阈值天数（默认 3 个自然日）未办结时，
 * 催办申请提交人 + 审批角色用户（rpm_manager/rpm_admin）。同一申请单每天最多催办一次。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmApprovalUrgeScheduler {

    private static final String BIZ_TERMINATE = "TERMINATE";
    private static final String BIZ_CHANGE = "CHANGE";
    private static final String BIZ_STATUS_REQ = "STATUS_REQ";
    private static final String BIZ_ACCEPTANCE = "ACCEPTANCE";
    private static final String BIZ_CLOSURE_REQ = "CLOSURE_REQ";
    private static final String BIZ_PROJECT_APPLY = "PROJECT_APPLY";

    /** 申报审批待办：预申报/正式申报审批中 */
    private static final String APPLY_PRE = "1";
    private static final String APPLY_FORMAL = "2";

    private final RpmProjectTerminateMapper terminateMapper;
    private final RpmProjectChangeMapper changeMapper;
    private final RpmProjectStatusRequestMapper statusRequestMapper;
    private final RpmProjectAcceptanceMapper acceptanceMapper;
    private final RpmProjectClosureRequestMapper closureRequestMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmApprovalUrgeLogMapper urgeLogMapper;
    private final RpmApproverUserResolver approverUserResolver;
    private final IRpmUserMessageService userMessageService;
    private final RpmMessageDispatchService messageDispatchService;
    private final RpmApprovalUrgeProperties urgeProperties;

    @Scheduled(cron = "${rpm.approval-urge.cron:0 0 10 * * ?}")
    public void urgeOverdueApprovals() {
        if (!urgeProperties.isEnabled()) {
            return;
        }
        if (!messageDispatchService.isApprovalUrgeEnabled()) {
            log.info("[approvalUrge] 无可用消息通道，跳过催办扫描");
            return;
        }
        int thresholdDays = Math.max(1, urgeProperties.getThresholdDays());
        Date threshold = Date.from(LocalDate.now(ZoneId.systemDefault())
            .minusDays(thresholdDays).atStartOfDay(ZoneId.systemDefault()).toInstant());
        String urgeDate = LocalDate.now(ZoneId.systemDefault()).toString();
        Set<Long> approverUserIds = approverUserResolver.resolveApproverUserIds();

        int urged = 0;
        urged += urgeTerminate(threshold, urgeDate, approverUserIds);
        urged += urgeChange(threshold, urgeDate, approverUserIds);
        urged += urgeStatusRequest(threshold, urgeDate, approverUserIds);
        urged += urgeAcceptance(threshold, urgeDate, approverUserIds);
        urged += urgeClosureRequest(threshold, urgeDate, approverUserIds);
        urged += urgeProjectApply(threshold, urgeDate, approverUserIds);
        if (urged > 0) {
            log.info("[approvalUrge] 本次催办 {} 条（阈值 {} 天）", urged, thresholdDays);
        }
    }

    private int urgeTerminate(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProjectTerminate> rows = RpmDataPermissionIgnores.ignore(() -> terminateMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectTerminate::getProjectId)
                .eq(RpmProjectTerminate::getTerminateStatus, RpmProjectTerminateStatus.SUBMITTED)
                .lt(RpmProjectTerminate::getSubmitTime, threshold)));
        int count = 0;
        for (RpmProjectTerminate row : rows) {
            count += urgeOne(BIZ_TERMINATE, row.getTerminateId(), row.getTenantId(),
                row.getSubmitUserId(), "项目终止申请", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    private int urgeChange(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProjectChange> rows = RpmDataPermissionIgnores.ignore(() -> changeMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectChange::getProjectId)
                .eq(RpmProjectChange::getChangeStatus, RpmProjectChangeStatus.APPROVING)
                .lt(RpmProjectChange::getApplyTime, threshold)));
        int count = 0;
        for (RpmProjectChange row : rows) {
            count += urgeOne(BIZ_CHANGE, row.getChangeId(), row.getTenantId(),
                row.getApplyUserId(), "项目变更申请", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    private int urgeStatusRequest(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProjectStatusRequest> rows = RpmDataPermissionIgnores.ignore(() -> statusRequestMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectStatusRequest::getProjectId)
                .eq(RpmProjectStatusRequest::getRequestStatus, RpmProjectStatusRequestStatus.SUBMITTED)
                .lt(RpmProjectStatusRequest::getSubmitTime, threshold)));
        int count = 0;
        for (RpmProjectStatusRequest row : rows) {
            count += urgeOne(BIZ_STATUS_REQ, row.getRequestId(), row.getTenantId(),
                row.getSubmitUserId(), "项目状态变更申请", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    private int urgeAcceptance(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProjectAcceptance> rows = RpmDataPermissionIgnores.ignore(() -> acceptanceMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectAcceptance::getProjectId)
                .eq(RpmProjectAcceptance::getAcceptanceStatus, RpmProjectAcceptanceStatus.SUBMITTED)
                .lt(RpmProjectAcceptance::getSubmitTime, threshold)));
        int count = 0;
        for (RpmProjectAcceptance row : rows) {
            count += urgeOne(BIZ_ACCEPTANCE, row.getAcceptanceId(), row.getTenantId(),
                row.getSubmitUserId(), "项目验收评审申请", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    private int urgeClosureRequest(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProjectClosureRequest> rows = RpmDataPermissionIgnores.ignore(() -> closureRequestMapper.selectList(
            RpmActiveProjectQueries.lambdaQuery(RpmProjectClosureRequest::getProjectId)
                .eq(RpmProjectClosureRequest::getRequestStatus, RpmProjectClosureRequestStatus.SUBMITTED)
                .lt(RpmProjectClosureRequest::getSubmitTime, threshold)));
        int count = 0;
        for (RpmProjectClosureRequest row : rows) {
            count += urgeOne(BIZ_CLOSURE_REQ, row.getRequestId(), row.getTenantId(),
                row.getSubmitUserId(), "项目结题完结申请", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    /** 申报审批待办：预申报/正式申报停留超阈值（审批管理页或流程中心办理）。 */
    private int urgeProjectApply(Date threshold, String urgeDate, Set<Long> approverUserIds) {
        List<RpmProject> rows = RpmDataPermissionIgnores.ignore(() -> projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .in(RpmProject::getApplyStatus, APPLY_PRE, APPLY_FORMAL)
                .lt(RpmProject::getUpdateTime, threshold)));
        int count = 0;
        for (RpmProject row : rows) {
            count += urgeOne(BIZ_PROJECT_APPLY, row.getProjectId(), row.getTenantId(),
                row.getApplicantUserId(), "项目申报审批", row.getProjectId(), thresholdDays(), urgeDate, approverUserIds);
        }
        return count;
    }

    /**
     * 单条催办：幂等（每天一次）→ 站内信（提交人+审批角色）→ 外部通道。
     *
     * @return 实际发送条数（0/1）
     */
    private int urgeOne(String bizType, Long bizId, String tenantId, Long submitterUserId,
                        String bizLabel, Long projectId, int days, String urgeDate, Set<Long> approverUserIds) {
        if (bizId == null) {
            return 0;
        }
        String tid = tenantId == null ? "000000" : tenantId;
        // 幂等：当天已催则跳过
        Long urged = urgeLogMapper.selectCount(Wrappers.<RpmApprovalUrgeLog>lambdaQuery()
            .eq(RpmApprovalUrgeLog::getTenantId, tid)
            .eq(RpmApprovalUrgeLog::getBizType, bizType)
            .eq(RpmApprovalUrgeLog::getBizId, bizId)
            .eq(RpmApprovalUrgeLog::getUrgeDate, urgeDate));
        if (urged != null && urged > 0) {
            return 0;
        }
        Set<Long> userIds = new HashSet<>(approverUserIds);
        if (submitterUserId != null) {
            userIds.add(submitterUserId);
        }
        if (userIds.isEmpty()) {
            return 0;
        }
        try {
            String subject = "审批超时催办";
            String link = "/rpm/approval/manage";
            String message = bizLabel + "已停留超过 " + days + " 天未办结（单号 " + bizId
                + (projectId != null ? "，项目ID " + projectId : "") + "），请相关人员尽快处理。";
            userMessageService.fanoutMessages(RpmMessageBizTypes.APPROVAL_URGE, bizId, 0,
                subject, message + "\n跳转：" + link, link, new ArrayList<>(userIds), tid);
            messageDispatchService.dispatchApprovalUrge(new ArrayList<>(userIds), subject, message);

            RpmApprovalUrgeLog logRow = new RpmApprovalUrgeLog();
            logRow.setTenantId(tid);
            logRow.setBizType(bizType);
            logRow.setBizId(bizId);
            logRow.setUrgeDate(urgeDate);
            Date now = new Date();
            logRow.setUrgeTime(now);
            logRow.setCreateTime(now);
            logRow.setRemark("approval urge " + bizLabel);
            urgeLogMapper.insert(logRow);
            return 1;
        } catch (Exception ex) {
            log.error("[approvalUrge] 催办失败 bizType={} bizId={} error={}", bizType, bizId, ex.getMessage(), ex);
            return 0;
        }
    }

    private int thresholdDays() {
        return Math.max(1, urgeProperties.getThresholdDays());
    }
}
