package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.springframework.stereotype.Component;

/**
 * 将 Outbox 起流成功后的 {@code flowInstanceId} 回写到业务实体。
 */
@Component
@RequiredArgsConstructor
public class RpmWorkflowOutboxWriteBack {

    private final RpmProjectMapper projectMapper;
    private final RpmProjectClosureRequestMapper closureRequestMapper;
    private final RpmProjectStatusRequestMapper statusRequestMapper;
    private final RpmProjectChangeMapper changeMapper;
    private final RpmProjectAcceptanceMapper acceptanceMapper;
    private final RpmProjectTerminateMapper terminateMapper;
    private final RpmProjectUpgradeMapper upgradeMapper;

    public boolean projectExists(Long projectId) {
        return RpmDataPermissionIgnores.ignore("workflow-outbox:project-exists", () -> projectMapper.selectById(projectId) != null);
    }

    public void writeFlowInstanceId(RpmWorkflowOutboxEntityType entityType, Long entityId, Long flowInstanceId) {
        if (entityType == null || entityId == null || flowInstanceId == null) {
            throw new IllegalArgumentException("write-back requires entityType, entityId and flowInstanceId");
        }
        switch (entityType) {
            case PROJECT -> writeProject(entityId, flowInstanceId);
            case CLOSURE_REQUEST -> writeClosure(entityId, flowInstanceId);
            case STATUS_REQUEST -> writeStatusRequest(entityId, flowInstanceId);
            case CHANGE -> writeChange(entityId, flowInstanceId);
            case ACCEPTANCE -> writeAcceptance(entityId, flowInstanceId);
            case TERMINATE -> writeTerminate(entityId, flowInstanceId);
            case UPGRADE -> writeUpgrade(entityId, flowInstanceId);
            case PROJECT_DELETE -> throw new IllegalArgumentException("project deletion has no flow instance to write back");
        }
    }

    private void writeProject(Long projectId, Long flowInstanceId) {
        RpmProject current = projectMapper.selectById(projectId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "PROJECT", projectId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = projectMapper.update(null, Wrappers.<RpmProject>lambdaUpdate()
            .set(RpmProject::getFlowInstanceId, flowInstanceId)
            .eq(RpmProject::getProjectId, projectId)
            .and(w -> w.isNull(RpmProject::getFlowInstanceId).or().eq(RpmProject::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("PROJECT write-back affected 0 rows, projectId=" + projectId);
        }
    }

    private void writeClosure(Long requestId, Long flowInstanceId) {
        RpmProjectClosureRequest current = closureRequestMapper.selectById(requestId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "CLOSURE_REQUEST", requestId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = closureRequestMapper.update(null, Wrappers.<RpmProjectClosureRequest>lambdaUpdate()
            .set(RpmProjectClosureRequest::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectClosureRequest::getRequestId, requestId)
            .and(w -> w.isNull(RpmProjectClosureRequest::getFlowInstanceId)
                .or().eq(RpmProjectClosureRequest::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("CLOSURE_REQUEST write-back affected 0 rows, requestId=" + requestId);
        }
    }

    private void writeStatusRequest(Long requestId, Long flowInstanceId) {
        RpmProjectStatusRequest current = statusRequestMapper.selectById(requestId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "STATUS_REQUEST", requestId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = statusRequestMapper.update(null, Wrappers.<RpmProjectStatusRequest>lambdaUpdate()
            .set(RpmProjectStatusRequest::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectStatusRequest::getRequestId, requestId)
            .and(w -> w.isNull(RpmProjectStatusRequest::getFlowInstanceId)
                .or().eq(RpmProjectStatusRequest::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("STATUS_REQUEST write-back affected 0 rows, requestId=" + requestId);
        }
    }

    private void writeChange(Long changeId, Long flowInstanceId) {
        RpmProjectChange current = changeMapper.selectById(changeId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "CHANGE", changeId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = changeMapper.update(null, Wrappers.<RpmProjectChange>lambdaUpdate()
            .set(RpmProjectChange::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectChange::getChangeId, changeId)
            .and(w -> w.isNull(RpmProjectChange::getFlowInstanceId)
                .or().eq(RpmProjectChange::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("CHANGE write-back affected 0 rows, changeId=" + changeId);
        }
    }

    private void writeAcceptance(Long acceptanceId, Long flowInstanceId) {
        RpmProjectAcceptance current = acceptanceMapper.selectById(acceptanceId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "ACCEPTANCE", acceptanceId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = acceptanceMapper.update(null, Wrappers.<RpmProjectAcceptance>lambdaUpdate()
            .set(RpmProjectAcceptance::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectAcceptance::getAcceptanceId, acceptanceId)
            .and(w -> w.isNull(RpmProjectAcceptance::getFlowInstanceId)
                .or().eq(RpmProjectAcceptance::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("ACCEPTANCE write-back affected 0 rows, acceptanceId=" + acceptanceId);
        }
    }

    private void writeTerminate(Long terminateId, Long flowInstanceId) {
        RpmProjectTerminate current = terminateMapper.selectById(terminateId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "TERMINATE", terminateId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = terminateMapper.update(null, Wrappers.<RpmProjectTerminate>lambdaUpdate()
            .set(RpmProjectTerminate::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectTerminate::getTerminateId, terminateId)
            .and(w -> w.isNull(RpmProjectTerminate::getFlowInstanceId)
                .or().eq(RpmProjectTerminate::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("TERMINATE write-back affected 0 rows, terminateId=" + terminateId);
        }
    }

    private void writeUpgrade(Long upgradeId, Long flowInstanceId) {
        RpmProjectUpgrade current = upgradeMapper.selectById(upgradeId);
        assertCompatible(current == null ? null : current.getFlowInstanceId(), flowInstanceId, "UPGRADE", upgradeId);
        if (current != null && flowInstanceId.equals(current.getFlowInstanceId())) {
            return;
        }
        int n = upgradeMapper.update(null, Wrappers.<RpmProjectUpgrade>lambdaUpdate()
            .set(RpmProjectUpgrade::getFlowInstanceId, flowInstanceId)
            .eq(RpmProjectUpgrade::getUpgradeId, upgradeId)
            .and(w -> w.isNull(RpmProjectUpgrade::getFlowInstanceId)
                .or().eq(RpmProjectUpgrade::getFlowInstanceId, flowInstanceId)));
        if (n <= 0) {
            throw new IllegalStateException("UPGRADE write-back affected 0 rows, upgradeId=" + upgradeId);
        }
    }

    private static void assertCompatible(Long existing, Long incoming, String type, Long entityId) {
        if (existing != null && !existing.equals(incoming)) {
            throw new IllegalStateException(
                type + " already linked to different flowInstanceId existing=" + existing
                    + " incoming=" + incoming + " entityId=" + entityId);
        }
    }
}
