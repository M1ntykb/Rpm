package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;

/**
 * 写入 Outbox 的起流命令（与外层从库事务同提交）。
 */
public final class RpmWorkflowOutboxCommand {

    private final RpmWorkflowOutboxEntityType entityType;
    private final Long entityId;
    private final Long projectId;
    private final String tenantId;
    private final StartProcessDTO startProcess;

    private RpmWorkflowOutboxCommand(RpmWorkflowOutboxEntityType entityType, Long entityId, Long projectId,
                                     String tenantId, StartProcessDTO startProcess) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.projectId = projectId;
        this.tenantId = tenantId;
        this.startProcess = startProcess;
    }

    public static RpmWorkflowOutboxCommand of(RpmWorkflowOutboxEntityType entityType, Long entityId,
                                              RpmProject project, StartProcessDTO startProcess) {
        Long projectId = project == null ? null : project.getProjectId();
        String tenantId = project == null ? null : project.getTenantId();
        return new RpmWorkflowOutboxCommand(entityType, entityId, projectId, tenantId, startProcess);
    }

    public RpmWorkflowOutboxEntityType entityType() {
        return entityType;
    }

    public Long entityId() {
        return entityId;
    }

    public Long projectId() {
        return projectId;
    }

    public String tenantId() {
        return tenantId;
    }

    public StartProcessDTO startProcess() {
        return startProcess;
    }
}
