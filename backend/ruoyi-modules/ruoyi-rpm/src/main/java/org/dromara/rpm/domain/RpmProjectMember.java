package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 项目成员表 rpm_project_member（含申报表主要成员行）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project_member")
public class RpmProjectMember extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "member_id")
    private Long memberId;

    private Long projectId;

    private String memberName;

    private String gender;

    private Integer age;

    private String education;

    private String major;

    private String memberTitle;

    private String memberPosition;

    private String projectRole;

    /** 成员所在部门 */
    private Long deptId;

    private Long userId;

    /** DECL 申报表行；可与 LEADER/CORE 等并存 */
    private String memberRole;

    private Date joinDate;

    private Date leaveDate;

    private BigDecimal workloadRatio;

    private Integer sortOrder;

    private String remark;

    @TableLogic
    private String delFlag;
}
