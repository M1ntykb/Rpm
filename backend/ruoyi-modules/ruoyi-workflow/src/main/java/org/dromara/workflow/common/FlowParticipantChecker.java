package org.dromara.workflow.common;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.core.service.UserService;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 流程参与者判定（BE-02 参与者只读通道的共享判定逻辑）。
 *
 * <p>参与者 = 待办办理人（flow_user：审批1/转办2/委托3/抄送4）
 * + 历史办理人与协作人（flow_his_task.approver / collaborator）。
 * 引擎在任务完成后会删除 flow_user 行，因此历史参与者必须从 flow_his_task 识别，两段缺一不可。</p>
 */
@ConditionalOnEnable
@Component
@RequiredArgsConstructor
public class FlowParticipantChecker {

    private final FlowTaskMapper flowTaskMapper;
    private final FlowHisTaskMapper flowHisTaskMapper;
    private final UserService flowUserService;

    /**
     * 判断用户是否为指定流程实例的参与者
     *
     * @param instanceId 流程实例id
     * @param userId     用户id
     */
    public boolean isParticipant(Long instanceId, String userId) {
        if (instanceId == null || StringUtils.isBlank(userId)) {
            return false;
        }
        // 运行中任务：flow_user 行（办理人与抄送人，associated 为 taskId）
        List<FlowTask> runningTasks = flowTaskMapper.selectList(
            new LambdaQueryWrapper<FlowTask>().eq(FlowTask::getInstanceId, instanceId));
        if (CollUtil.isNotEmpty(runningTasks)) {
            List<User> users = flowUserService.getByAssociateds(StreamUtils.toList(runningTasks, FlowTask::getId));
            if (users.stream().anyMatch(u -> StringUtils.equals(userId, u.getProcessedBy()))) {
                return true;
            }
        }
        // 历史任务：approver / collaborator（逗号分隔，Java 侧匹配避免数据库方言）
        List<FlowHisTask> hisTasks = flowHisTaskMapper.selectList(new LambdaQueryWrapper<FlowHisTask>()
            .eq(FlowHisTask::getInstanceId, instanceId)
            .eq(FlowHisTask::getNodeType, NodeType.BETWEEN.getKey()));
        for (FlowHisTask hisTask : hisTasks) {
            if (containsUser(hisTask.getApprover(), userId) || containsUser(hisTask.getCollaborator(), userId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsUser(String csv, String userId) {
        if (StringUtils.isBlank(csv)) {
            return false;
        }
        for (String part : csv.split(",")) {
            if (StringUtils.equals(part.trim(), userId)) {
                return true;
            }
        }
        return false;
    }
}
