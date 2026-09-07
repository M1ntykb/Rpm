package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.common.tenant.helper.TenantHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 巡检 RPM 从库侧流程关联缺口：立项审批中无实例、草稿仍挂实例。
 * <p>待处理 Outbox 不算业务未关联（消费者会回写）。跨库孤儿流需结合主库实例与本日志人工核对。</p>
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmWorkflowOrphanInspectorScheduler {

    private static final String APPLY_DRAFT = "0";
    private static final String STATUS_APPROVING = "APPROVING";
    private static final int SAMPLE_LIMIT = 200;

    private final RpmProjectMapper projectMapper;
    private final RpmWorkflowOutboxMapper outboxMapper;

    @Scheduled(cron = "${rpm.workflow-orphan.cron:0 20 8 * * ?}")
    public void inspect() {
        inspectNow();
    }

    public RpmWorkflowOrphanInspectStats inspectNow() {
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-orphan", this::doInspect));
    }

    private RpmWorkflowOrphanInspectStats doInspect() {
        Set<Long> pendingOutboxProjects = loadOpenOutboxProjectIds();
        List<RpmProject> missingLink = projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .select(RpmProject::getProjectId, RpmProject::getApplyStatus, RpmProject::getProjectStatus)
                .eq(RpmProject::getProjectStatus, STATUS_APPROVING)
                .isNull(RpmProject::getFlowInstanceId)
                .last("LIMIT " + SAMPLE_LIMIT));
        List<RpmProject> trueMissing = missingLink.stream()
            .filter(p -> !pendingOutboxProjects.contains(p.getProjectId()))
            .toList();
        if (!trueMissing.isEmpty()) {
            log.warn("[workflow-orphan] business_link_missing_total={} sampleProjectIds={}",
                trueMissing.size(),
                trueMissing.stream().map(RpmProject::getProjectId).toList());
        }

        List<RpmProject> leftover = projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .select(RpmProject::getProjectId, RpmProject::getApplyStatus, RpmProject::getFlowInstanceId)
                .eq(RpmProject::getApplyStatus, APPLY_DRAFT)
                .isNotNull(RpmProject::getFlowInstanceId)
                .last("LIMIT " + SAMPLE_LIMIT));
        if (!leftover.isEmpty()) {
            log.warn("[workflow-orphan] leftover_flow_on_draft_total={} sampleProjectIds={}",
                leftover.size(),
                leftover.stream().map(RpmProject::getProjectId).toList());
        }
        int pendingOutbox = pendingOutboxProjects.size();
        if (pendingOutbox > 0) {
            log.info("[workflow-orphan] workflow_outbox_pending_projects={} (excluded from business_link_missing)",
                pendingOutbox);
        }
        return new RpmWorkflowOrphanInspectStats(trueMissing.size(), leftover.size(), pendingOutbox);
    }

    private Set<Long> loadOpenOutboxProjectIds() {
        List<RpmWorkflowOutbox> open = outboxMapper.selectList(
            Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                .select(RpmWorkflowOutbox::getProjectId)
                .eq(RpmWorkflowOutbox::getEntityType, RpmWorkflowOutboxEntityType.PROJECT.name())
                .in(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.OPEN)
                .last("LIMIT " + SAMPLE_LIMIT));
        if (open == null || open.isEmpty()) {
            return Set.of();
        }
        return open.stream()
            .map(RpmWorkflowOutbox::getProjectId)
            .filter(id -> id != null)
            .collect(Collectors.toCollection(HashSet::new));
    }

    public record RpmWorkflowOrphanInspectStats(int businessLinkMissing, int leftoverOnDraft, int pendingOutboxProjects) {
    }
}
