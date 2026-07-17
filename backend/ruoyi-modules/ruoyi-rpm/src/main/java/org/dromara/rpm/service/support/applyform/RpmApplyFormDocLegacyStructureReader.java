package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 从 .doc 表格结构读取申报表成员段。
 */
public final class RpmApplyFormDocLegacyStructureReader {

    private RpmApplyFormDocLegacyStructureReader() {
    }

    public static List<RpmProjectMemberBo> parseMembers(byte[] docBytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(docBytes);
             HWPFDocument doc = new HWPFDocument(in)) {
            Range range = doc.getRange();
            TableIterator iter = new TableIterator(range);
            while (iter.hasNext()) {
                Table table = iter.next();
                List<RpmProjectMemberBo> members = RpmApplyFormMemberTableParse.parseMembers(
                    RpmApplyFormWordTableRows.fromHwpf(table));
                if (!members.isEmpty()) {
                    return members;
                }
            }
        }
        return List.of();
    }
}
