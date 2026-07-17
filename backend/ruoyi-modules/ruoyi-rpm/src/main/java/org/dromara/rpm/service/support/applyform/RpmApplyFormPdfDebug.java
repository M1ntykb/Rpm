package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 本地调试 PDF 文本与成员解析：mvn -pl ruoyi-modules/ruoyi-rpm exec:java -Dexec.mainClass=... -Dexec.args="path.pdf" */
public final class RpmApplyFormPdfDebug {

    public static void main(String[] args) throws Exception {
        Path pdf = args.length > 0
            ? Path.of(args[0])
            : Path.of("F:/Minio/rpm/2026/05/25/b0bdd15e5e104133869c1c5e218ca9ae.pdf");
        if (!Files.exists(pdf)) {
            System.err.println("missing " + pdf);
            return;
        }
        byte[] bytes = Files.readAllBytes(pdf);
        String raw;
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            raw = stripper.getText(doc);
        }
        System.out.println("RAW_LEN=" + raw.length());
        String block = RpmApplyFormPdfTextNormalizer.extractMemberBlock(raw);
        System.out.println("BLOCK_LEN=" + block.length());
        try {
            var m = RpmApplyFormMemberParser.class.getDeclaredMethod("clusterMemberLineBuffers", String.class, boolean.class);
            m.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.List<String> bufs = (java.util.List<String>) m.invoke(null, block, false);
            System.out.println("BUFFERS=" + bufs.size());
            for (int i = 0; i < bufs.size(); i++) {
                System.out.println("BUF[" + i + "]=" + bufs.get(i));
            }
        } catch (ReflectiveOperationException ex) {
            System.out.println("BUFFERS=error " + ex.getMessage());
        }
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        System.out.println("MEMBERS=" + members.size());
        for (RpmProjectMemberBo m : members) {
            System.out.printf("%s|major=%s|title=%s|pos=%s|role=%s|edu=%s%n",
                m.getName(), m.getMajor(), m.getTitle(), m.getPosition(), m.getProjectRole(), m.getEducation());
        }
    }

    private RpmApplyFormPdfDebug() {
    }
}
