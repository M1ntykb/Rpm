package org.dromara.rpm.service.support.applyform.ocr.unlimited;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Unlimited-OCR Markdown 输出 → 模板解析器可消费的纯文本。
 *
 * <p>安全约束：模型输出一律视为不可信文本——剥离控制字符（防 ANSI 转义/日志注入）、
 * 限制总长度（防异常超长输出耗尽下游内存）。权限与字段合法性判定均留在代码层，
 * 不信任「模型已按指令行事」。</p>
 */
@Slf4j
public final class RpmApplyFormUnlimitedOcrOutputAdapter {

    private static final Pattern PIPE_TABLE_ROW = Pattern.compile("^\\|(.+)\\|$");
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s\\-:|]+\\|$");

    /** 输出纯文本最大字符数（约覆盖 15 页申报表文本量的数倍余量） */
    private static final int MAX_OUTPUT_CHARS = 200_000;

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
        text = stripControlChars(text);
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
        String result = String.join("\n", lines).trim();
        if (result.length() > MAX_OUTPUT_CHARS) {
            log.warn("Unlimited-OCR output truncated: {} chars exceeds limit {}", result.length(), MAX_OUTPUT_CHARS);
            result = result.substring(0, MAX_OUTPUT_CHARS);
        }
        return result;
    }

    /** 剥离控制字符（保留 \n \t），防 ANSI 转义序列与日志注入字符进入下游及日志文件。 */
    private static String stripControlChars(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\t') {
                sb.append(c);
            } else if (c >= 0x20 && c != 0x7F && !(c >= 0x80 && c <= 0x9F)) {
                sb.append(c);
            }
        }
        return sb.toString();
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
