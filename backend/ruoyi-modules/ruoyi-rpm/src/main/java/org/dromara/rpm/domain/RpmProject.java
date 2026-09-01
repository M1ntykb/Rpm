package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 科研项目主表 rpm_project
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_project")
public class RpmProject extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "project_id")
    private Long projectId;

    private String projectNo;

    private String projectName;

    /** A/B/C/O */
    private String projectCategory;

    /** STANDARD / OPEN_TOPIC / COOP_RD */
    private String projectKind;

    /** 课题属性：VERTICAL/HORIZONTAL/INTERNAL/OTHER */
    private String subjectAttribute;

    /** 0草稿 1预申报 2正式申报 */
    private String applyStatus;

    /** 生命周期状态 */
    private String projectStatus;

    private Long leaderUserId;

    /** 申报人用户ID（填报时登录用户） */
    private Long applicantUserId;

    /** 申报人姓名（快照） */
    private String applicantName;

    private Long undertakingDeptId;

    /** 填报单位（申报表封面，可与承担部门名称不同） */
    private String reportingUnit;

    private String partnerDeptIds;

    private Date planStartDate;

    private Date planEndDate;

    /** 申报表填报日期 */
    private Date applyFillDate;

    private Date actualStartDate;

    private Date actualEndDate;

    private String researchSummary;

    /** 项目研究背景、目的、意义与必要性 */
    private String backgroundNecessity;

    /** 研究工作基础及条件 */
    private String researchFoundation;

    /** 项目进度安排 */
    private String progressPlan;

    private String expectedTarget;

    /** 研究方法与技术路线 */
    private String technicalRoute;

    /** 创新点及关键技术问题 */
    private String innovationPoints;

    /** 预期经济/社会效益与成果应用 */
    private String expectedBenefits;

    private String keywords;

    private BigDecimal totalBudgetAmount;

    /** 申请经费（元），申报表封面栏：项目总经费（支出类合计）+ 专项拨款（I 行） */
    private BigDecimal appliedBudgetAmount;

    /**
     * Warm-Flow 流程实例；正式申报驳回等场景需写回 NULL 解除关联。
     * 全局 {@code updateStrategy=NOT_NULL} 下仅对本字段放宽，否则无法清空。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long flowInstanceId;

    private Date preApplyTime;

    private Date formalApplyTime;

    private Date approvePassTime;

    @Version
    private Integer version;

    private String remark;

    /** 申报附件 OSS，逗号分隔 */
    private String applyAttachmentOssIds;

    /** OSS 固化年月，如 2026/07；首次业务上传写入后不变 */
    private String ossStorageYm;

    /** OSS 固化项目目录，如 1987…_项目名；首次业务上传写入后不变 */
    private String ossStorageDir;

    /** 归档 OSS 固化年月，如 2025/11 */
    private String ossArchiveYm;

    /** 归档 OSS 固化项目目录 */
    private String ossArchiveDir;

    /** 录入来源：SYSTEM / HISTORICAL */
    private String entrySource;

    /** 历史归档确认时间 */
    private Date archiveConfirmTime;

    /** 历史归档确认人 */
    private Long archiveConfirmBy;

    @TableLogic
    private String delFlag;
}
