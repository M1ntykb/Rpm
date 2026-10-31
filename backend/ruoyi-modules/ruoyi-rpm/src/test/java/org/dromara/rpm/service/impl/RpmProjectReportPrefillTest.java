package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.domain.bo.RpmProjectReportPreviewBo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodEquipmentMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodPersonnelMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectReportPrefillTest {
    @Mock private RpmProjectPeriodRecordMapper recordMapper;
    @Mock private RpmProjectPeriodPersonnelMapper personnelMapper;
    @Mock private RpmProjectPeriodEquipmentMapper equipmentMapper;
    @Mock private RpmBudgetExecutionMapper budgetExecutionMapper;
    @Mock private RpmProjectMapper projectMapper;
    @Mock private IRpmProjectService projectService;
    @Mock private RpmAchievementMapper achievementMapper;
    @Mock private RpmProjectMilestoneMapper milestoneMapper;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();
    @InjectMocks private RpmProjectPeriodRecordServiceImpl service;

    @BeforeAll
    static void initLambdaMetadata() {
        for (Class<?> type : List.of(RpmProjectPeriodRecord.class, RpmBudgetExecution.class,
            RpmProjectMilestone.class, RpmAchievement.class)) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), type);
        }
    }

    @Test
    void previewUsesInclusiveMonthRangeAndNextMonthExclusiveBoundary() throws Exception {
        RpmProjectPeriodRecord monthly = new RpmProjectPeriodRecord();
        monthly.setRecordId(11L);
        monthly.setProjectId(42L);
        monthly.setBizYearMonth("2026-12");
        monthly.setProgressSummary("完成第一阶段试验");
        RpmBudgetExecution expense = new RpmBudgetExecution();
        expense.setExecutionId(12L);
        expense.setProjectId(42L);
        expense.setAmount(new BigDecimal("125.50"));
        RpmProjectMilestone milestone = new RpmProjectMilestone();
        milestone.setMilestoneId(13L);
        milestone.setMilestoneName("试验节点");
        RpmAchievement output = new RpmAchievement();
        output.setAchievementId(14L);
        output.setAchvTitle("阶段报告");
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(monthly));
        when(budgetExecutionMapper.selectList(any(Wrapper.class))).thenReturn(List.of(expense));
        when(milestoneMapper.selectList(any(Wrapper.class))).thenReturn(List.of(milestone));
        when(achievementMapper.selectList(any(Wrapper.class))).thenReturn(List.of(output));

        RpmProjectPeriodRecordVo preview = service.previewReport(request("2026-12", "2027-02"));

        assertNull(preview.getRecordId());
        assertTrue(preview.getProgressSummary().contains("125.50"));
        assertTrue(preview.getProgressSummary().contains("成果#14"));
        assertTrue(preview.getProgressSummary().contains("里程碑#13"));
        ArgumentCaptor<Wrapper<RpmProjectPeriodRecord>> monthlyQuery = ArgumentCaptor.forClass(Wrapper.class);
        verify(recordMapper).selectList(monthlyQuery.capture());
        assertQueryContains(monthlyQuery.getValue(), 42L, "2026-12", "2027-02", "MONTHLY");
        ArgumentCaptor<Wrapper<RpmBudgetExecution>> expenseQuery = ArgumentCaptor.forClass(Wrapper.class);
        verify(budgetExecutionMapper).selectList(expenseQuery.capture());
        assertQueryContains(expenseQuery.getValue(), 42L, day("2026-12-01"), day("2027-03-01"));
        assertTrue(expenseQuery.getValue().getSqlSegment().contains("occur_date <"));
        assertEquals("42", objectMapper.readTree(preview.getSourceSnapshot()).path("projectId").asText());
        monthly.setProgressSummary("后续修改的台账");
        assertTrue(preview.getSourceSnapshot().contains("完成第一阶段试验"));
        assertFalse(preview.getSourceSnapshot().contains("后续修改的台账"));
        verify(recordMapper, never()).insert(any(RpmProjectPeriodRecord.class));
    }

    @Test
    void emptyPeriodStillProducesEditablePreviewWithoutInventingProgress() {
        emptySources();
        RpmProjectPeriodRecordVo result = service.previewReport(request("2026-01", "2026-01"));
        assertTrue(result.getProgressSummary().contains("暂无月报"));
        assertTrue(result.getProgressSummary().contains("0 笔，共 0 元"));
        assertEquals("PHASE", result.getRecordMode());
        verify(recordMapper, never()).insert(any(RpmProjectPeriodRecord.class));
    }

    @Test
    void unauthorizedProjectStopsBeforeAnySourcesAreRead() {
        doThrow(new ServiceException("无项目权限")).when(projectService).ensureProjectAffiliated(42L);
        assertThrows(ServiceException.class, () -> service.previewReport(request("2026-01", "2026-06")));
        verifyNoInteractions(recordMapper, budgetExecutionMapper, milestoneMapper, achievementMapper);
    }

    @Test
    void invalidRangeStopsBeforeQuery() {
        assertThrows(ServiceException.class, () -> service.previewReport(request("2026-06", "2026-01")));
        assertThrows(ServiceException.class, () -> service.previewReport(request("2026-13", "2027-01")));
        verifyNoInteractions(recordMapper);
    }

    @Test
    void reusePreservesHistoricalNamesButClearsIdsAndActualEffort() {
        RpmProjectPeriodRecord previous = new RpmProjectPeriodRecord();
        previous.setProjectId(42L);
        previous.setRecordId(77L);
        previous.setBizYearMonth("2026-04");
        previous.setProgressSummary("待完成问题供人工核对");
        when(recordMapper.selectOne(any(Wrapper.class))).thenReturn(previous);
        when(recordMapper.selectById(77L)).thenReturn(previous);
        RpmProjectPeriodPersonnelVo person = new RpmProjectPeriodPersonnelVo();
        person.setPersonName("当时填写姓名");
        person.setRoleTitle("当时职称");
        person.setWorkHours(new BigDecimal("40"));
        person.setLineId(4L);
        person.setRecordId(77L);
        person.setWorkContent("上月工作");
        RpmProjectPeriodEquipmentVo equipment = new RpmProjectPeriodEquipmentVo();
        equipment.setEquipmentName("历史设备名");
        equipment.setUsageHours(new BigDecimal("6"));
        equipment.setUsageDesc("上月使用");
        when(personnelMapper.selectVoList(any(Wrapper.class))).thenReturn(new ArrayList<>(List.of(person)));
        when(equipmentMapper.selectVoList(any(Wrapper.class))).thenReturn(new ArrayList<>(List.of(equipment)));

        RpmProjectPeriodRecordVo result = service.reusePrevious(42L, "2026-06");

        assertEquals("当时填写姓名", result.getPersonnelLines().getFirst().getPersonName());
        assertEquals("当时职称", result.getPersonnelLines().getFirst().getRoleTitle());
        assertNull(result.getPersonnelLines().getFirst().getLineId());
        assertNull(result.getPersonnelLines().getFirst().getWorkHours());
        assertNull(result.getPersonnelLines().getFirst().getWorkContent());
        assertNull(result.getEquipmentLines().getFirst().getUsageHours());
        assertNull(result.getEquipmentLines().getFirst().getUsageDesc());
        assertNull(result.getRecordId());
        verifyNoInteractions(projectMapper);
    }

    @Test
    void saveRejectsRecordFromDifferentProjectBeforeUpdating() {
        RpmProject project = new RpmProject();
        project.setProjectId(42L);
        project.setProjectStatus("IN_PROGRESS");
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(project);
        RpmProjectPeriodRecord existing = new RpmProjectPeriodRecord();
        existing.setProjectId(99L);
        when(recordMapper.selectById(5L)).thenReturn(existing);
        RpmProjectPeriodRecordBo bo = new RpmProjectPeriodRecordBo();
        bo.setProjectId(42L);
        bo.setRecordId(5L);
        assertThrows(ServiceException.class, () -> service.saveDraft(bo));
        verify(recordMapper, never()).updateById(any(RpmProjectPeriodRecord.class));
    }

    @Test
    void forgedSourceAmountIsRejectedBeforeAnyWrite() throws Exception {
        emptySources();
        RpmProjectPeriodRecordVo preview = service.previewReport(request("2026-01", "2026-06"));
        var source = (com.fasterxml.jackson.databind.node.ObjectNode) objectMapper.readTree(preview.getSourceSnapshot());
        source.put("executionAmount", 999999);
        RpmProjectPeriodRecordBo bo = reportDraft();
        bo.setSourceSnapshot(source.toString());
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(ongoingProject());

        assertThrows(ServiceException.class, () -> service.saveDraft(bo));

        verify(recordMapper, never()).insert(any(RpmProjectPeriodRecord.class));
    }

    @Test
    void savedReportKeepsOriginalSnapshotWhenSourcesChange() {
        RpmProjectPeriodRecord existing = new RpmProjectPeriodRecord();
        existing.setRecordId(5L);
        existing.setProjectId(42L);
        existing.setRecordMode("PHASE");
        existing.setReportFrom("2026-01");
        existing.setReportTo("2026-06");
        String fixedSource = "{\"projectId\":\"42\",\"reportFrom\":\"2026-01\",\"reportTo\":\"2026-06\",\"executionAmount\":125}";
        existing.setSourceSnapshot(fixedSource);
        when(recordMapper.selectById(5L)).thenReturn(existing);
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(ongoingProject());
        when(recordMapper.updateById(any(RpmProjectPeriodRecord.class))).thenReturn(1);
        RpmProjectPeriodRecordBo bo = reportDraft();
        bo.setRecordId(5L);
        bo.setProgressSummary("负责人补充问题分析");

        assertEquals(5L, service.saveDraft(bo));

        ArgumentCaptor<RpmProjectPeriodRecord> saved = ArgumentCaptor.forClass(RpmProjectPeriodRecord.class);
        verify(recordMapper).updateById(saved.capture());
        assertEquals(fixedSource, saved.getValue().getSourceSnapshot());
        verifyNoInteractions(budgetExecutionMapper, achievementMapper, milestoneMapper);
    }

    @Test
    void editingSavedReportCannotReplaceItsSourceOrPeriod() {
        RpmProjectPeriodRecord existing = new RpmProjectPeriodRecord();
        existing.setRecordId(5L);
        existing.setProjectId(42L);
        existing.setSourceSnapshot("{\"fixed\":true}");
        existing.setReportFrom("2026-01");
        existing.setReportTo("2026-06");
        when(recordMapper.selectById(5L)).thenReturn(existing);
        when(projectMapper.selectByIdForUpdate(42L)).thenReturn(ongoingProject());
        RpmProjectPeriodRecordBo bo = reportDraft();
        bo.setRecordId(5L);
        bo.setSourceSnapshot("{\"fixed\":false}");
        assertThrows(ServiceException.class, () -> service.saveDraft(bo));
        verify(recordMapper, never()).updateById(any(RpmProjectPeriodRecord.class));
    }

    private static RpmProjectPeriodRecordBo reportDraft() {
        RpmProjectPeriodRecordBo bo = new RpmProjectPeriodRecordBo();
        bo.setProjectId(42L);
        bo.setRecordMode("PHASE");
        bo.setPhaseName("中期检查");
        bo.setReportFrom("2026-01");
        bo.setReportTo("2026-06");
        return bo;
    }

    private static RpmProject ongoingProject() {
        RpmProject project = new RpmProject();
        project.setProjectId(42L);
        project.setProjectStatus("IN_PROGRESS");
        return project;
    }

    private void emptySources() {
        when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(budgetExecutionMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(milestoneMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(achievementMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
    }

    private static RpmProjectReportPreviewBo request(String from, String to) {
        RpmProjectReportPreviewBo bo = new RpmProjectReportPreviewBo();
        bo.setProjectId(42L);
        bo.setPhaseName("中期检查");
        bo.setReportFrom(from);
        bo.setReportTo(to);
        return bo;
    }

    private static Date day(String date) {
        return Date.from(LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static void assertQueryContains(Wrapper<?> wrapper, Object... values) {
        wrapper.getSqlSegment();
        assertTrue(((AbstractWrapper<?, ?, ?>) wrapper).getParamNameValuePairs().values().containsAll(List.of(values)));
    }
}
