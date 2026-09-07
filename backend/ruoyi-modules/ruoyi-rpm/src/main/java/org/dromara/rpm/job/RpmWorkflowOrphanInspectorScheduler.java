package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 巡检 RPM 从库侧流程关联缺口：立项审批中无实例、预申报无实例、草稿仍挂实例。
 * <p>打开态 Outbox 不算业务未关联（消费者会回写）。跨库孤儿流需结合主库实例与本日志人工核对。</p>
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmWorkflowOrphanInspectorScheduler {

    private static final String APPLY_DRAFT = "0";
    private static final String APPLY_PRE = "1";
    private static final int PAGE_SIZE = 200;
    private static final int SAMPLE_LOG = 20;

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

        List<RpmProject> approvingMissing = loadPagedProjects(q -> q
            .eq(RpmProject::getProjectStatus, RpmProjectStatus.APPROVING)
            .isNull(RpmProject::getFlowInstanceId));
        List<RpmProject> trueMissing = approvingMissing.stream()
            .filter(p -> !pendingOutboxProjects.contains(p.getProjectId()))
            .toList();
        if (!trueMissing.isEmpty()) {
            log.warn("[workflow-orphan] business_link_missing_total={} sampleProjectIds={}",
                trueMissing.size(), sampleIds(trueMissing));
        }

        List<RpmProject> leftover = loadPagedProjects(q -> q
            .eq(RpmProject::getApplyStatus, APPLY_DRAFT)
            .isNotNull(RpmProject::getFlowInstanceId));
        if (!leftover.isEmpty()) {
            log.warn("[workflow-orphan] leftover_flow_on_draft_total={} sampleProjectIds={}",
                leftover.size(), sampleIds(leftover));
        }

        List<RpmProject> preApplyMissing = loadPagedProjects(q -> q
            .eq(RpmProject::getApplyStatus, APPLY_PRE)
            .isNull(RpmProject::getFlowInstanceId));
        List<RpmProject> truePreMissing = preApplyMissing.stream()
            .filter(p -> !pendingOutboxProjects.contains(p.getProjectId()))
            .toList();
        if (!truePreMissing.isEmpty()) {
            log.warn("[workflow-orphan] pre_apply_link_missing_total={} sampleProjectIds={}",
                truePreMissing.size(), sampleIds(truePreMissing));
        }

        int pendingOutbox = pendingOutboxProjects.size();
        if (pendingOutbox > 0) {
            log.info("[workflow-orphan] workflow_outbox_pending_projects={} (excluded from business_link_missing/pre_apply_link_missing)",
                pendingOutbox);
        }
        return new RpmWorkflowOrphanInspectStats(
            trueMissing.size(), leftover.size(), pendingOutbox, truePreMissing.size());
    }

    /**
     * 打开态 Outbox 按 outboxId 分页加载，避免 LIMIT 截断导致 business_link_missing 假阳性。
     */
    private Set<Long> loadOpenOutboxProjectIds() {
        Set<Long> ids = new HashSet<>();
        long lastId = 0L;
        while (true) {
            long cursor = lastId;
            List<RpmWorkflowOutbox> batch = outboxMapper.selectList(
                Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                    .select(RpmWorkflowOutbox::getOutboxId, RpmWorkflowOutbox::getProjectId)
                    .eq(RpmWorkflowOutbox::getEntityType, RpmWorkflowOutboxEntityType.PROJECT.name())
                    .in(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.OPEN)
                    .gt(RpmWorkflowOutbox::getOutboxId, cursor)
                    .orderByAsc(RpmWorkflowOutbox::getOutboxId)
                    .last("LIMIT " + PAGE_SIZE));
            if (batch == null || batch.isEmpty()) {
                break;
            }
            for (RpmWorkflowOutbox row : batch) {
                if (row.getProjectId() != null) {
                    ids.add(row.getProjectId());
                }
                if (row.getOutboxId() != null) {
                    lastId = row.getOutboxId();
                }
            }
            if (batch.size() < PAGE_SIZE) {
                break;
            }
        }
        return ids;
    }

    private List<RpmProject> loadPagedProjects(Consumer<LambdaQueryWrapper<RpmProject>> extra) {
        List<RpmProject> acc = new ArrayList<>();
        long lastId = 0L;
        while (true) {
            long cursor = lastId;
            LambdaQueryWrapper<RpmProject> q = Wrappers.lambdaQuery();
            q.select(RpmProject::getProjectId, RpmProject::getApplyStatus,
                RpmProject::getProjectStatus, RpmProject::getFlowInstanceId);
            extra.accept(q);
            q.gt(RpmProject::getProjectId, cursor);
            q.orderByAsc(RpmProject::getProjectId);
            q.last("LIMIT " + PAGE_SIZE);
            List<RpmProject> batch = projectMapper.selectList(q);
            if (batch == null || batch.isEmpty()) {
                break;
            }
            acc.addAll(batch);
            Long maxId = batch.get(batch.size() - 1).getProjectId();
            if (maxId == null || batch.size() < PAGE_SIZE) {
                break;
            }
            lastId = maxId;
        }
        return acc;
    }

    private static List<Long> sampleIds(List<RpmProject> rows) {
        return rows.stream().map(RpmProject::getProjectId).limit(SAMPLE_LOG).collect(Collectors.toList());
    }

    public record RpmWorkflowOrphanInspectStats(
        int businessLinkMissing, int leftoverOnDraft, int pendingOutboxProjects, int preApplyLinkMissing) {
    }
}
