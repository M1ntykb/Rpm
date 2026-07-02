package org.dromara.rpm.service.support.applyform.ocr.unlimited;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormUnlimitedOcrOutputAdapterTest {

    @Test
    void toPlainText_pipeTable_shouldFlattenRows() {
        String md = """
            # 申报表
            | 姓名 | 性别 | 年龄 |
            | --- | --- | --- |
            | 张三 | 男 | 35 |
            """;
        String plain = RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText(md);
        assertTrue(plain.contains("张三"));
        assertTrue(plain.contains("男"));
        assertTrue(plain.contains("35"));
    }

    @Test
    void toPlainText_vllmGroundingTokens_shouldStrip() {
        String raw = "<|ref|>项目名称<|/ref|><|det|>0,0,1,1<|/det|> 测试";
        String plain = RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText(raw);
        assertTrue(plain.contains("项目名称"));
        assertFalse(plain.contains("<|ref|>"));
        assertFalse(plain.contains("<|det|>"));
    }

    @Test
    void toPlainText_heading_shouldStripMarkdown() {
        String plain = RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText("## 项目名称\n测试项目");
        assertTrue(plain.contains("项目名称"));
        assertTrue(plain.contains("测试项目"));
    }
}
