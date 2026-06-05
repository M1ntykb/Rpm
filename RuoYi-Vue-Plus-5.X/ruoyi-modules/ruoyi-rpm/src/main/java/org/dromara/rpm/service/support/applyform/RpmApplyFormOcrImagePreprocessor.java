package org.dromara.rpm.service.support.applyform;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;

/** 成员区裁剪图 OCR 前预处理：灰度 + 对比度增强，减轻扫描底纹噪声。 */
final class RpmApplyFormOcrImagePreprocessor {

    private RpmApplyFormOcrImagePreprocessor() {
    }

    static BufferedImage forMemberRegion(BufferedImage source) {
        if (source == null) {
            return null;
        }
        BufferedImage gray = toGrayscale(source);
        return enhanceContrast(gray, 1.35f, 12f);
    }

    private static BufferedImage toGrayscale(BufferedImage src) {
        BufferedImage gray = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return gray;
    }

    private static BufferedImage enhanceContrast(BufferedImage src, float scale, float offset) {
        RescaleOp op = new RescaleOp(new float[] {scale}, new float[] {offset}, null);
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        op.filter(src, out);
        return out;
    }
}
