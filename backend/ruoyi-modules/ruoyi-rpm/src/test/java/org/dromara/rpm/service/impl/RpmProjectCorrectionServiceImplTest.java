package org.dromara.rpm.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectCorrection;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectCorrectionMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Tag("dev")
class RpmProjectCorrectionServiceImplTest {
    @BeforeAll
    static void initLambdaMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), RpmProjectCorrection.class);
    }
    private final RpmProjectCorrectionMapper correctionMapper = mock(RpmProjectCorrectionMapper.class);
    private final RpmProjectApplyMapper applyMapper = mock(RpmProjectApplyMapper.class);
    private final RpmProjectMemberMapper memberMapper = mock(RpmProjectMemberMapper.class);
    private final RpmProjectBudgetMapper budgetMapper = mock(RpmProjectBudgetMapper.class);
    private final RpmProjectBudgetItemMapper budgetItemMapper = mock(RpmProjectBudgetItemMapper.class);
    private final RpmProjectFileMapper fileMapper = mock(RpmProjectFileMapper.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<IRpmProjectService> projectProvider = mock(ObjectProvider.class);
    private final IRpmProjectService projectService = mock(IRpmProjectService.class);
    private RpmProjectCorrectionServiceImpl service;

    @BeforeEach
    void setup() {
        service = new RpmProjectCorrectionServiceImpl(correctionMapper, applyMapper, memberMapper,
            budgetMapper, budgetItemMapper, fileMapper, projectProvider, new ObjectMapper());
    }

    @Test
    void rejectPreservesAllItemsRoundAndHistoricalMemberValues() throws Exception {
        RpmProject project = new RpmProject();
        project.setProjectId(12L);
        project.setTenantId("000001");
        project.setProjectName("原申报项目");
        RpmProjectApply apply = new RpmProjectApply();
        apply.setSubmitCount(3);
        when(applyMapper.selectOne(any())).thenReturn(apply);
        RpmProjectMember member = new RpmProjectMember();
        member.setMemberName("申报时姓名");
        member.setMemberTitle("申报时职称");
        when(memberMapper.selectList(any())).thenReturn(List.of(member));
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetId(22L);
        budget.setBudgetName("申报阶段经费预算");
        when(budgetMapper.selectOne(any())).thenReturn(budget);
        RpmProjectBudgetItem budgetItem = new RpmProjectBudgetItem();
        budgetItem.setSubjectName("申报时设备费");
        when(budgetItemMapper.selectList(any())).thenReturn(List.of(budgetItem));
        RpmProjectFile file = new RpmProjectFile();
        file.setOssId(99L);
        file.setFileName("本轮任务书.pdf");
        when(fileMapper.selectList(any())).thenReturn(List.of(file));
        List<RpmProjectCorrectionItemBo> items = List.of(item("FIELD", "expectedTarget", "补充可核验指标"),
            item("MATERIAL", "TASK_BOOK", "补齐编号和签章"));

        service.recordReject(project, "FORMAL_APPLY", "APPROVAL_PAGE", "approval:7", null, null, "一次列明全部问题", items);

        ArgumentCaptor<RpmProjectCorrection> capture = ArgumentCaptor.forClass(RpmProjectCorrection.class);
        verify(correctionMapper).insert(capture.capture());
        RpmProjectCorrection saved = capture.getValue();
        assertEquals(3, saved.getSubmitRound());
        assertEquals("OPEN", saved.getCorrectionStatus());
        assertEquals(2, new ObjectMapper().readTree(saved.getItemsJson()).size());
        assertTrue(saved.getProjectSnapshotJson().contains("申报时职称"));
        assertTrue(saved.getProjectSnapshotJson().contains("申报时设备费"));
        assertTrue(saved.getProjectSnapshotJson().contains("本轮任务书.pdf"));
        assertEquals("000001", saved.getTenantId());
    }

    @Test
    void inaccessibleProjectCannotReadAnyCorrectionOrSnapshot() {
        when(projectProvider.getObject()).thenReturn(projectService);
        doThrow(new ServiceException("不可见")).when(projectService).ensureProjectAccessible(12L);
        assertThrows(ServiceException.class, () -> service.listByProject(12L));
        verifyNoInteractions(correctionMapper);
    }

    @Test
    void repeatedWorkflowEventDoesNotCreateAnotherRound() {
        when(correctionMapper.selectCount(any())).thenReturn(1L);
        service.recordReject(new RpmProject(), "FORMAL_APPLY", "WORKFLOW", "workflow:9:8", 9L, "review", "退回", List.of());
        verify(correctionMapper, never()).insert(any(RpmProjectCorrection.class));
        verifyNoInteractions(applyMapper, memberMapper);
    }

    @Test
    void invalidScopeOrOversizedInstructionFailsInsteadOfSilentlyTruncating() {
        assertThrows(ServiceException.class, () -> RpmProjectCorrectionServiceImpl.validateItems(List.of(item("ROUTE", "evil", "改"))));
        assertThrows(ServiceException.class, () -> RpmProjectCorrectionServiceImpl.validateItems(List.of(item("FIELD", "expectedTarget", "字".repeat(501)))));
        assertThrows(ServiceException.class, () -> RpmProjectCorrectionServiceImpl.validateItems(List.of(item("FIELD", "expectedTarget", "  "))));
    }

    @Test
    void resubmissionAndPassUpdateStatusWithoutDeletingHistoricalEvidence() {
        service.markResubmitted(12L);
        service.closeOutstanding(12L);
        verify(correctionMapper, times(2)).update(isNull(), any());
        verify(correctionMapper, never()).delete(any());
    }

    private static RpmProjectCorrectionItemBo item(String type, String code, String instruction) {
        RpmProjectCorrectionItemBo item = new RpmProjectCorrectionItemBo();
        item.setTargetType(type);
        item.setTargetCode(code);
        item.setInstruction(instruction);
        return item;
    }
}
