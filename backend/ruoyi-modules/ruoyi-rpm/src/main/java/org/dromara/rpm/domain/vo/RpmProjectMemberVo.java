package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 项目成员（申报表行）视图，字段名与前端表格一致
 */
@Data
public class RpmProjectMemberVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long memberId;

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

    /** 部门名称（展示） */
    private String deptName;
}
