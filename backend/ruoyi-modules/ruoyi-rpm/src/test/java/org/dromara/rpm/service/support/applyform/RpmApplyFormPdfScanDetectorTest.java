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
        String sample = "填报单位：技术创新中心 2026年2月26日 项目名称 测试 项目组主要成员情况 研究目标";
        assertFalse(RpmApplyFormPdfScanDetector.isLikelyScanned(sample));
    }
}
