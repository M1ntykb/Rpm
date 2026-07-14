package org.dromara.rpm.service.support.oss;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.enums.RpmOssCategory;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.service.support.RpmOssUploadErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmOssCategoryResolverTest {

    @Mock
    private RpmProjectDocTypeMapper docTypeMapper;

    @InjectMocks
    private RpmOssCategoryResolver categoryResolver;

    @Test
    void fromDocType_applyPhase_returnsApplyForm() {
        RpmProjectDocType docType = new RpmProjectDocType();
        docType.setTypeCode("OTHER_DOC");
        docType.setTypeName("立项材料");
        docType.setBizPhase("APPLY");

        assertEquals(RpmOssCategory.APPLY_FORM, RpmOssCategoryResolver.fromDocType(docType));
    }

    @Test
    void fromDocType_nameContainsBudget_returnsBudget() {
        RpmProjectDocType docType = new RpmProjectDocType();
        docType.setTypeCode("CUSTOM");
        docType.setTypeName("项目预算表");
        docType.setBizPhase("EXECUTE");

        assertEquals(RpmOssCategory.BUDGET, RpmOssCategoryResolver.fromDocType(docType));
    }

    @Test
    void resolve_invalidCategoryCode_throws520943() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> categoryResolver.resolve("NOPE", null));

        assertEquals(RpmOssUploadErrorMessages.CODE_CATEGORY_INVALID, ex.getCode());
    }

    @Test
    void resolve_validCategoryCode_returnsCategory() {
        assertEquals(RpmOssCategory.APPLY_FORM, categoryResolver.resolve("APPLY_FORM", null));
    }
}
