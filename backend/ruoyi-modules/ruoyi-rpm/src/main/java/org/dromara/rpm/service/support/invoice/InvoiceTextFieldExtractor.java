package org.dromara.rpm.service.support.invoice;

import org.dromara.common.core.utils.StringUtils;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从 OCR/文本层抽取增值税发票常见字段。
 */
public final class InvoiceTextFieldExtractor {

    private static final Pattern INVOICE_CODE = Pattern.compile("发票代码[:：\\s]*([0-9]{10,12})");
    private static final Pattern INVOICE_NUMBER = Pattern.compile("发票号码[:：\\s]*([0-9]{8,20})");
    private static final Pattern CHECK_CODE = Pattern.compile("校验码[:：\\s]*([0-9A-Za-z]{4,28})");
    private static final Pattern AMOUNT_WITH_TAX = Pattern.compile("价税合计[:：\\s]*[￥¥]?\\s*([0-9]+(?:\\.[0-9]{1,2})?)");
    private static final Pattern TAX_AMOUNT = Pattern.compile("(?:税额|合计税额)[:：\\s]*[￥¥]?\\s*([0-9]+(?:\\.[0-9]{1,2})?)");
    private static final Pattern INVOICE_DATE = Pattern.compile("开票日期[:：\\s]*([0-9]{4}[-年/.][0-9]{1,2}[-月/.][0-9]{1,2})");
    private static final Pattern BUYER = Pattern.compile("(?:购\\s*买\\s*方|购方)名称[:：\\s]*([^\\n\\r]{2,80})");
    private static final Pattern SELLER = Pattern.compile("(?:销\\s*售\\s*方|销方)名称[:：\\s]*([^\\n\\r]{2,80})");

    private InvoiceTextFieldExtractor() {
    }

    public static void fillFromText(InvoiceParseResult result, String text) {
        if (result == null || StringUtils.isBlank(text)) {
            return;
        }
        String normalized = text.replace('\u00A0', ' ');
        if (StringUtils.isBlank(result.getInvoiceCode())) {
            result.setInvoiceCode(match(INVOICE_CODE, normalized));
        }
        if (StringUtils.isBlank(result.getInvoiceNumber())) {
            result.setInvoiceNumber(match(INVOICE_NUMBER, normalized));
        }
        if (StringUtils.isBlank(result.getCheckCode())) {
            result.setCheckCode(match(CHECK_CODE, normalized));
        }
        if (result.getAmountWithTax() == null) {
            result.setAmountWithTax(toDecimal(match(AMOUNT_WITH_TAX, normalized)));
        }
        if (result.getTaxAmount() == null) {
            result.setTaxAmount(toDecimal(match(TAX_AMOUNT, normalized)));
        }
        if (result.getInvoiceDate() == null) {
            result.setInvoiceDate(parseDate(match(INVOICE_DATE, normalized)));
        }
        if (StringUtils.isBlank(result.getBuyerName())) {
            result.setBuyerName(cleanName(match(BUYER, normalized)));
        }
        if (StringUtils.isBlank(result.getSellerName())) {
            result.setSellerName(cleanName(match(SELLER, normalized)));
        }
        if (StringUtils.isBlank(result.getInvoiceType()) && normalized.contains("专用发票")) {
            result.setInvoiceType("增值税专用发票");
        } else if (StringUtils.isBlank(result.getInvoiceType()) && normalized.contains("普通发票")) {
            result.setInvoiceType("增值税普通发票");
        } else if (StringUtils.isBlank(result.getInvoiceType()) && (normalized.contains("电子发票") || normalized.contains("数电"))) {
            result.setInvoiceType("电子发票");
        }
    }

    public static String truncateRaw(String text, int max) {
        if (text == null) {
            return null;
        }
        String t = text.trim();
        if (t.length() <= max) {
            return t;
        }
        return t.substring(0, max);
    }

    private static String match(Pattern p, String text) {
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private static BigDecimal toDecimal(String s) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Date parseDate(String s) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        String n = s.replace("年", "-").replace("月", "-").replace("日", "")
            .replace("/", "-").replace(".", "-");
        String[] patterns = {"yyyy-MM-dd", "yyyy-M-d"};
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern, Locale.CHINA).parse(n);
            } catch (ParseException ignored) {
                // try next
            }
        }
        return null;
    }

    private static String cleanName(String name) {
        if (name == null) {
            return null;
        }
        String n = name.trim();
        int cut = n.indexOf("纳税人识别号");
        if (cut > 0) {
            n = n.substring(0, cut).trim();
        }
        return n;
    }
}
