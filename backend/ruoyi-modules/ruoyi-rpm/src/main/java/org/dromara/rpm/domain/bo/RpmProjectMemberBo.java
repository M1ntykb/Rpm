package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 项目成员申报行（随项目保存提交）
 */
@Data
public class RpmProjectMemberBo implements Serializable {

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
