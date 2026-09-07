package org.dromara.rpm.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 巡检 RPM 从库侧流程关联缺口：立项审批中无实例、草稿仍挂实例。
 * <p>不访问主库工作流表；跨库孤儿流需结合主库实例与本日志人工核对。</p>
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmWorkflowOrphanInspectorScheduler {

    private static final String APPLY_DRAFT = "0";
    private static final int SAMPLE_LIMIT = 200;

    private final RpmProjectMapper projectMapper;

    @Scheduled(cron = "${rpm.workflow-orphan.cron:0 20 8 * * ?}")
    public void inspect() {
        RpmDataPermissionIgnores.ignore(this::doInspect);
    }

    private void doInspect() {
        List<RpmProject> missingLink = projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .select(RpmProject::getProjectId, RpmProject::getApplyStatus, RpmProject::getProjectStatus)
                .eq(RpmProject::getProjectStatus, RpmProjectStatus.APPROVING)
                .isNull(RpmProject::getFlowInstanceId)
                .last("LIMIT " + SAMPLE_LIMIT));
        if (!missingLink.isEmpty()) {
            log.warn("[workflow-orphan] business_link_missing_total={} sampleProjectIds={}",
                missingLink.size(),
                missingLink.stream().map(RpmProject::getProjectId).toList());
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
    }
}
