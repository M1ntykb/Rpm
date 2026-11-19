package org.dromara.workflow.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.UserService;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.core.constant.ExceptionCons;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.InsService;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.dromara.warm.flow.orm.entity.FlowNode;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowInstanceMapper;
import org.dromara.warm.flow.orm.mapper.FlowNodeMapper;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.dromara.workflow.common.FlowInternalBypassFlags;
import org.dromara.workflow.common.FlowParticipantChecker;
import org.dromara.workflow.common.RpmFlowCatalog;
import org.dromara.workflow.common.enums.TaskStatusEnum;
import org.dromara.workflow.domain.bo.FlowCancelBo;
import org.dromara.workflow.domain.bo.FlowInstanceBo;
import org.dromara.workflow.domain.bo.FlowInvalidBo;
import org.dromara.workflow.domain.bo.FlowVariableBo;
import org.dromara.workflow.domain.FlowInstanceBizExt;
import org.dromara.workflow.domain.vo.FlowHisTaskVo;
import org.dromara.workflow.domain.vo.FlowInstanceRouteVo;
import org.dromara.workflow.domain.vo.FlowInstanceVo;
import org.dromara.workflow.handler.FlowProcessEventHandler;
import org.dromara.workflow.listener.WorkflowGlobalListener;
import org.dromara.workflow.mapper.FlwCategoryMapper;
import org.dromara.workflow.mapper.FlwInstanceBizExtMapper;
import org.dromara.workflow.mapper.FlwInstanceMapper;
import org.dromara.workflow.service.IFlwInstanceService;
import org.dromara.workflow.service.IFlwTaskService;
import org.dromara.workflow.service.support.FlwInstanceRouteAssembler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;

/**
 * 流程实例 服务层实现
 *
 * @author may
 */
@ConditionalOnEnable
@Slf4j
@RequiredArgsConstructor
@Service
public class FlwInstanceServiceImpl implements IFlwInstanceService {

    private final InsService insService;
    private final DefService defService;
    private final TaskService taskService;
    private final FlowHisTaskMapper flowHisTaskMapper;
    private final FlowInstanceMapper flowInstanceMapper;
    private final FlowProcessEventHandler flowProcessEventHandler;
    private final IFlwTaskService flwTaskService;
    private final FlwInstanceMapper flwInstanceMapper;
    private final FlwCategoryMapper flwCategoryMapper;
    private final FlowNodeMapper flowNodeMapper;
    private final FlwInstanceBizExtMapper flwInstanceBizExtMapper;
    private final FlwInstanceRouteAssembler flowInstanceRouteAssembler;
    private final UserService userService;
    private final SecurityEventLogger securityEventLogger;
    private final FlowParticipantChecker flowParticipantChecker;

    /**
     * 分页查询正在运行的流程实例
     *
     * @param flowInstanceBo 流程实例
     * @param pageQuery      分页
     */
    @Override
    public TableDataInfo<FlowInstanceVo> selectRunningInstanceList(FlowInstanceBo flowInstanceBo, PageQuery pageQuery) {
        QueryWrapper<FlowInstanceBo> queryWrapper = buildQueryWrapper(flowInstanceBo);
        restrictInstanceList(queryWrapper);
        queryWrapper.in("fi.flow_status", BusinessStatusEnum.runningStatus());
        Page<FlowInstanceVo> page = flwInstanceMapper.selectInstanceList(pageQuery.build(), queryWrapper);
        return TableDataInfo.build(page);
    }

    /**
     * 分页查询已结束的流程实例
     *
     * @param flowInstanceBo 流程实例
     * @param pageQuery      分页
     */
    @Override
    public TableDataInfo<FlowInstanceVo> selectFinishInstanceList(FlowInstanceBo flowInstanceBo, PageQuery pageQuery) {
        QueryWrapper<FlowInstanceBo> queryWrapper = buildQueryWrapper(flowInstanceBo);
        restrictInstanceList(queryWrapper);
        queryWrapper.in("fi.flow_status", BusinessStatusEnum.finishStatus());
        Page<FlowInstanceVo> page = flwInstanceMapper.selectInstanceList(pageQuery.build(), queryWrapper);
        return TableDataInfo.build(page);
    }

    /**
     * 根据业务id查询流程实例详细信息
     *
     * @param businessId 业务id
     * @return 结果
     */
    @Override
    public FlowInstanceVo queryByBusinessId(Long businessId) {
        FlowInstance instance = this.selectInstByBusinessId(Convert.toStr(businessId));
        assertInstanceReadAccess(instance);
        FlowInstanceVo instanceVo = BeanUtil.toBean(instance, FlowInstanceVo.class);
        Definition definition = defService.getById(instanceVo.getDefinitionId());
        instanceVo.setFlowName(definition.getFlowName());
        instanceVo.setFlowCode(definition.getFlowCode());
        instanceVo.setVersion(definition.getVersion());
        instanceVo.setFormCustom(definition.getFormCustom());
        instanceVo.setFormPath(definition.getFormPath());
        instanceVo.setCategory(definition.getCategory());
        return instanceVo;
    }

    /**
     * 通用查询条件
     *
     * @param flowInstanceBo 查询条件
     * @return 查询条件构造方法
     */
    private QueryWrapper<FlowInstanceBo> buildQueryWrapper(FlowInstanceBo flowInstanceBo) {
        QueryWrapper<FlowInstanceBo> queryWrapper = Wrappers.query();
        queryWrapper.like(StringUtils.isNotBlank(flowInstanceBo.getNodeName()), "fi.node_name", flowInstanceBo.getNodeName());
        queryWrapper.like(StringUtils.isNotBlank(flowInstanceBo.getFlowName()), "fd.flow_name", flowInstanceBo.getFlowName());
        queryWrapper.like(StringUtils.isNotBlank(flowInstanceBo.getFlowCode()), "fd.flow_code", flowInstanceBo.getFlowCode());
        if (StringUtils.isNotBlank(flowInstanceBo.getCategory())) {
            List<Long> categoryIds = flwCategoryMapper.selectCategoryIdsByParentId(Convert.toLong(flowInstanceBo.getCategory()));
            queryWrapper.in("fd.category", StreamUtils.toList(categoryIds, Convert::toStr));
        }
        queryWrapper.eq(StringUtils.isNotBlank(flowInstanceBo.getBusinessId()), "fi.business_id", flowInstanceBo.getBusinessId());
        queryWrapper.in(CollUtil.isNotEmpty(flowInstanceBo.getCreateByIds()), "fi.create_by", flowInstanceBo.getCreateByIds());
        queryWrapper.like(StringUtils.isNotBlank(flowInstanceBo.getBusinessTitle()), "biz.business_title", flowInstanceBo.getBusinessTitle());
        if (StringUtils.isNotBlank(flowInstanceBo.getFlowStatus())) {
            List<String> statuses = StreamUtils.filter(
                Arrays.asList(flowInstanceBo.getFlowStatus().split(",")), StringUtils::isNotBlank);
            queryWrapper.in(CollUtil.isNotEmpty(statuses), "fi.flow_status", statuses);
        }
        if (flowInstanceBo.getBeginTime() != null && flowInstanceBo.getEndTime() != null) {
            queryWrapper.between("fi.create_time", flowInstanceBo.getBeginTime(), flowInstanceBo.getEndTime());
        }
        queryWrapper.eq("fi.del_flag", "0");
        queryWrapper.orderByDesc("fi.create_time");
        return queryWrapper;
    }

    /**
     * 根据业务id查询流程实例
     *
     * @param businessId 业务id
     */
    @Override
    public FlowInstance selectInstByBusinessId(String businessId) {
        return flowInstanceMapper.selectOne(new LambdaQueryWrapper<FlowInstance>().eq(FlowInstance::getBusinessId, businessId));
    }

    /**
     * 按照实例id查询流程实例
     *
     * @param instanceId 实例id
     */
    @Override
    public FlowInstance selectInstById(Long instanceId) {
        return flowInstanceMapper.selectById(instanceId);
    }

    /**
     * 按照实例id查询流程实例
     *
     * @param instanceIds 实例id
     */
    @Override
    public List<FlowInstance> selectInstListByIdList(List<Long> instanceIds) {
        return flowInstanceMapper.selectByIds(instanceIds);
    }

    /**
     * 按照业务id删除流程实例
     *
     * @param businessIds 业务id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByBusinessIds(List<String> businessIds) {
        List<FlowInstance> flowInstances = flowInstanceMapper.selectList(new LambdaQueryWrapper<FlowInstance>().in(FlowInstance::getBusinessId, businessIds));
        if (flowInstances.size() != new HashSet<>(businessIds).size()) {
            throw new ServiceException("流程实例不存在或无权操作");
        }
        flowInstances.forEach(this::assertInstanceAccess);
        return insService.remove(StreamUtils.toList(flowInstances, FlowInstance::getId));
    }

    /**
     * 按照实例id删除流程实例
     *
     * @param instanceIds 实例id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByInstanceIds(List<Long> instanceIds) {
        // 获取实例信息
        assertInstanceIdsAccess(instanceIds);
        List<Instance> instances = insService.getByIds(instanceIds);
        if (CollUtil.isEmpty(instances)) {
            log.warn("未找到对应的流程实例信息，无法执行删除操作。");
            return false;
        }
        // 获取定义信息
        Map<Long, Definition> definitionMap = StreamUtils.toMap(
            defService.getByIds(StreamUtils.toList(instances, Instance::getDefinitionId)),
            Definition::getId,
            Function.identity()
        );

        // 逐一触发删除事件
        instances.forEach(instance -> {
            Definition definition = definitionMap.get(instance.getDefinitionId());
            if (ObjectUtil.isNull(definition)) {
                log.warn("实例 ID: {} 对应的流程定义信息未找到，跳过删除事件触发。", instance.getId());
                return;
            }
            flowProcessEventHandler.processDeleteHandler(definition.getFlowCode(), instance.getBusinessId());
        });
        // 删除实例
        return insService.remove(instanceIds);
    }

    /**
     * 按照实例id删除已完成的流程实例
     *
     * @param instanceIds 实例id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteHisByInstanceIds(List<Long> instanceIds) {
        // 获取实例信息
        assertInstanceIdsAccess(instanceIds);
        List<Instance> instances = insService.getByIds(instanceIds);
        if (CollUtil.isEmpty(instances)) {
            log.warn("未找到对应的流程实例信息，无法执行删除操作。");
            return false;
        }
        // 获取定义信息
        Map<Long, Definition> definitionMap = StreamUtils.toMap(
            defService.getByIds(StreamUtils.toList(instances, Instance::getDefinitionId)),
            Definition::getId,
            Function.identity()
        );
        // 逐一触发删除事件
        instances.forEach(instance -> {
            Definition definition = definitionMap.get(instance.getDefinitionId());
            if (ObjectUtil.isNull(definition)) {
                log.warn("实例 ID: {} 对应的流程定义信息未找到，跳过删除事件触发。", instance.getId());
                return;
            }
            flowProcessEventHandler.processDeleteHandler(definition.getFlowCode(), instance.getBusinessId());
        });
        List<FlowTask> flowTaskList = flwTaskService.selectByInstIds(instanceIds);
        if (CollUtil.isNotEmpty(flowTaskList)) {
            FlowEngine.userService().deleteByTaskIds(StreamUtils.toList(flowTaskList, FlowTask::getId));
        }
        FlowEngine.taskService().deleteByInsIds(instanceIds);
        FlowEngine.hisTaskService().deleteByInsIds(instanceIds);
        FlowEngine.insService().removeByIds(instanceIds);
        return true;
    }

    /**
     * 撤销流程
     *
     * @param bo 参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelProcessApply(FlowCancelBo bo) {
        FlowInstance instance = selectInstByBusinessId(bo.getBusinessId());
        if (instance == null) {
            throw new ServiceException(ExceptionCons.NOT_FOUNT_INSTANCE);
        }
        assertInstanceAccess(instance);
        Definition definition = defService.getById(instance.getDefinitionId());
        if (definition == null) {
            throw new ServiceException(ExceptionCons.NOT_FOUNT_DEF);
        }
        String message = bo.getMessage();
        String userIdStr = LoginHelper.getUserIdStr();
        BusinessStatusEnum.checkCancelStatus(instance.getFlowStatus());
        FlowParams flowParams = FlowParams.build()
            .message(message)
            .flowStatus(BusinessStatusEnum.CANCEL.getStatus())
            .hisStatus(BusinessStatusEnum.CANCEL.getStatus())
            .handler(userIdStr)
            .ignore(true);
        taskService.revoke(instance.getId(), flowParams);
        return true;
    }

    @Override
    public boolean changeActive(Long instanceId, boolean active) {
        assertInstanceIdAccess(instanceId);
        return active ? insService.active(instanceId) : insService.unActive(instanceId);
    }

    private void restrictInstanceList(QueryWrapper<FlowInstanceBo> queryWrapper) {
        if (!canManageAllInstances()) {
            queryWrapper.eq("fi.create_by", LoginHelper.getUserIdStr());
        }
    }

    private void assertInstanceIdsAccess(List<Long> instanceIds) {
        List<FlowInstance> instances = flowInstanceMapper.selectByIds(instanceIds);
        if (instances.size() != new HashSet<>(instanceIds).size()) {
            throw new ServiceException("流程实例不存在或无权操作");
        }
        instances.forEach(this::assertInstanceAccess);
    }

    private void assertInstanceIdAccess(Long instanceId) {
        assertInstanceAccess(flowInstanceMapper.selectById(instanceId));
    }

    /**
     * 写操作与敏感操作的访问断言：仅发起人 / 超管 / 租户管理员 / workflow:instance:manage
     */
    private void assertInstanceAccess(FlowInstance instance) {
        if (instance == null) {
            throw new ServiceException("流程实例不存在或无权访问");
        }
        assertSameTenant(instance);
        if (!canManageAllInstances()
            && !StringUtils.equals(LoginHelper.getUserIdStr(), instance.getCreateBy())) {
            throw new ServiceException("流程实例不存在或无权访问");
        }
    }

    /**
     * 只读访问断言（BE-02 业务确认 2026-08-12）：在写操作断言基础上，
     * 额外放行"任务参与者"（待办办理人/转办/委托/抄送 + 历史办理人/协作人）。
     * 参与者通道不跨越租户边界；删除、撤销、作废、变量修改等写操作不得使用本断言。
     */
    private void assertInstanceReadAccess(FlowInstance instance) {
        if (instance == null) {
            throw new ServiceException("流程实例不存在或无权访问");
        }
        assertSameTenant(instance);
        if (canManageAllInstances()
            || StringUtils.equals(LoginHelper.getUserIdStr(), instance.getCreateBy())) {
            return;
        }
        if (!flowParticipantChecker.isParticipant(instance.getId(), LoginHelper.getUserIdStr())) {
            throw new ServiceException("流程实例不存在或无权访问");
        }
    }

    private void assertSameTenant(FlowInstance instance) {
        String currentTenantId = TenantHelper.getTenantId();
        if (!LoginHelper.isSuperAdmin()
            && StringUtils.isNotBlank(currentTenantId)
            && StringUtils.isNotBlank(instance.getTenantId())
            && !StringUtils.equals(currentTenantId, instance.getTenantId())) {
            throw new ServiceException("流程实例不存在或无权访问");
        }
    }

    private boolean canManageAllInstances() {
        return LoginHelper.isSuperAdmin() || LoginHelper.isTenantAdmin()
            || StpUtil.hasPermission("workflow:instance:manage");
    }

    /**
     * 获取当前登陆人发起的流程实例
     *
     * @param instanceBo 流程实例
     * @param pageQuery  分页
     */
    @Override
    public TableDataInfo<FlowInstanceVo> selectCurrentInstanceList(FlowInstanceBo instanceBo, PageQuery pageQuery) {
        QueryWrapper<FlowInstanceBo> queryWrapper = buildQueryWrapper(instanceBo);
        queryWrapper.eq("fi.create_by", LoginHelper.getUserIdStr());
        if (instanceBo.getRpmOnly() == null || Boolean.TRUE.equals(instanceBo.getRpmOnly())) {
            queryWrapper.likeRight("fd.flow_code", RpmFlowCatalog.CODE_PREFIX);
        }
        Page<FlowInstanceVo> page = flwInstanceMapper.selectInstanceList(pageQuery.build(), queryWrapper);
        applyRpmCategory(page.getRecords());
        return TableDataInfo.build(page);
    }

    /**
     * 获取流程图,流程记录
     *
     * @param businessId 业务id
     */
    @Override
    public Map<String, Object> flowHisTaskList(String businessId) {
        FlowInstance flowInstance = this.selectInstByBusinessId(businessId);
        if (ObjectUtil.isNull(flowInstance)) {
            throw new ServiceException(ExceptionCons.NOT_FOUNT_INSTANCE);
        }
        assertInstanceReadAccess(flowInstance);
        Long instanceId = flowInstance.getId();

        // 先组装待审批任务（运行中的任务）
        List<FlowHisTaskVo> runningTaskVos = new ArrayList<>();
        List<FlowTask> runningTasks = flwTaskService.selectByInstId(instanceId);
        if (CollUtil.isNotEmpty(runningTasks)) {
            runningTaskVos = BeanUtil.copyToList(runningTasks, FlowHisTaskVo.class);

            List<User> associatedUsers = FlowEngine.userService()
                .getByAssociateds(StreamUtils.toList(runningTasks, FlowTask::getId));
            Map<Long, List<User>> taskUserMap = StreamUtils.groupByKey(associatedUsers, User::getAssociated);

            for (FlowHisTaskVo vo : runningTaskVos) {
                vo.setFlowStatus(TaskStatusEnum.WAITING.getStatus());
                vo.setUpdateTime(null);
                vo.setRunDuration(null);

                List<User> users = taskUserMap.get(vo.getId());
                if (CollUtil.isNotEmpty(users)) {
                    vo.setApprover(StreamUtils.join(users, User::getProcessedBy));
                }
            }
        }

        // 再组装历史任务（已处理任务）
        List<FlowHisTaskVo> hisTaskVos = new ArrayList<>();
        List<FlowHisTask> hisTasks = flowHisTaskMapper.selectList(
            new LambdaQueryWrapper<FlowHisTask>()
                .eq(FlowHisTask::getInstanceId, instanceId)
                .eq(FlowHisTask::getNodeType, NodeType.BETWEEN.getKey())
                .orderByDesc(FlowHisTask::getUpdateTime)
        );
        if (CollUtil.isNotEmpty(hisTasks)) {
            hisTaskVos = BeanUtil.copyToList(hisTasks, FlowHisTaskVo.class);
        }

        // 结果列表，待审批任务在前，历史任务在后
        List<FlowHisTaskVo> combinedList = new ArrayList<>();
        combinedList.addAll(runningTaskVos);
        combinedList.addAll(hisTaskVos);

        return Map.of("list", combinedList, "instanceId", instanceId);
    }

    /**
     * 按照实例id更新状态
     *
     * @param instanceId 实例id
     * @param status     状态
     */
    @Override
    public void updateStatus(Long instanceId, String status) {
        LambdaUpdateWrapper<FlowInstance> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(FlowInstance::getFlowStatus, status);
        wrapper.eq(FlowInstance::getId, instanceId);
        flowInstanceMapper.update(wrapper);
    }

    /**
     * 获取流程变量
     *
     * @param instanceId 实例id
     */
    @Override
    public Map<String, Object> instanceVariable(Long instanceId) {
        FlowInstance flowInstance = flowInstanceMapper.selectById(instanceId);
        assertInstanceReadAccess(flowInstance);
        Map<String, Object> variableMap = Optional.ofNullable(flowInstance.getVariableMap()).orElse(Collections.emptyMap());
        List<Map<String, Object>> variableList = variableMap.entrySet().stream()
            .map(entry -> Map.of("key", entry.getKey(), "value", entry.getValue()))
            .toList();
        return Map.of("variableList", variableList, "variable", flowInstance.getVariable());
    }

    /**
     * 设置流程变量
     *
     * @param bo 参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateVariable(FlowVariableBo bo) {
        FlowInstance flowInstance = flowInstanceMapper.selectById(bo.getInstanceId());
        if (flowInstance == null) {
            throw new ServiceException(ExceptionCons.NOT_FOUNT_INSTANCE);
        }
        assertInstanceAccess(flowInstance);
        if (FlowInternalBypassFlags.isProtectedKey(bo.getKey())) {
            throw new ServiceException("不允许通过 HTTP 修改流程内部绕过标志");
        }
        Map<String, Object> variableMap = new HashMap<>(Optional.ofNullable(flowInstance.getVariableMap()).orElse(Collections.emptyMap()));
        if (!variableMap.containsKey(bo.getKey())) {
            log.error("变量不存在: {}", bo.getKey());
            return false;
        }
        // 变量修改属高风险操作：记录前后值审计（控制器操作日志不保存请求数据，此处补齐）
        Object oldValue = variableMap.get(bo.getKey());
        variableMap.put(bo.getKey(), bo.getValue());
        flowInstance.setVariable(FlowEngine.jsonConvert.objToStr(variableMap));
        boolean updated = flowInstanceMapper.updateById(flowInstance) > 0;
        if (updated) {
            securityEventLogger.event("workflow_variable_updated", Map.of(
                "instanceId", bo.getInstanceId(),
                "key", bo.getKey(),
                "operator", StringUtils.blankToDefault(LoginHelper.getUserIdStr(), "-"),
                "oldValue", abbreviate(oldValue),
                "newValue", abbreviate(bo.getValue())));
        }
        return updated;
    }

    /**
     * 设置流程变量
     *
     * @param instanceId 实例id
     * @param variable   流程变量
     */
    @Override
    public void setVariable(Long instanceId, Map<String, Object> variable) {
        assertInstanceIdAccess(instanceId);
        Instance instance = insService.getById(instanceId);
        if (instance != null) {
            taskService.mergeVariable(instance, variable);
            insService.updateById(instance);
        }
    }

    /**
     * 按任务id查询实例
     *
     * @param taskId 任务id
     */
    @Override
    public FlowInstance selectByTaskId(Long taskId) {
        Task task = taskService.getById(taskId);
        if (task == null) {
            FlowHisTask flowHisTask = flwTaskService.selectHisTaskById(taskId);
            if (flowHisTask != null) {
                return this.selectInstById(flowHisTask.getInstanceId());
            }
        } else {
            return this.selectInstById(task.getInstanceId());
        }
        return null;
    }

    /**
     * 作废流程
     *
     * @param bo 参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean processInvalid(FlowInvalidBo bo) {
        assertInstanceIdAccess(bo.getId());
        Instance instance = insService.getById(bo.getId());
        if (instance != null) {
            BusinessStatusEnum.checkInvalidStatus(instance.getFlowStatus());
        }
        FlowParams flowParams = FlowParams.build()
            .message(bo.getComment())
            .flowStatus(BusinessStatusEnum.INVALID.getStatus())
            .hisStatus(TaskStatusEnum.INVALID.getStatus())
            .ignore(true);
        taskService.terminationByInsId(bo.getId(), flowParams);
        return true;
    }

    /**
     * 按实例终止：与 {@link org.dromara.workflow.service.impl.FlwTaskServiceImpl#terminationTask} 终结语义一致，入口为实例维度。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean terminateByInstanceId(Long instanceId, String comment) {
        assertInstanceIdAccess(instanceId);
        return doTerminate(instanceId, comment);
    }

    /**
     * 内部终止通道：调用方（如审批管理驳回）已自行完成业务授权校验，此处不再重复归属断言。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean terminateInstanceInternal(Long instanceId, String comment) {
        return doTerminate(instanceId, comment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeRemovedProjectInstances(Long projectId, Set<Long> instanceIds, Set<String> businessIds,
                                             Long operatorId) {
        String legacyId = projectId.toString();
        String tenantId = TenantHelper.getTenantId();
        String preApplyKey = legacyId + ":rpm_project_pre_apply";
        String approvalKey = legacyId + ":rpm_project_approval";
        List<FlowInstance> instances = flowInstanceMapper.selectList(Wrappers.<FlowInstance>lambdaQuery()
            .eq(FlowInstance::getDelFlag, "0")
            .eq(StringUtils.isNotBlank(tenantId), FlowInstance::getTenantId, tenantId)
            .in(FlowInstance::getFlowStatus, BusinessStatusEnum.runningStatus())
            .and(q -> q.eq(FlowInstance::getBusinessId, legacyId)
                .or().eq(FlowInstance::getBusinessId, preApplyKey)
                .or().eq(FlowInstance::getBusinessId, approvalKey)
                .or().likeRight(FlowInstance::getBusinessId, preApplyKey + ":")
                .or().likeRight(FlowInstance::getBusinessId, approvalKey + ":")
                .or(!businessIds.isEmpty(), w -> w.in(FlowInstance::getBusinessId, businessIds))
                .or(!instanceIds.isEmpty(), w -> w.in(FlowInstance::getId, instanceIds)))
            .orderByAsc(FlowInstance::getId)
            .last(" FOR UPDATE"));
        for (FlowInstance instance : instances) {
            Definition definition = defService.getById(instance.getDefinitionId());
            boolean linked = instanceIds.contains(instance.getId()) || businessIds.contains(instance.getBusinessId());
            if (definition == null && linked) {
                throw new ServiceException("关联科研流程定义不存在，无法关闭该流程");
            }
            if (definition == null || !RpmFlowCatalog.isRpm(definition.getFlowCode())) {
                continue;
            }
            if (!linked && !"rpm_project_pre_apply".equals(definition.getFlowCode())
                && !"rpm_project_approval".equals(definition.getFlowCode())) {
                continue;
            }
            if (CollUtil.isEmpty(taskService.getByInsId(instance.getId()))) {
                // 历史数据中若实例已失去活动任务，直接收口实例状态。
                flowInstanceMapper.update(null, Wrappers.<FlowInstance>lambdaUpdate()
                    .eq(FlowInstance::getId, instance.getId())
                    .set(FlowInstance::getFlowStatus, BusinessStatusEnum.TERMINATION.getStatus())
                    .set(FlowInstance::getUpdateTime, new Date()));
                continue;
            }
            FlowParams params = FlowParams.build()
                .handler(Objects.toString(operatorId, null))
                .message("科研项目已删除，关闭关联待办")
                .flowStatus(BusinessStatusEnum.TERMINATION.getStatus())
                .hisStatus(TaskStatusEnum.TERMINATION.getStatus())
                .ignore(true);
            WorkflowGlobalListener.runAfterBusinessRemoval(() -> {
                Instance terminated = taskService.terminationByInsId(instance.getId(), params);
                if (terminated == null || !BusinessStatusEnum.TERMINATION.getStatus().equals(terminated.getFlowStatus())) {
                    throw new ServiceException("关联科研流程尚未终止");
                }
            });
        }
    }

    private boolean doTerminate(Long instanceId, String comment) {
        Instance instance = insService.getById(instanceId);
        if (instance != null) {
            BusinessStatusEnum.checkInvalidStatus(instance.getFlowStatus());
        }
        FlowParams flowParams = FlowParams.build()
            .message(StringUtils.blankToDefault(comment, "流程终止"))
            .flowStatus(BusinessStatusEnum.TERMINATION.getStatus())
            .hisStatus(TaskStatusEnum.TERMINATION.getStatus());
        taskService.terminationByInsId(instanceId, flowParams);
        return true;
    }

    /**
     * 审计值截断，避免超长变量撑爆日志行
     */
    private static String abbreviate(Object value) {
        return StringUtils.abbreviate(String.valueOf(value), 200);
    }

    @Override
    public FlowInstanceRouteVo queryRoute(Long instanceId) {
        FlowInstance instance = this.selectInstById(instanceId);
        if (ObjectUtil.isNull(instance)) {
            throw new ServiceException(ExceptionCons.NOT_FOUNT_INSTANCE);
        }
        assertInstanceReadAccess(instance);
        Definition definition = defService.getById(instance.getDefinitionId());
        List<FlowNode> nodes = flowNodeMapper.selectList(new LambdaQueryWrapper<FlowNode>()
            .eq(FlowNode::getDefinitionId, instance.getDefinitionId())
            .eq(FlowNode::getDelFlag, "0")
            .orderByAsc(FlowNode::getCreateTime));
        List<FlowHisTask> hisTasks = flowHisTaskMapper.selectList(new LambdaQueryWrapper<FlowHisTask>()
            .eq(FlowHisTask::getInstanceId, instanceId)
            .eq(FlowHisTask::getNodeType, NodeType.BETWEEN.getKey())
            .orderByDesc(FlowHisTask::getUpdateTime));
        List<FlowTask> runningTasks = flwTaskService.selectByInstId(instanceId);
        Map<Long, List<String>> runningNames = resolveRunningAssigneeNames(runningTasks);
        FlowInstanceBizExt biz = flwInstanceBizExtMapper.selectOne(new LambdaQueryWrapper<FlowInstanceBizExt>()
            .eq(FlowInstanceBizExt::getInstanceId, instanceId)
            .last("limit 1"));
        Map<String, Object> variables = Optional.ofNullable(instance.getVariableMap()).orElse(Collections.emptyMap());
        return flowInstanceRouteAssembler.assemble(
            instance.getId(),
            instance.getBusinessId(),
            definition == null ? null : definition.getFlowCode(),
            definition == null ? null : definition.getFlowName(),
            biz == null ? null : biz.getBusinessTitle(),
            biz == null ? null : biz.getBusinessCode(),
            instance.getFlowStatus(),
            variables,
            nodes,
            hisTasks,
            runningTasks,
            runningNames
        );
    }

    @Override
    public void removeVariables(Long instanceId, String... keys) {
        if (instanceId == null || keys == null || keys.length == 0) {
            return;
        }
        FlowEngine.insService().removeVariables(instanceId, keys);
    }

    private Map<Long, List<String>> resolveRunningAssigneeNames(List<FlowTask> runningTasks) {
        Map<Long, List<String>> map = new HashMap<>();
        if (CollUtil.isEmpty(runningTasks)) {
            return map;
        }
        List<User> users = FlowEngine.userService().getByAssociateds(StreamUtils.toList(runningTasks, FlowTask::getId));
        if (CollUtil.isEmpty(users)) {
            return map;
        }
        Map<Long, List<User>> byTask = StreamUtils.groupByKey(users, User::getAssociated);
        for (FlowTask task : runningTasks) {
            List<User> taskUsers = byTask.get(task.getId());
            if (CollUtil.isEmpty(taskUsers)) {
                continue;
            }
            String ids = StreamUtils.join(taskUsers, User::getProcessedBy);
            String names = userService.selectNicknameByIds(ids);
            if (StringUtils.isBlank(names)) {
                continue;
            }
            List<String> nameList = new ArrayList<>();
            for (String part : names.split("[,，]")) {
                if (StringUtils.isNotBlank(part)) {
                    nameList.add(part.trim());
                }
            }
            map.put(task.getId(), nameList);
        }
        return map;
    }

    private static void applyRpmCategory(List<FlowInstanceVo> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        for (FlowInstanceVo row : rows) {
            if (RpmFlowCatalog.isRpm(row.getFlowCode())) {
                String label = RpmFlowCatalog.label(row.getFlowCode());
                row.setCategoryName(label);
                row.setCategoryLabel(label);
            }
        }
    }
}
