package org.dromara.rpm.service.support.oss;

import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

@Component
public class RpmOssCategoryResolver {

    private static final Set<String> BUDGET_CODES = Set.of("BUDGET", "APPLY_BUDGET", "FUNDING_ATTACH");
    private static final Set<String> MONTHLY_CODES = Set.of("MONTHLY", "MONTH_REPORT");
    private static final Set<String> MID_CODES = Set.of("MID_TERM", "MIDTERM");
    private static final Set<String> ACHIEVE_CODES = Set.of("ACHIEVEMENT");
    private static final Set<String> CLOSURE_CODES = Set.of(
        "CLOSURE", "ACCEPT_MATERIAL_LIST", "TECH_NOVELTY_SEARCH");

    private final RpmProjectDocTypeMapper docTypeMapper;

    public RpmOssCategoryResolver(RpmProjectDocTypeMapper docTypeMapper) {
        this.docTypeMapper = docTypeMapper;
    }

    public RpmOssCategory resolve(String categoryCode, Long docTypeId) {
        if (categoryCode != null && !categoryCode.isBlank()) {
            RpmOssCategory category = RpmOssCategory.fromCode(categoryCode);
            if (category == null) {
                throw RpmOssUploadErrorMessages.categoryInvalid();
            }
            return category;
        }
        if (docTypeId != null) {
            RpmProjectDocType docType = docTypeMapper.selectById(docTypeId);
            if (docType != null) {
                return fromDocType(docType);
            }
        }
        return RpmOssCategory.OTHER;
    }

    static RpmOssCategory fromDocType(RpmProjectDocType docType) {
        String ossCategory = docType.getOssCategory();
        if (ossCategory != null && !ossCategory.isBlank()) {
            RpmOssCategory category = RpmOssCategory.fromCode(ossCategory);
            if (category != null) {
                return category;
            }
        }
        String typeCode = docType.getTypeCode() == null ? "" : docType.getTypeCode().trim().toUpperCase(Locale.ROOT);
        String typeName = docType.getTypeName() == null ? "" : docType.getTypeName();
        if (BUDGET_CODES.contains(typeCode) || typeName.contains("预算")) {
            return RpmOssCategory.BUDGET;
        }
        if (MONTHLY_CODES.contains(typeCode) || typeName.contains("月度")) {
            return RpmOssCategory.MONTHLY;
        }
        if (MID_CODES.contains(typeCode) || typeName.contains("中期")) {
            return RpmOssCategory.MID_TERM;
        }
        if (ACHIEVE_CODES.contains(typeCode) || typeName.contains("成果")) {
            return RpmOssCategory.ACHIEVEMENT;
        }
        if (CLOSURE_CODES.contains(typeCode) || typeName.contains("结题") || typeName.contains("验收")) {
            return RpmOssCategory.CLOSURE;
        }
        String bizPhase = docType.getBizPhase();
        if ("APPLY".equalsIgnoreCase(bizPhase) || "COMMON".equalsIgnoreCase(bizPhase)) {
            return RpmOssCategory.APPLY_FORM;
        }
        if ("ACCEPTANCE".equalsIgnoreCase(bizPhase)) {
            return RpmOssCategory.CLOSURE;
        }
        return RpmOssCategory.OTHER;
    }
}
