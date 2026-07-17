package org.dromara.rpm.service.support.contract;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmInvoiceProperties;
import org.dromara.rpm.service.support.applyform.OcrExtractOptions;
import org.dromara.rpm.service.support.applyform.RpmApplyFormDocxTextExtractor;
import org.dromara.rpm.service.support.applyform.RpmApplyFormOcrTextExtractor;
import org.dromara.rpm.service.support.invoice.InvoiceTextFieldExtractor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 合同附件本地解析：PDF/DOCX 文本层 + 可选 OCR；字段为通用启发式，待真实模版后精调。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractLocalParseService {

    private static final Pattern CONTRACT_NO = Pattern.compile(
        "(?:合同编号|合同号|编号)[:：\\s]*([A-Za-z0-9\\-_/]{4,64})");
    private static final Pattern CONTRACT_NAME = Pattern.compile(
        "(?:合同名称|项目名称)[:：\\s]*([^\\n\\r]{2,120})");
    private static final Pattern PARTY_A = Pattern.compile(
        "(?:甲\\s*方|甲方单位|委托方)[:：\\s]*([^\\n\\r]{2,100})");
    private static final Pattern PARTY_B = Pattern.compile(
        "(?:乙\\s*方|乙方单位|受托方|承接方)[:：\\s]*([^\\n\\r]{2,100})");
    private static final Pattern AMOUNT_INCL = Pattern.compile(
        "(?:合同总?金额|含税总?金额|合同价款|总价款)[:：\\s]*[￥¥]?\\s*([0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:元|万元)?");
    private static final Pattern AMOUNT_EXCL = Pattern.compile(
        "(?:不含税金额|未税金额)[:：\\s]*[￥¥]?\\s*([0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:元|万元)?");
    private static final Pattern TAX_RATE = Pattern.compile(
        "(?:税率|增值税税率)[:：\\s]*([0-9]+(?:\\.[0-9]{1,2})?)\\s*%?");
    private static final Pattern SIGN_DATE = Pattern.compile(
        "(?:签订日期|签署日期|签约日期)[:：\\s]*([0-9]{4}[-年/.][0-9]{1,2}[-月/.][0-9]{1,2})");
    private static final Pattern START_DATE = Pattern.compile(
        "(?:开工日期|开始日期|服务开始|履行期限自)[:：\\s]*([0-9]{4}[-年/.][0-9]{1,2}[-月/.][0-9]{1,2})");
    private static final Pattern END_DATE = Pattern.compile(
        "(?:竣工日期|结束日期|服务结束|履行期限至|至)[:：\\s]*([0-9]{4}[-年/.][0-9]{1,2}[-月/.][0-9]{1,2})");
    private static final Pattern CONTACT = Pattern.compile(
        "(?:甲方负责人|甲方联系人|联系人)[:：\\s]*([^\\n\\r\\d]{2,40})");
    private static final Pattern PHONE = Pattern.compile(
        "(?:联系电话|联系方式|手机|电话)[:：\\s]*(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})");
    private static final Pattern WAN = Pattern.compile("万元");

    private final RpmApplyFormOcrTextExtractor ocrTextExtractor;
    private final RpmInvoiceProperties invoiceProperties;

    public ContractParseResult parse(byte[] bytes, String fileName, Long ossId) {
        ContractParseResult result = new ContractParseResult();
        result.setOssId(ossId);
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        try {
            String text;
            if (name.endsWith(".docx")) {
                text = RpmApplyFormDocxTextExtractor.extractText(bytes);
            } else if (name.endsWith(".doc")) {
                result.setParseMessage("暂不支持旧版 .doc，请另存为 .docx 或 PDF 后再识别");
                return result;
            } else if (name.endsWith(".pdf")) {
                text = extractPdfText(bytes);
                if (StringUtils.isBlank(text) || text.trim().length() < 80) {
                    text = ocrIfNeeded(bytes, text);
                }
            } else {
                result.setParseMessage("当前支持 PDF/DOCX；图片类合同待模版到位后增强");
                return result;
            }
            result.setRawText(InvoiceTextFieldExtractor.truncateRaw(text, 2000));
            fillFromText(result, text);
            if (hasAnyField(result)) {
                result.setParseMessage("已按通用规则抽取，请人工核对；提供真实合同模版后可提升准确率");
            } else {
                result.setParseMessage("未能自动抽取关键字段，请手工填写或后续提供模版再优化");
            }
        } catch (Exception e) {
            log.warn("contract parse failed, file={}", fileName, e);
            result.setParseMessage("解析失败：" + e.getMessage());
        }
        return result;
    }

    private String ocrIfNeeded(byte[] bytes, String fallback) throws IOException {
        if (!invoiceProperties.isOcrEnabled() || ocrTextExtractor == null || !ocrTextExtractor.isAvailable()) {
            return fallback;
        }
        OcrExtractOptions opts = OcrExtractOptions.empty()
            .maxPages(Math.max(3, invoiceProperties.getOcrMaxPages()))
            .skipMemberRegion(true);
        String ocr = ocrTextExtractor.extractFromPdf(bytes, opts);
        return StringUtils.isNotBlank(ocr) ? ocr : fallback;
    }

    private String extractPdfText(byte[] bytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(doc);
        }
    }

    static void fillFromText(ContractParseResult result, String text) {
        if (result == null || StringUtils.isBlank(text)) {
            return;
        }
        String normalized = text.replace('\u00A0', ' ');
        boolean wanUnit = WAN.matcher(normalized).find();

        result.setContractNo(first(CONTRACT_NO, normalized));
        result.setContractName(cleanLine(first(CONTRACT_NAME, normalized)));
        result.setPartyA(cleanLine(first(PARTY_A, normalized)));
        result.setPartyB(cleanLine(first(PARTY_B, normalized)));
        if (StringUtils.isNotBlank(result.getPartyB()) && StringUtils.isBlank(result.getLegalEntity())) {
            result.setLegalEntity(result.getPartyB());
        }

        BigDecimal incl = toAmount(first(AMOUNT_INCL, normalized), wanUnit);
        BigDecimal excl = toAmount(first(AMOUNT_EXCL, normalized), wanUnit);
        result.setAmountInclTax(incl);
        result.setAmountExclTax(excl);
        String rate = first(TAX_RATE, normalized);
        if (rate != null) {
            try {
                result.setTaxRate(new BigDecimal(rate));
            } catch (NumberFormatException ignored) {
                // ignore
            }
        }
        result.setSignDate(parseDate(first(SIGN_DATE, normalized)));
        result.setStartDate(parseDate(first(START_DATE, normalized)));
        result.setEndDate(parseDate(first(END_DATE, normalized)));
        result.setPartyAContact(cleanLine(first(CONTACT, normalized)));
        result.setPartyAPhone(first(PHONE, normalized));
        result.setCurrency("CNY");

        // 主要条款：截取「主要条款/权利义务」后一段文本
        String clauses = extractSection(normalized, "(?:合同主要条款|主要条款|权利与义务|双方权利义务)", 800);
        if (StringUtils.isNotBlank(clauses)) {
            result.setMainClauses(clauses);
        }
    }

    private static String extractSection(String text, String headerRegex, int maxLen) {
        Pattern p = Pattern.compile(headerRegex + "[：:\\s]*([\\s\\S]{20," + maxLen + "})");
        Matcher m = p.matcher(text);
        if (!m.find()) {
            return null;
        }
        String body = m.group(1).trim();
        int cut = body.indexOf('\n');
        // keep multi-line but truncate
        if (body.length() > maxLen) {
            body = body.substring(0, maxLen);
        }
        return body.replaceAll("[\\r\\n]{3,}", "\n\n");
    }

    private static boolean hasAnyField(ContractParseResult r) {
        return StringUtils.isNotBlank(r.getContractNo())
            || StringUtils.isNotBlank(r.getContractName())
            || StringUtils.isNotBlank(r.getPartyA())
            || StringUtils.isNotBlank(r.getPartyB())
            || r.getAmountInclTax() != null
            || r.getSignDate() != null;
    }

    private static String first(Pattern p, String text) {
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private static String cleanLine(String s) {
        if (s == null) {
            return null;
        }
        String n = s.trim();
        int cut = n.indexOf("  ");
        if (cut > 0) {
            n = n.substring(0, cut).trim();
        }
        return n.length() > 120 ? n.substring(0, 120) : n;
    }

    private static BigDecimal toAmount(String s, boolean preferWan) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        try {
            BigDecimal v = new BigDecimal(s.replace(",", "").trim());
            // 数值较小且文中出现「万元」时按万元转元（启发式，可被模版覆盖）
            if (preferWan && v.compareTo(new BigDecimal("1000")) < 0) {
                v = v.multiply(new BigDecimal("10000"));
            }
            return v.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Date parseDate(String s) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        String n = s.trim().replace("年", "-").replace("月", "-").replace("日", "")
            .replace("/", "-").replace(".", "-");
        for (String p : new String[]{"yyyy-MM-dd", "yyyy-M-d"}) {
            try {
                return new SimpleDateFormat(p, Locale.CHINA).parse(n);
            } catch (ParseException ignored) {
                // next
            }
        }
        return null;
    }
}
