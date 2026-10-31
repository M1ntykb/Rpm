package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectCorrection;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import org.dromara.rpm.domain.vo.RpmProjectCorrectionVo;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectCorrectionMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 补正仅由真实审批路径写入；查询继续遵守项目数据范围。 */
@Service
@DS("slave")
@RequiredArgsConstructor
public class RpmProjectCorrectionServiceImpl implements IRpmProjectCorrectionService {
    private static final Set<String> TARGET_TYPES = Set.of("FIELD", "MATERIAL", "MEMBERS", "BUDGET");
    private final RpmProjectCorrectionMapper correctionMapper;
    private final RpmProjectApplyMapper applyMapper;
    private final RpmProjectMemberMapper memberMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final RpmProjectFileMapper fileMapper;
    private final ObjectProvider<IRpmProjectService> projectServiceProvider;
    private final ObjectMapper objectMapper;

    @Override
    public List<RpmProjectCorrectionVo> listByProject(Long projectId) {
        projectServiceProvider.getObject().ensureProjectAccessible(projectId);
        return correctionMapper.selectList(Wrappers.<RpmProjectCorrection>lambdaQuery()
            .eq(RpmProjectCorrection::getProjectId, projectId)
            .orderByDesc(RpmProjectCorrection::getSubmitRound)
            .orderByDesc(RpmProjectCorrection::getCreateTime)
            .orderByDesc(RpmProjectCorrection::getCorrectionId)).stream().map(this::toVo).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordReject(RpmProject project, String stage, String source, String eventKey,
                             Long instanceId, String nodeCode, String opinion, List<RpmProjectCorrectionItemBo> items) {
        List<RpmProjectCorrectionItemBo> normalized = validateItems(items);
        if (correctionMapper.selectCount(Wrappers.<RpmProjectCorrection>lambdaQuery()
            .eq(RpmProjectCorrection::getEventKey, eventKey)) > 0) {
            return;
        }
        RpmProjectApply apply = applyMapper.selectOne(Wrappers.<RpmProjectApply>lambdaQuery()
            .eq(RpmProjectApply::getProjectId, project.getProjectId()));
        RpmProjectCorrection row = new RpmProjectCorrection();
        row.setTenantId(project.getTenantId());
        row.setProjectId(project.getProjectId());
        row.setSubmitRound(apply == null || apply.getSubmitCount() == null ? 0 : apply.getSubmitCount());
        row.setApplyStage(stage);
        row.setSource(source);
        row.setEventKey(eventKey);
        row.setFlowInstanceId(instanceId);
        row.setNodeCode(nodeCode);
        row.setCorrectionStatus("OPEN");
        row.setOpinion(opinion);
        row.setItemsJson(writeJson(normalized));
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("project", project);
        // 直接保留当时填报的成员姓名、职称和部门，不从当前用户档案反向覆盖。
        snapshot.put("members", memberMapper.selectList(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, project.getProjectId()).orderByAsc(RpmProjectMember::getSortOrder)));
        // 补正预算引用申报预算，避免把立项后执行版本混入申报历史。
        RpmProjectBudget budget = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, project.getProjectId())
            .eq(RpmProjectBudget::getBudgetName, RpmProjectApplyBudgetServiceImpl.APPLY_BUDGET_NAME)
            .orderByDesc(RpmProjectBudget::getVersionNo).orderByDesc(RpmProjectBudget::getBudgetId).last("limit 1"));
        snapshot.put("applyBudget", budget);
        snapshot.put("applyBudgetItems", budget == null ? List.of() : budgetItemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, budget.getBudgetId())
                .orderByAsc(RpmProjectBudgetItem::getSortOrder).orderByAsc(RpmProjectBudgetItem::getItemId)));
        snapshot.put("materials", fileMapper.selectList(Wrappers.<RpmProjectFile>lambdaQuery()
            .eq(RpmProjectFile::getProjectId, project.getProjectId()).orderByAsc(RpmProjectFile::getFileId)));
        row.setProjectSnapshotJson(writeJson(snapshot));
        correctionMapper.insert(row);
    }

    public static List<RpmProjectCorrectionItemBo> validateItems(List<RpmProjectCorrectionItemBo> items) {
        if (items == null || items.isEmpty()) {
            return List.of(); // 兼容已有客户端的文字退回，仍保留该轮意见。
        }
        if (items.size() > 30) {
            throw new ServiceException("一次补正最多列出30项");
        }
        List<RpmProjectCorrectionItemBo> result = new ArrayList<>(items.size());
        for (RpmProjectCorrectionItemBo item : items) {
            if (item == null || !TARGET_TYPES.contains(item.getTargetType())
                || StringUtils.isBlank(item.getTargetCode()) || item.getTargetCode().length() > 100
                || StringUtils.isBlank(item.getInstruction()) || item.getInstruction().length() > 500) {
                throw new ServiceException("每项补正必须指定有效的字段或材料范围，并填写500字以内的修改要求");
            }
            RpmProjectCorrectionItemBo copy = new RpmProjectCorrectionItemBo();
            copy.setTargetType(item.getTargetType());
            copy.setTargetCode(item.getTargetCode().trim());
            copy.setInstruction(item.getInstruction().trim());
            result.add(copy);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markResubmitted(Long projectId) {
        updateStatus(projectId, List.of("OPEN"), "RESUBMITTED");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeOutstanding(Long projectId) {
        updateStatus(projectId, List.of("OPEN", "RESUBMITTED"), "CLOSED");
    }

    private void updateStatus(Long projectId, List<String> previous, String status) {
        correctionMapper.update(null, Wrappers.<RpmProjectCorrection>lambdaUpdate()
            .eq(RpmProjectCorrection::getProjectId, projectId)
            .in(RpmProjectCorrection::getCorrectionStatus, previous)
            .set(RpmProjectCorrection::getCorrectionStatus, status));
    }

    private RpmProjectCorrectionVo toVo(RpmProjectCorrection row) {
        RpmProjectCorrectionVo vo = new RpmProjectCorrectionVo();
        vo.setCorrectionId(row.getCorrectionId());
        vo.setProjectId(row.getProjectId());
        vo.setSubmitRound(row.getSubmitRound());
        vo.setApplyStage(row.getApplyStage());
        vo.setSource(row.getSource());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setNodeCode(row.getNodeCode());
        vo.setStatus(row.getCorrectionStatus());
        vo.setOpinion(row.getOpinion());
        vo.setCreateTime(row.getCreateTime());
        vo.setProjectSnapshotJson(row.getProjectSnapshotJson());
        try {
            vo.setItems(objectMapper.readValue(row.getItemsJson(), new TypeReference<List<RpmProjectCorrectionItemBo>>() { }));
        } catch (JsonProcessingException e) {
            throw new ServiceException("补正记录格式错误，请联系科研管理员");
        }
        return vo;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new ServiceException("无法保存完整补正记录，请重试");
        }
    }
}
