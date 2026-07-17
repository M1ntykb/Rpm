package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 项目成果域统一业务异常（错误码段 {@code 5204xx}）。
 */
public final class RpmAchievementErrorMessages {

    private RpmAchievementErrorMessages() {
    }

    /** 导出/归集时项目 ID 不能为空。 */
    public static final int CODE_PROJECT_ID_REQUIRED = 520401;
    /** 成果记录不存在。 */
    public static final int CODE_NOT_FOUND = 520402;
    /** 删除时部分成果记录不存在。 */
    public static final int CODE_DELETE_PARTIAL_MISSING = 520403;
    /** 成果类型不能为空。 */
    public static final int CODE_TYPE_REQUIRED = 520404;
    /** 成果类型无效。 */
    public static final int CODE_TYPE_INVALID = 520405;
    /** 成果日期不能晚于当前日期。 */
    public static final int CODE_PUBLISH_DATE_FUTURE = 520406;
    /** 成果已发布，不能重复发布。 */
    public static final int CODE_ALREADY_PUBLISHED = 520407;

    public static final String PROJECT_ID_REQUIRED = "项目ID不能为空";
    public static final String NOT_FOUND = "成果记录不存在";
    public static final String DELETE_PARTIAL_MISSING = "成果记录不存在或已删除";
    public static final String TYPE_REQUIRED = "成果类型不能为空";
    public static final String TYPE_INVALID =
        "成果类型无效，请使用字典：PAPER/PATENT/SOFTWARE_COPYRIGHT/BOOK/AWARD/STANDARD/OTHER";
    public static final String PUBLISH_DATE_FUTURE = "成果日期不能晚于当前日期";
    public static final String ALREADY_PUBLISHED = "该成果已发布至门户，不能重复发布";

    public static ServiceException projectIdRequired() {
        return new ServiceException(PROJECT_ID_REQUIRED, CODE_PROJECT_ID_REQUIRED);
    }

    public static ServiceException notFound() {
        return new ServiceException(NOT_FOUND, CODE_NOT_FOUND);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException(DELETE_PARTIAL_MISSING, CODE_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException typeRequired() {
        return new ServiceException(TYPE_REQUIRED, CODE_TYPE_REQUIRED);
    }

    public static ServiceException typeInvalid() {
        return new ServiceException(TYPE_INVALID, CODE_TYPE_INVALID);
    }

    public static ServiceException publishDateFuture() {
        return new ServiceException(PUBLISH_DATE_FUTURE, CODE_PUBLISH_DATE_FUTURE);
    }

    public static ServiceException alreadyPublished() {
        return new ServiceException(ALREADY_PUBLISHED, CODE_ALREADY_PUBLISHED);
    }
}
