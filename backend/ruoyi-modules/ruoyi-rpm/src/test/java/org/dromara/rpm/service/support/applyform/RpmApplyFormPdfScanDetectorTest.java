package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormPdfScanDetectorTest {

    @Test
    void blank_shouldBeScanned() {
        assertTrue(RpmApplyFormPdfScanDetector.isLikelyScanned(""));
        assertTrue(RpmApplyFormPdfScanDetector.isLikelyScanned("   \n  "));
    }

    @Test
    void shortNoise_shouldBeScanned() {
        assertTrue(RpmApplyFormPdfScanDetector.isLikelyScanned("4\n科研项目管理系统"));
    }

    @Test
    void normalApplyFormText_shouldNotBeScanned() {
        String sample = "填报单位：技术创新中心 2026年2月26日 项目名称 科研项目管理系统 "
            + "项目负责人 袁恺擘 项目组主要成员情况 研究目标 主要研究开发内容 "
            + "项目创新点及拟解决的关键技术问题 科研项目费用预算表";
        assertFalse(RpmApplyFormPdfScanDetector.isLikelyScanned(sample));
    }
}
