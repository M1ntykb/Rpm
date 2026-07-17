package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 月度/阶段填报域统一业务异常（错误码段 {@code 5205xx}）。
 */
public final class RpmPeriodRecordErrorMessages {

    private RpmPeriodRecordErrorMessages() {
    }

    /** 填报记录不存在。 */
    public static final int CODE_NOT_FOUND = 520501;
    /** 删除时部分填报记录不存在。 */
    public static final int CODE_DELETE_PARTIAL_MISSING = 520502;
    /** 月度填报须填写归属年月。 */
    public static final int CODE_MONTHLY_YEAR_MONTH_REQUIRED = 520503;
    /** 年月格式须为 YYYY-MM。 */
    public static final int CODE_MONTHLY_YEAR_MONTH_FORMAT_INVALID = 520504;
    /** 阶段填报须填写阶段名称。 */
    public static final int CODE_PHASE_NAME_REQUIRED = 520505;
    /** 填报类型无效。 */
    public static final int CODE_RECORD_MODE_INVALID = 520506;
    /** 该项目该自然月已存在月度填报。 */
    public static final int CODE_MONTHLY_DUPLICATE = 520507;
    /** 人员姓名不能为空。 */
    public static final int CODE_PERSON_NAME_REQUIRED = 520508;
    /** 工时必须大于 0。 */
    public static final int CODE_WORK_HOURS_INVALID = 520509;
    /** 设备名称不能为空。 */
    public static final int CODE_EQUIPMENT_NAME_REQUIRED = 520510;
    /** 设备使用时长须大于 0（若填写）。 */
    public static final int CODE_USAGE_HOURS_INVALID = 520511;
    /** 指定月份无月度填报，无法生成阶段报告。 */
    public static final int CODE_GENERATE_NO_MONTHLY = 520512;
    /** 归属年月格式须为 YYYY-MM。 */
    public static final int CODE_GENERATE_YEAR_MONTH_INVALID = 520513;

    public static final String NOT_FOUND = "填报记录不存在";
    public static final String DELETE_PARTIAL_MISSING = "记录不存在或已删除";
    public static final String MONTHLY_YEAR_MONTH_REQUIRED = "月度填报须填写归属年月（YYYY-MM）";
    public static final String MONTHLY_YEAR_MONTH_FORMAT_INVALID = "年月格式须为 YYYY-MM";
    public static final String PHASE_NAME_REQUIRED = "阶段填报须填写阶段名称";
    public static final String RECORD_MODE_INVALID = "填报类型无效，仅支持 MONTHLY 或 PHASE";
    public static final String MONTHLY_DUPLICATE = "该项目该自然月已存在月度填报";
    public static final String PERSON_NAME_REQUIRED = "人员姓名不能为空";
    public static final String WORK_HOURS_INVALID = "工时必须大于 0";
    public static final String EQUIPMENT_NAME_REQUIRED = "设备名称不能为空";
    public static final String USAGE_HOURS_INVALID = "设备使用时长须大于 0";
    public static final String GENERATE_NO_MONTHLY = "指定归属年月无月度填报记录，无法自动生成阶段报告";
    public static final String GENERATE_YEAR_MONTH_INVALID = "归属年月格式须为 YYYY-MM";

    public static ServiceException notFound() {
        return new ServiceException(NOT_FOUND, CODE_NOT_FOUND);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException(DELETE_PARTIAL_MISSING, CODE_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException monthlyYearMonthRequired() {
        return new ServiceException(MONTHLY_YEAR_MONTH_REQUIRED, CODE_MONTHLY_YEAR_MONTH_REQUIRED);
    }

    public static ServiceException monthlyYearMonthFormatInvalid() {
        return new ServiceException(MONTHLY_YEAR_MONTH_FORMAT_INVALID, CODE_MONTHLY_YEAR_MONTH_FORMAT_INVALID);
    }

    public static ServiceException phaseNameRequired() {
        return new ServiceException(PHASE_NAME_REQUIRED, CODE_PHASE_NAME_REQUIRED);
    }

    public static ServiceException recordModeInvalid() {
        return new ServiceException(RECORD_MODE_INVALID, CODE_RECORD_MODE_INVALID);
    }

    public static ServiceException monthlyDuplicate() {
        return new ServiceException(MONTHLY_DUPLICATE, CODE_MONTHLY_DUPLICATE);
    }

    public static ServiceException personNameRequired() {
        return new ServiceException(PERSON_NAME_REQUIRED, CODE_PERSON_NAME_REQUIRED);
    }

    public static ServiceException workHoursInvalid() {
        return new ServiceException(WORK_HOURS_INVALID, CODE_WORK_HOURS_INVALID);
    }

    public static ServiceException equipmentNameRequired() {
        return new ServiceException(EQUIPMENT_NAME_REQUIRED, CODE_EQUIPMENT_NAME_REQUIRED);
    }

    public static ServiceException usageHoursInvalid() {
        return new ServiceException(USAGE_HOURS_INVALID, CODE_USAGE_HOURS_INVALID);
    }

    public static ServiceException generateNoMonthly() {
        return new ServiceException(GENERATE_NO_MONTHLY, CODE_GENERATE_NO_MONTHLY);
    }

    public static ServiceException generateYearMonthInvalid() {
        return new ServiceException(GENERATE_YEAR_MONTH_INVALID, CODE_GENERATE_YEAR_MONTH_INVALID);
    }
}
