package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormTemplateParserTest {

    @Test
    void parse_sampleDocxText_shouldExtractCoreFields() throws Exception {
        Path sample = Path.of(System.getenv("TEMP"), "rpm_apply_text.txt");
        String text;
        if (Files.exists(sample)) {
            text = Files.readString(sample, StandardCharsets.UTF_8);
        } else {
            text = """
                填报单位：技术创新中心 2026年1月20日项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）申请经费（万元）计划起止时间2026.01-2026.07
                项目研究的主要目的、意义和必要性（简要叙述）：传统科研课题管理依赖线下纸质申报。
                项目研究工作基础及条件（简述）：基于已有的初步系统分析。
                项目进度安排：2026年1月-2月，主要任务是：对系统进行初步分析设计。
                研究目标（简述）：以打造从科研项目立项、预算经费管理为目标。
                主要研究开发内容（简要叙述）：根据项目设定的目标任务，拟开展以下主要开发工作。
                项目创新点及拟解决的关键技术问题（简述）：项目创新点：融入各类技术实现数字化。
                研究方法和工艺技术路线（简要叙述）：系统基本功能该系统采用前后端分离架构。
                预期的经济、社会效益分析及成果应用、产业化衔接情况（简要叙述）：预计能大幅提升效率。
                项目组主要成员情况(一般项目人数不超过5人)：袁恺擘男23本科软件工程技术员项目总负责孙江浩男33硕士研究生矿物学、岩石学、矿床学中级工程师主任助理项目副负责
                科研项目费用预算表2026年度（三季度）填报单位：技术创新中心
                """;
        }

        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertEquals("科研项目管理系统", vo.getProjectName());
        assertEquals("技术创新中心", vo.getReportingUnit());
        assertEquals("2026-01-20", vo.getApplyFillDate());
        assertEquals("袁恺擘", vo.getLeaderName());
        assertEquals("2026-01-01", vo.getPlanStartDate());
        assertEquals("2026-07-31", vo.getPlanEndDate());
        assertNotNull(vo.getBackgroundNecessity());
        assertFalse(vo.getMemberList().isEmpty());
        if (Files.exists(sample)) {
            assertTrue(vo.getMemberList().size() >= 8, "members=" + vo.getMemberList().size());
            assertEquals("袁恺擘", vo.getMemberList().get(0).getName());
            assertEquals("项目总负责", vo.getMemberList().get(0).getProjectRole());
            assertEquals("项目副负责", vo.getMemberList().get(1).getProjectRole());
            assertEquals("技术顾问", vo.getMemberList().get(3).getProjectRole());
            assertEquals("综合研究", vo.getMemberList().get(4).getProjectRole());
        }
        assertTrue(vo.getRecognizedFields().get("researchSummary"));
    }
}
