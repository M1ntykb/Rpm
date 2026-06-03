package org.dromara.rpm.service.support.applyform;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从 docx 表格结构读取申报表成员段。
 */
public final class RpmApplyFormDocxStructureReader {

    private RpmApplyFormDocxStructureReader() {
    }

    public static List<RpmProjectMemberBo> parseMembers(byte[] docxBytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docxBytes);
             XWPFDocument doc = new XWPFDocument(in)) {
            for (XWPFTable table : doc.getTables()) {
                List<RpmProjectMemberBo> members = RpmApplyFormMemberTableParse.parseMembers(
                    RpmApplyFormWordTableRows.fromXwpf(table));
                if (!members.isEmpty()) {
                    return members;
                }
            }
        }
        return List.of();
    }
}
