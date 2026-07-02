package org.dromara.rpm.service.support.applyform.ocr.unlimited;

import org.dromara.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Unlimited-OCR Markdown 输出 → 模板解析器可消费的纯文本。
 */
public final class RpmApplyFormUnlimitedOcrOutputAdapter {

    private static final Pattern PIPE_TABLE_ROW = Pattern.compile("^\\|(.+)\\|$");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s\\-:|]+\\|$");

    private RpmApplyFormUnlimitedOcrOutputAdapter() {
    }

    /**
     * 将 Markdown 转为近似 PDF 文本层的连续纯文本（保留表格行语义）。
     */
    public static String toPlainText(String markdown) {
        if (StringUtils.isBlank(markdown)) {
            return "";
        }
        String text = stripGroundingTokens(markdown).replace("\r\n", "\n");
        text = stripFrontMatter(text);
        List<String> lines = new ArrayList<>();
        for (String rawLine : text.split("\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                lines.add("");
                continue;
            }
            if (TABLE_SEPARATOR.matcher(line).matches()) {
                continue;
            }
            Matcher pipe = PIPE_TABLE_ROW.matcher(line);
            if (pipe.matches()) {
                lines.add(pipeRowToPlain(pipe.group(1)));
                continue;
            }
            lines.add(stripInlineMarkdown(line));
        }
        return String.join("\n", lines).trim();
    }

    /** vLLM 输出中的 grounding 标记（见 Unlimited-OCR vLLM recipe）。 */
    private static String stripGroundingTokens(String raw) {
        String text = raw;
        text = text.replaceAll("<\\|ref\\|>", "");
        text = text.replaceAll("<\\|/ref\\|>", "");
        text = text.replaceAll("<\\|det\\|>[\\s\\S]*?<\\|/det\\|>", "");
        return text;
    }

    private static String stripFrontMatter(String text) {
        if (text.startsWith("---")) {
            int end = text.indexOf("\n---", 3);
            if (end > 0) {
                return text.substring(end + 4).trim();
            }
        }
        return text;
    }

    private static String pipeRowToPlain(String pipeInner) {
        String[] cells = pipeInner.split("\\|");
        StringBuilder row = new StringBuilder();
        for (String cell : cells) {
            String trimmed = stripInlineMarkdown(cell.trim());
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!row.isEmpty()) {
                row.append(' ');
            }
            row.append(trimmed);
        }
        return row.toString();
    }

    private static String stripInlineMarkdown(String line) {
        String s = line;
        s = s.replaceAll("^#+\\s*", "");
        s = s.replaceAll("\\*\\*(.+?)\\*\\*", "$1");
        s = s.replaceAll("\\*(.+?)\\*", "$1");
        s = s.replaceAll("`(.+?)`", "$1");
        return s.trim();
    }
}
