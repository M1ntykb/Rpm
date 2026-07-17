package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectDocType;

import java.io.Serial;
import java.io.Serializable;

/**
 * 项目材料类型（下拉）
 */
@Data
@AutoMapper(target = RpmProjectDocType.class)
public class RpmProjectDocTypeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long docTypeId;

    private String typeCode;

    private String typeName;

    private String bizPhase;

    /** OSS 大类：APPLY_FORM/BUDGET/ACHIEVEMENT/MONTHLY/MID_TERM/MILESTONE/CLOSURE/OTHER */
    private String ossCategory;

    private Integer sortOrder;

    private String status;
}
