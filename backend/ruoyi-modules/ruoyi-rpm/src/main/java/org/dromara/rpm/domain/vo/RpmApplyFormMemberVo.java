package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 申报表识别结果中的成员行（输出契约，JSON 字段名与写模型 {@code RpmProjectMemberBo} 对齐）。
 */
@Data
public class RpmApplyFormMemberVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String name;

    private String gender;

    private Integer age;

    private String education;

    private String major;

    private String title;

    private String position;

    private String projectRole;

    /** 成员所在部门 */
    private Long deptId;
}
