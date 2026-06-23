package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormOcrTextNormalizerTest {

    @Test
    void parseOcr_coverWithoutSpaceBeforeDate_shouldExtractReportingUnit() {
        String text = RpmApplyFormOcrTextNormalizer.forTemplate(
            "填报单位:技术创新中心2026年2月26日sn [n口 、 匹2026.01-2026.7");
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parseOcr(text, null);
        assertEquals("技术创新中心", vo.getReportingUnit());
        assertEquals("2026-02-26", vo.getApplyFillDate());
    }

    @Test
    void parseOcr_spacedCover_shouldExtractReportingUnitAndDate() {
        String text = RpmApplyFormOcrTextNormalizer.forTemplate(
            "填 报 单 位 : 技 术 创 新 中 心 2026 年 2 月 26 日 2026. 01-2026.7");
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parseOcr(text, null);
        assertEquals("技术创新中心", vo.getReportingUnit());
        assertEquals("2026-02-26", vo.getApplyFillDate());
        assertEquals("2026-01-01", vo.getPlanStartDate());
        assertEquals("2026-07-31", vo.getPlanEndDate());
    }

    @Test
    void repairDroppedXiang_shouldFixTruncatedSectionHeaders() {
        String raw = "目组主要成员情况(一般项目人数不超过5人) 目进度安排：2026年1月 目创新点及拟解决";
        String repaired = RpmApplyFormOcrTextNormalizer.repairDroppedXiang(
            RpmApplyFormOcrTextNormalizer.collapseCjkSpaces(raw));
        assertTrue(repaired.contains("项目组主要成员情况"));
        assertTrue(repaired.contains("项目进度安排"));
        assertTrue(repaired.contains("项目创新点及"));
    }

    @Test
    void extractProjectNameBeforeBudget_fromOcrSnippet() {
        String text = RpmApplyFormOcrTextNormalizer.forTemplate(
            "项目组主要成员情况 袁恺擘 男 23 本科 技术员 项目负责 科研项目管理系统科研项目费用预算表2026年度");
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parseOcr(text, null);
        assertEquals("科研项目管理系统", vo.getProjectName());
    }

    @Test
    void repairMemberGenderAnchors_shouldRestoreMisreadGender() {
        String raw = "袁恺擘 囗 23 本科 孙江浩 口 33 中级工程师 吴海霆 O 36 本科";
        String repaired = RpmApplyFormOcrTextNormalizer.prepareMemberRaw(raw);
        assertTrue(repaired.contains("袁恺擘 男 23"));
        assertTrue(repaired.contains("孙江浩 男 33"));
        assertTrue(repaired.contains("吴海霆 男 36"));
    }

    @Test
    void collapseCjkSpaces_shouldMergeSpacedKeywords() {
        String raw = "项 目 名 称 科 研 项 目 管 理 系 统 项 目 负 责 人 袁 恺 擘";
        String collapsed = RpmApplyFormOcrTextNormalizer.collapseCjkSpaces(raw);
        assertEquals("项目名称科研项目管理系统项目负责人袁恺擘", collapsed);
    }

    @Test
    void forTemplate_shouldFixSpacedDateAndPlanPeriod() {
        String raw = "填报单位： 技 术 创 新 中 心 2026 年 2 月 26 日 计划起止时间 2026. 01-2026.7";
        String normalized = RpmApplyFormOcrTextNormalizer.forTemplate(raw);
        assertTrue(normalized.contains("2026年2月26日"));
        assertTrue(normalized.contains("2026.01-2026.7"));
        assertTrue(normalized.contains("技术创新中心"));
    }

    @Test
    void parseOcr_noisyCoverFields_shouldExtractCoreFields() {
        String text = RpmApplyFormOcrTextNormalizer.forTemplate("""
            填报单位： 技 术 创 新 中 心 2026 年 2 月 26 日 项 目 名 称 科 研 项 目 管 理 系 统 项 目 负 责 人 袁 恺 擘 \
            项目总经费（万元） 200 申请经费（万元） 100 计划起止时间 2026. 01-2026.7
            项目研究的主要目的、意义和必要性（简要叙述）：传统科研课题管理依赖线下纸质申报。
            项目研究工作基础及条件（简述）：基于已有的初步系统分析。
            项目进度安排：2026年1月-2月，主要任务是：对系统进行初步分析设计。
            研究目标（简述）：以打造从科研项目立项、预算经费管理为目标。
            主要研究开发内容（简要叙述）：根据项目设定的目标任务，拟开展以下主要开发工作。
            项目创新点及拟解决的关键技术问题（简述）：项目创新点：融入各类技术实现数字化。
            研究方法和工艺技术路线（简要叙述）：系统基本功能该系统采用前后端分离架构。
            预期的经济、社会效益分析及成果应用、产业化衔接情况（简要叙述）：预计能大幅提升效率。
            项目组主要成员情况(一般项目人数不超过5人)：袁 恺 擘 男 23 本科 软件工程 技术员 项目负责
            科研项目费用预算表2026年度（三季度）填报单位：技术创新中心
            """);

        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parseOcr(text, null);
        assertEquals("科研项目管理系统", vo.getProjectName());
        assertEquals("技术创新中心", vo.getReportingUnit());
        assertEquals("2026-02-26", vo.getApplyFillDate());
        assertEquals("袁恺擘", vo.getLeaderName());
        assertEquals("2026-01-01", vo.getPlanStartDate());
        assertEquals("2026-07-31", vo.getPlanEndDate());
        assertTrue(vo.getRecognizedFields().values().stream().anyMatch(Boolean::booleanValue));
        assertFalse(vo.getMemberList().isEmpty());
        assertEquals("袁恺擘", vo.getMemberList().get(0).getName());
    }
}
