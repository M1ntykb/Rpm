package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("dev")
class RpmApplyFormDelegatingOcrTextExtractorTest {

    private RpmApplyFormOcrProperties properties;
    private RpmApplyFormTesseractOcrTextExtractor tesseract;
    private RpmApplyFormUnlimitedOcrTextExtractor unlimited;
    private ObjectProvider<RpmApplyFormTesseractOcrTextExtractor> tesseractProvider;
    private ObjectProvider<RpmApplyFormUnlimitedOcrTextExtractor> unlimitedProvider;
    private RpmApplyFormDelegatingOcrTextExtractor router;

    @BeforeEach
    void setUp() {
        properties = new RpmApplyFormOcrProperties();
        tesseract = mock(RpmApplyFormTesseractOcrTextExtractor.class);
        unlimited = mock(RpmApplyFormUnlimitedOcrTextExtractor.class);
        when(tesseract.engineId()).thenReturn(RpmApplyFormOcrEngineIds.TESSERACT);
        when(unlimited.engineId()).thenReturn(RpmApplyFormOcrEngineIds.UNLIMITED);
        tesseractProvider = mock(ObjectProvider.class);
        unlimitedProvider = mock(ObjectProvider.class);
        when(tesseractProvider.getIfAvailable()).thenReturn(tesseract);
        when(unlimitedProvider.getIfAvailable()).thenReturn(unlimited);
        router = new RpmApplyFormDelegatingOcrTextExtractor(properties, tesseractProvider, unlimitedProvider);
    }

    @Test
    void resolveActiveEngineId_tesseractMode_shouldPickTesseract() {
        properties.setOcrEngine("tesseract");
        when(tesseract.isAvailable()).thenReturn(true);
        assertEquals(RpmApplyFormOcrEngineIds.TESSERACT, router.resolveActiveEngineId());
    }

    @Test
    void resolveActiveEngineId_composite_shouldPreferUnlimited() {
        properties.setOcrEngine("composite");
        when(unlimited.isAvailable()).thenReturn(true);
        when(tesseract.isAvailable()).thenReturn(true);
        assertEquals(RpmApplyFormOcrEngineIds.UNLIMITED, router.resolveActiveEngineId());
    }

    @Test
    void resolveActiveEngineId_composite_shouldFallbackTesseract() {
        properties.setOcrEngine("composite");
        when(unlimited.isAvailable()).thenReturn(false);
        when(tesseract.isAvailable()).thenReturn(true);
        assertEquals(RpmApplyFormOcrEngineIds.TESSERACT, router.resolveActiveEngineId());
    }

    @Test
    void supportsSinglePassMember_unlimitedMode_shouldBeTrue() {
        properties.setOcrEngine("unlimited");
        when(unlimited.isAvailable()).thenReturn(true);
        when(unlimited.supportsSinglePassMember()).thenReturn(true);
        assertTrue(router.supportsSinglePassMember());
    }

    @Test
    void isAvailable_whenNoEngine_shouldReturnFalse() {
        properties.setOcrEngine("tesseract");
        when(tesseract.isAvailable()).thenReturn(false);
        assertFalse(router.isAvailable());
    }
}
