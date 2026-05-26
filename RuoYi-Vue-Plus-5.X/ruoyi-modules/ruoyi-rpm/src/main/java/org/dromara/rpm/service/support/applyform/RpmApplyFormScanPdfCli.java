package org.dromara.rpm.service.support.applyform;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 开发/冒烟用：将文本 PDF 转为纯图片 PDF。
 * <p>用法：{@code java ... RpmApplyFormScanPdfCli <in.pdf> <out-scan.pdf>}</p>
 */
public final class RpmApplyFormScanPdfCli {

    private RpmApplyFormScanPdfCli() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: RpmApplyFormScanPdfCli <source.pdf> <scan.pdf>");
            System.exit(1);
        }
        Path in = Path.of(args[0]);
        Path out = Path.of(args[1]);
        if (!Files.isRegularFile(in)) {
            System.err.println("Source not found: " + in);
            System.exit(2);
        }
        byte[] scanned = RpmApplyFormScannedPdfFactory.toImageOnlyPdf(Files.readAllBytes(in), 300f);
        Files.createDirectories(out.getParent());
        Files.write(out, scanned);
        System.out.println("scan pdf written: " + out.toAbsolutePath() + " bytes=" + scanned.length);
    }
}
