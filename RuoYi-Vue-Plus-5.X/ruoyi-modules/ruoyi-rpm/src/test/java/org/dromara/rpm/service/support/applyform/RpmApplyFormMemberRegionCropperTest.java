package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RpmApplyFormMemberRegionCropperTest {

    @Test
    void cropByHeightRatio_shouldSliceVerticalBand() {
        BufferedImage img = new BufferedImage(100, 200, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 200; y++) {
            int color = y < 100 ? Color.WHITE.getRGB() : Color.BLACK.getRGB();
            for (int x = 0; x < 100; x++) {
                img.setRGB(x, y, color);
            }
        }
        BufferedImage crop = RpmApplyFormMemberRegionCropper.cropByHeightRatio(img, 0.5f, 1f);
        assertNotNull(crop);
        assertEquals(100, crop.getWidth());
        assertEquals(100, crop.getHeight());
        assertEquals(Color.BLACK.getRGB(), crop.getRGB(0, 0));
    }
}
