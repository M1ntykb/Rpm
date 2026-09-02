package org.dromara.rpm.service.support.invoice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.config.RpmInvoiceProperties;
import org.dromara.rpm.service.support.applyform.OcrExtractOptions;
import org.dromara.rpm.service.support.applyform.RpmApplyFormOcrTextExtractor;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 本地电子发票解析：XML 结构化优先，PDF 文本层 + OCR，OFD 按 ZIP 内 XML 尝试。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceLocalParseService {

    private final RpmInvoiceProperties invoiceProperties;
    private final RpmApplyFormOcrTextExtractor ocrTextExtractor;
    private final InvoiceExternalParseClient externalParseClient;

    public InvoiceParseResult parse(byte[] bytes, String fileName, Long ossId) {
        InvoiceParseResult result = new InvoiceParseResult();
        result.setOssId(ossId);
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);

        if (externalParseClient.isEnabled()) {
            InvoiceParseResult external = externalParseClient.parse(bytes, fileName);
            if (external != null && hasCoreFields(external)) {
                external.setOssId(ossId);
                external.setCollectMethod("EXTERNAL");
                external.setParseStatus("SUCCESS");
                return external;
            }
        }

        try {
            if (name.endsWith(".xml") || looksLikeXml(bytes)) {
                fillFromXml(result, bytes);
                result.setCollectMethod("XML");
            } else if (name.endsWith(".ofd")) {
                fillFromOfdZip(result, bytes);
                result.setCollectMethod(StringUtils.isNotBlank(result.getInvoiceNumber()) ? "XML" : "UPLOAD");
            } else if (name.endsWith(".pdf")) {
                fillFromPdf(result, bytes);
            } else {
                result.setParseStatus("FAILED");
                result.setParseMessage("暂不支持的文件类型，请上传 PDF/XML/OFD");
                result.setCollectMethod("UPLOAD");
                return result;
            }
        } catch (Exception e) {
            log.warn("invoice parse failed, file={}", fileName, e);
            result.setParseStatus("FAILED");
            result.setParseMessage("解析失败：" + e.getMessage());
            result.setCollectMethod("UPLOAD");
            return result;
        }

        evaluateStatus(result);
        return result;
    }

    private void fillFromPdf(InvoiceParseResult result, byte[] bytes) throws IOException {
        String text = extractPdfText(bytes);
        if (StringUtils.isBlank(text) || text.trim().length() < 40) {
            if (invoiceProperties.isOcrEnabled() && ocrTextExtractor != null && ocrTextExtractor.isAvailable()) {
                OcrExtractOptions opts = OcrExtractOptions.empty()
                    .maxPages(invoiceProperties.getOcrMaxPages())
                    .skipMemberRegion(true);
                String ocr = ocrTextExtractor.extractFromPdf(bytes, opts);
                if (StringUtils.isNotBlank(ocr)) {
                    text = ocr;
                    result.setCollectMethod("OCR");
                } else {
                    result.setCollectMethod("UPLOAD");
                }
            } else {
                result.setCollectMethod("UPLOAD");
                result.setParseMessage("PDF 文本层不足且 OCR 未启用或不可用");
            }
        } else {
            result.setCollectMethod("UPLOAD");
        }
        result.setRawText(InvoiceTextFieldExtractor.truncateRaw(text, 2000));
        InvoiceTextFieldExtractor.fillFromText(result, text);
    }

    private String extractPdfText(byte[] bytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(doc);
        }
    }

    private void fillFromXml(InvoiceParseResult result, byte[] bytes) throws Exception {
        String xml = new String(bytes, StandardCharsets.UTF_8);
        if (xml.startsWith("\uFEFF")) {
            xml = xml.substring(1);
        }
        result.setRawText(InvoiceTextFieldExtractor.truncateRaw(xml, 2000));
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document doc = factory.newDocumentBuilder()
            .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        doc.getDocumentElement().normalize();

        result.setInvoiceCode(firstText(doc, "InvoiceCode", "fpdm", "FPDM"));
        result.setInvoiceNumber(firstText(doc, "InvoiceNo", "InvoiceNumber", "fphm", "FPHM"));
        result.setCheckCode(firstText(doc, "InvoiceCheckCode", "CheckCode", "jym", "JYM"));
        result.setBuyerName(firstText(doc, "PurchaserName", "BuyerName", "gmfmc", "GmfMc"));
        result.setSellerName(firstText(doc, "SellerName", "xsfmc", "XsfMc"));
        result.setInvoiceType(firstText(doc, "InvoiceType", "InvoiceTypeName", "fplx", "Fplx"));
        result.setTaxAmount(toDecimal(firstText(doc, "TaxAmount", "TotalTaxAmount", "se", "Hjse")));
        result.setAmountWithTax(toDecimal(firstText(doc, "TaxInclusiveTotalAmount", "AmountInFiguers",
            "AmountWithTax", "jshj", "Jshj", "ValoremTax")));
        String dateStr = firstText(doc, "IssueDate", "InvoiceDate", "kprq", "Kprq");
        result.setInvoiceDate(parseFlexibleDate(dateStr));
        if (!hasCoreFields(result)) {
            InvoiceTextFieldExtractor.fillFromText(result, xml);
        }
    }

    /** OFD(zip) 单个 XML 解压上限：10MB */
    private static final long OFD_MAX_ENTRY_BYTES = 10L * 1024 * 1024;
    /** OFD(zip) 累计解压上限：50MB（防 zip 炸弹耗尽内存） */
    private static final long OFD_MAX_TOTAL_BYTES = 50L * 1024 * 1024;
    /** OFD(zip) 条目数上限（防海量小条目消耗内存/句柄） */
    private static final int OFD_MAX_ENTRIES = 200;

    private void fillFromOfdZip(InvoiceParseResult result, byte[] bytes) throws IOException {
        List<byte[]> xmlParts = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            long total = 0;
            int entryCount = 0;
            while ((entry = zis.getNextEntry()) != null) {
                if (++entryCount > OFD_MAX_ENTRIES) {
                    throw new IOException("OFD 条目数超过安全上限，已中止解析");
                }
                String en = entry.getName() == null ? "" : entry.getName().toLowerCase(Locale.ROOT);
                if (!entry.isDirectory() && en.endsWith(".xml")) {
                    // 安全：限制单文件与累计解压字节数，防 zip 炸弹 DoS
                    byte[] part = readEntryLimited(zis, OFD_MAX_ENTRY_BYTES);
                    total += part.length;
                    if (total > OFD_MAX_TOTAL_BYTES) {
                        throw new IOException("OFD 解压内容超过安全上限，已中止解析");
                    }
                    xmlParts.add(part);
                }
            }
        }
        for (byte[] part : xmlParts) {
            try {
                fillFromXml(result, part);
                if (hasCoreFields(result)) {
                    return;
                }
            } catch (Exception ignored) {
                // try next xml part
            }
        }
        StringBuilder joined = new StringBuilder();
        for (byte[] part : xmlParts) {
            joined.append(new String(part, StandardCharsets.UTF_8)).append('\n');
        }
        if (!joined.isEmpty()) {
            result.setRawText(InvoiceTextFieldExtractor.truncateRaw(joined.toString(), 2000));
            InvoiceTextFieldExtractor.fillFromText(result, joined.toString());
        }
        if (!hasCoreFields(result)) {
            result.setParseMessage("OFD 未解析到完整票面，建议改用电子发票 XML 或 PDF");
        }
    }

    private static byte[] readEntryLimited(ZipInputStream zis, long maxBytes) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long read = 0;
        int n;
        while ((n = zis.read(buf)) != -1) {
            read += n;
            if (read > maxBytes) {
                throw new IOException("OFD 内单个 XML 超过大小限制，已中止解析");
            }
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private void evaluateStatus(InvoiceParseResult result) {
        if ("FAILED".equals(result.getParseStatus())) {
            return;
        }
        if (hasCoreFields(result)) {
            result.setParseStatus("SUCCESS");
            if (StringUtils.isBlank(result.getParseMessage())) {
                result.setParseMessage("识别成功，请核对后入账");
            }
        } else if (StringUtils.isNotBlank(result.getInvoiceNumber())
            || result.getAmountWithTax() != null
            || StringUtils.isNotBlank(result.getSellerName())) {
            result.setParseStatus("PARTIAL");
            if (StringUtils.isBlank(result.getParseMessage())) {
                result.setParseMessage("部分字段已识别，请手工补全");
            }
        } else {
            result.setParseStatus("FAILED");
            if (StringUtils.isBlank(result.getParseMessage())) {
                result.setParseMessage("未能识别有效票面字段");
            }
        }
    }

    private static boolean hasCoreFields(InvoiceParseResult r) {
        return r != null
            && StringUtils.isNotBlank(r.getInvoiceNumber())
            && r.getAmountWithTax() != null;
    }

    private static boolean looksLikeXml(byte[] bytes) {
        if (bytes == null || bytes.length < 5) {
            return false;
        }
        String head = new String(bytes, 0, Math.min(bytes.length, 64), StandardCharsets.UTF_8).trim();
        return head.startsWith("<?xml") || head.startsWith("<");
    }

    private static String firstText(Document doc, String... tags) {
        for (String tag : tags) {
            NodeList list = doc.getElementsByTagName(tag);
            for (int i = 0; i < list.getLength(); i++) {
                Node n = list.item(i);
                if (n != null && StringUtils.isNotBlank(n.getTextContent())) {
                    return n.getTextContent().trim();
                }
            }
        }
        return null;
    }

    private static BigDecimal toDecimal(String s) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        try {
            return new BigDecimal(s.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Date parseFlexibleDate(String s) {
        if (StringUtils.isBlank(s)) {
            return null;
        }
        String n = s.trim().replace("年", "-").replace("月", "-").replace("日", "");
        if (n.matches("\\d{8}")) {
            n = n.substring(0, 4) + "-" + n.substring(4, 6) + "-" + n.substring(6, 8);
        }
        for (String p : new String[]{"yyyy-MM-dd", "yyyy/MM/dd", "yyyyMMdd"}) {
            try {
                return new SimpleDateFormat(p, Locale.CHINA).parse(n.length() == 8 && "yyyyMMdd".equals(p) ? s.trim() : n);
            } catch (ParseException ignored) {
                // next
            }
        }
        return null;
    }
}
