package org.dromara.rpm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * RPM OSS 存储分区，对应 MinIO 对象键中的根路径段。
 */
@Getter
@AllArgsConstructor
public enum OssStorageZone {

    RPM("rpm"),
    RPM_ARCHIVE("rpm-archive");

    private final String rootSegment;

    public static OssStorageZone fromParam(String raw) {
        if (raw == null || raw.isBlank() || "rpm".equalsIgnoreCase(raw.trim())) {
            return RPM;
        }
        if ("rpm-archive".equalsIgnoreCase(raw.trim())) {
            return RPM_ARCHIVE;
        }
        return null;
    }
}
