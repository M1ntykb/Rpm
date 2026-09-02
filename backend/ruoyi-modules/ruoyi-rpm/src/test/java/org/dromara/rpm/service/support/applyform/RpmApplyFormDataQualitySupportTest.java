package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.vo.RpmApplyFormAccuracyStatsVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyFormDataQualitySupportTest {

    @Mock
    private RpmProjectStatusLogService statusLogService;
    @Mock
    private RpmProjectStatusLogMapper statusLogMapper;

    @InjectMocks
    private RpmApplyFormDataQualitySupport support;

    @Test
    void fingerprint_shortTextShouldStayPlain() {
        assertEquals("华北有色", RpmApplyFormDataQualitySupport.fingerprint("  华北有色  "));
    }

    @Test
    void fingerprint_longTextShouldFitColumnAndBeStable() {
        String raw = "背景".repeat(80);
        String fp = RpmApplyFormDataQualitySupport.fingerprint(raw);
        assertEquals(100, fp.length());
        assertTrue(fp.contains("#"));
        assertEquals(fp, RpmApplyFormDataQualitySupport.fingerprint(raw));
    }

    @Test
    void snapshotFromParseVo_shouldKeepScalarAndBudgetDigest() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        vo.setProjectName("科研项目管理系统");
        vo.setTotalBudgetWan(new BigDecimal("3.10"));
        Map<String, String> snap = RpmApplyFormDataQualitySupport.snapshotFromParseVo(
            vo, List.of("projectName", "totalBudgetWan", "missing"));
        assertEquals("科研项目管理系统", snap.get("projectName"));
        assertEquals("3.1", snap.get("totalBudgetWan"));
    }

    @Test
    void recordApplied_shouldWriteOcrLogsForSelectedFields() {
        RpmProject project = new RpmProject();
        project.setProjectId(9L);
        support.recordApplied(project, List.of("projectName", "blankSkip"),
            Map.of("projectName", "甲项目"), false);
        verify(statusLogService).save(eq(project), eq(RpmApplyFormDataQualitySupport.CHANGE_TYPE_OCR),
            eq("projectName"), isNull(), eq("甲项目"), eq("申报表解析回填"), isNull(), any());
        verify(statusLogService, never()).save(eq(project), any(), eq("blankSkip"), any(), any(), any(), any(), any());
    }

    @Test
    void recordRevisions_whenProjectNameChanged_shouldWriteRevision() {
        RpmProject project = new RpmProject();
        project.setProjectId(9L);
        project.setProjectName("人工修订名");
        project.setTotalBudgetAmount(new BigDecimal("31000"));

        RpmProjectStatusLog ocrName = new RpmProjectStatusLog();
        ocrName.setFieldCode("projectName");
        ocrName.setChangeType(RpmApplyFormDataQualitySupport.CHANGE_TYPE_OCR);
        ocrName.setAfterValue("识别名");
        RpmProjectStatusLog ocrBudget = new RpmProjectStatusLog();
        ocrBudget.setFieldCode("totalBudgetWan");
        ocrBudget.setChangeType(RpmApplyFormDataQualitySupport.CHANGE_TYPE_OCR);
        ocrBudget.setAfterValue("3.1");
        when(statusLogMapper.selectList(any())).thenReturn(List.of(ocrName, ocrBudget));

        support.recordRevisions(project);

        ArgumentCaptor<String> fieldCaptor = ArgumentCaptor.forClass(String.class);
        verify(statusLogService).save(eq(project), eq(RpmApplyFormDataQualitySupport.CHANGE_TYPE_REVISION),
            fieldCaptor.capture(), eq("识别名"), eq("人工修订名"), any(), isNull(), any());
        assertEquals("projectName", fieldCaptor.getValue());
    }

    @Test
    void accuracyStats_shouldComputeUnrevisedOverApplied() {
        RpmProject project = new RpmProject();
        project.setProjectId(9L);
        project.setProjectName("识别名");
        project.setTotalBudgetAmount(new BigDecimal("99999"));

        RpmProjectStatusLog ocrName = new RpmProjectStatusLog();
        ocrName.setFieldCode("projectName");
        ocrName.setChangeType(RpmApplyFormDataQualitySupport.CHANGE_TYPE_OCR);
        ocrName.setAfterValue("识别名");
        RpmProjectStatusLog ocrBudget = new RpmProjectStatusLog();
        ocrBudget.setFieldCode("totalBudgetWan");
        ocrBudget.setChangeType(RpmApplyFormDataQualitySupport.CHANGE_TYPE_OCR);
        ocrBudget.setAfterValue("3.1");
        when(statusLogMapper.selectList(any())).thenReturn(List.of(ocrName, ocrBudget));

        RpmApplyFormParseVo parseVo = new RpmApplyFormParseVo();
        parseVo.setReviewFields(List.of("totalBudgetWan"));
        parseVo.setOcrEngine("unlimited");

        RpmApplyFormAccuracyStatsVo stats = support.accuracyStats(project, parseVo);
        assertEquals(2, stats.getAppliedFieldCount());
        assertEquals(1, stats.getRevisedFieldCount());
        assertEquals(1, stats.getUnrevisedFieldCount());
        assertEquals(new BigDecimal("0.5000"), stats.getAccuracyRate());
        assertEquals(1, stats.getReviewFieldCount());
        assertEquals(Boolean.TRUE, stats.getViaOcr());
    }
}
