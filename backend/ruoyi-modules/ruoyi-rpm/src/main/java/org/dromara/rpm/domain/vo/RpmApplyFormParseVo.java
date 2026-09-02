package org.dromara.rpm.domain.vo;

import lombok.Data;
import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 科研项目申报表（docx）识别结果，字段与 {@link org.dromara.rpm.domain.bo.RpmProjectBo} 对齐。
 */
@Data
public class RpmApplyFormParseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long ossId;

    private String originalFileName;

    /** 识别到的模板名称（如华北有色 docx 样表） */
    private String templateName;

    private String projectName;

    private String reportingUnit;

    /** yyyy-MM-dd */
    private String applyFillDate;

    private String leaderName;

    private BigDecimal totalBudgetWan;

    private BigDecimal appliedBudgetWan;

    /** yyyy-MM-dd */
    private String planStartDate;

    /** yyyy-MM-dd */
    private String planEndDate;

    private String backgroundNecessity;

    private String researchFoundation;

    private String progressPlan;

    private String expectedTarget;

    private String researchSummary;

    private String innovationPoints;

    private String technicalRoute;

    private String expectedBenefits;

    private List<RpmProjectMemberBo> memberList = new ArrayList<>();

    /** 科研项目费用预算表明细（万元，与前端 ApplyBudgetLine 一致） */
    private List<RpmApplyFormBudgetLineBo> budgetLines = new ArrayList<>();

    /** 字段名 -> 是否识别到非空值（供前端展示勾选） */
    private Map<String, Boolean> recognizedFields = new LinkedHashMap<>();

    /** 需人工复核的字段 key（识别值异常/顺序矛盾等，供前端高亮；业务优化 5.5） */
    private List<String> reviewFields = new ArrayList<>();

    /** 解析提示（未识别项、格式降级说明等） */
    private List<String> parseNotes = new ArrayList<>();

    /** OCR 引擎标识（tesseract / unlimited），非 OCR 路径为 null */
    private String ocrEngine;
}
