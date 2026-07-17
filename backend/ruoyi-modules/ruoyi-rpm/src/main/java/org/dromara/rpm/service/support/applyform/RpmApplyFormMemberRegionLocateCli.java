package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** 开发调试：从文本层 PDF 定位成员表垂直比例 */
public final class RpmApplyFormMemberRegionLocateCli {

    public static void main(String[] args) throws Exception {
        Path pdf = Path.of(args[0]);
        try (PDDocument doc = Loader.loadPDF(pdf.toFile())) {
            int pages = doc.getNumberOfPages();
            System.out.println("pages=" + pages);
            for (int page = 1; page <= pages; page++) {
                KeywordPositionStripper stripper = new KeywordPositionStripper(page - 1);
                stripper.setSortByPosition(true);
                stripper.getText(doc);
                float pageHeight = doc.getPage(page - 1).getMediaBox().getHeight();
                for (String kw : List.of("项目组主要成员情况", "主要成员", "科研项目费用预算表")) {
                    Float y = stripper.firstY(kw);
                    if (y != null) {
                        float ratio = 1f - (y / pageHeight);
                        System.out.println("page=" + page + " kw=" + kw + " y=" + y + " topRatio~" + ratio);
                    }
                }
            }
        }
    }

    private static final class KeywordPositionStripper extends PDFTextStripper {
        private final int targetPage;
        private Float memberY;

        KeywordPositionStripper(int targetPage) throws IOException {
            super();
            this.targetPage = targetPage;
        }

        @Override
        protected void writeString(String text, List<TextPosition> positions) {
            if (getCurrentPageNo() - 1 != targetPage || positions.isEmpty()) {
                return;
            }
            String collapsed = text.replace(" ", "");
            if (collapsed.contains("项目组主要成员") || collapsed.contains("主要成员情况")) {
                memberY = positions.get(0).getYDirAdj();
            }
        }

        Float firstY(String keyword) {
            return memberY;
        }
    }
}
