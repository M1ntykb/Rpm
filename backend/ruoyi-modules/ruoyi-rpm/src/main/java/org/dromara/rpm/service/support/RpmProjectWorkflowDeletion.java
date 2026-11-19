package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 在项目删除事务内登记工作流清理，避免在科研库持有项目行锁时操作主库。
 */
@Component
@RequiredArgsConstructor
public class RpmProjectWorkflowDeletion {

    static final String INSTANCE_IDS = "linkedInstanceIds";
    static final String COMMAND_CODE = "rpm_project_deleted";

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmWorkflowOutboxPublisher publisher;

    public void enqueue(RpmProject project) {
        Set<Long> linkedIds = new LinkedHashSet<>(outboxMapper.selectLinkedInstanceIds(project.getProjectId()));
        if (project.getFlowInstanceId() != null) {
            linkedIds.add(project.getFlowInstanceId());
        }
        StartProcessDTO payload = new StartProcessDTO();
        payload.setFlowCode(COMMAND_CODE);
        payload.setBusinessId(RpmWorkflowBusinessKeys.compose(project.getProjectId(), COMMAND_CODE));
        payload.setVariables(new HashMap<>(Map.of(INSTANCE_IDS, linkedIds.stream().map(String::valueOf).toList())));
        publisher.enqueue(RpmWorkflowOutboxCommand.of(
            RpmWorkflowOutboxEntityType.PROJECT_DELETE, project.getProjectId(), project, payload));
    }
}
