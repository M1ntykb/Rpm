package org.dromara.rpm.service.support;

import org.springframework.dao.DuplicateKeyException;

/**
 * 判断是否为 {@code uk_rpm_project_no} 冲突，供编号重试使用。
 */
public final class RpmProjectNoConflict {

    private RpmProjectNoConflict() {
    }

    public static boolean isProjectNoUniqueViolation(DuplicateKeyException ex) {
        if (ex == null) {
            return false;
        }
        String msg = String.valueOf(ex.getMessage()).toLowerCase();
        Throwable cause = ex.getCause();
        String causeMsg = cause == null ? "" : String.valueOf(cause.getMessage()).toLowerCase();
        return msg.contains("uk_rpm_project_no")
            || causeMsg.contains("uk_rpm_project_no")
            || (msg.contains("project_no") && msg.contains("duplicate"))
            || (causeMsg.contains("project_no") && causeMsg.contains("duplicate"));
    }
}
