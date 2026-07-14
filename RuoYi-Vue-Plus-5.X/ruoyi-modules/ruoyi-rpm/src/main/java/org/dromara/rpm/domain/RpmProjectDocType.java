package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 项目材料类型配置
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_doc_type")
public class RpmProjectDocType extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "doc_type_id")
    private Long docTypeId;

    private String typeCode;

    private String typeName;

    /** APPLY 立项 / EXECUTE 执行 / ACCEPTANCE 验收结题 / COMMON 通用 */
    private String bizPhase;

    /** OSS 大类：APPLY_FORM/BUDGET/ACHIEVEMENT/MONTHLY/MID_TERM/MILESTONE/CLOSURE/OTHER */
    private String ossCategory;

    private Integer sortOrder;

    /** 0 正常 1 停用 */
    private String status;

    private String remark;

    @TableLogic
    private String delFlag;
}
