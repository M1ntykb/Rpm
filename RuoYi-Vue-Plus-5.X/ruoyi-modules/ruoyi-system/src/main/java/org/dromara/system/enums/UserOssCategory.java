package org.dromara.system.enums;

/**
 * 租户用户 OSS 存储类别，对应 MinIO 路径中的中文文件夹名。
 */
public enum UserOssCategory {

    AVATAR("头像"),
    ID_DOC("证件"),
    OTHER("其他");

    private final String folderName;

    UserOssCategory(String folderName) {
        this.folderName = folderName;
    }

    public String getFolderName() {
        return folderName;
    }
}
