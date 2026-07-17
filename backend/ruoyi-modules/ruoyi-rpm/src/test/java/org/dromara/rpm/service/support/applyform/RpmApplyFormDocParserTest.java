package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormDocParserTest {

    private static final byte[] OLE_HEAD = {(byte) 0xD0, (byte) 0xCF, (byte) 0x11, (byte) 0xE0};

    @Test
    void supports_docSuffixAndRejectsDocx() {
        RpmApplyFormDocParser parser = new RpmApplyFormDocParser();
        assertTrue(parser.supports("申报表.doc", new ByteArrayInputStream(OLE_HEAD)));
        assertFalse(parser.supports("申报表.docx", new ByteArrayInputStream(new byte[0])));
    }

    @Test
    void supports_oleMagicWithoutSuffix() throws Exception {
        RpmApplyFormDocParser parser = new RpmApplyFormDocParser();
        byte[] head = new byte[8];
        System.arraycopy(OLE_HEAD, 0, head, 0, OLE_HEAD.length);
        assertTrue(parser.supports("attachment", new ByteArrayInputStream(head)));
    }

    @Test
    @EnabledIf("docSampleAvailable")
    void parse_docSample_producesFields() throws Exception {
        Path doc = resolveDocSample();
        byte[] bytes = Files.readAllBytes(doc);
        RpmApplyFormParseVo vo = new RpmApplyFormDocParser().parseBytes(bytes);
        assertNotNull(vo.getTemplateName());
        assertTrue(vo.getTemplateName().contains("doc"));
    }

    static boolean docSampleAvailable() {
        return resolveDocSample() != null;
    }

    private static Path resolveDocSample() {
        String temp = System.getenv("TEMP");
        if (temp != null) {
            Path p = Path.of(temp, "rpm_apply_sample.doc");
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        Path cp = Path.of("src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.doc");
        if (Files.isRegularFile(cp)) {
            return cp;
        }
        return null;
    }
}
