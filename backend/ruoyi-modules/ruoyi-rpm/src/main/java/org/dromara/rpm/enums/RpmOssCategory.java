package org.dromara.rpm.enums;

/**
 * RPM 业务附件 OSS 存储类别，对应 MinIO 路径中的中文文件夹名。
 */
public enum RpmOssCategory {

    APPLY_FORM("申报表"),
    BUDGET("预算"),
    ACHIEVEMENT("成果"),
    MONTHLY("月度材料"),
    MID_TERM("中期报告"),
    MILESTONE("里程碑"),
    CLOSURE("结题"),
    OTHER("其他");

    private final String folderName;

    RpmOssCategory(String folderName) {
        this.folderName = folderName;
    }

    public String getFolderName() {
        return folderName;
    }

    public static RpmOssCategory fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return RpmOssCategory.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
