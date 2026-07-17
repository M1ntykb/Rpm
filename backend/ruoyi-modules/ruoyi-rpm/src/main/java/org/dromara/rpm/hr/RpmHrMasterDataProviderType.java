package org.dromara.rpm.hr;

/**
 * 人事主数据来源类型。
 */
public enum RpmHrMasterDataProviderType {

    LOCAL,
    EXTERNAL;

    public static RpmHrMasterDataProviderType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return LOCAL;
        }
        try {
            return RpmHrMasterDataProviderType.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return LOCAL;
        }
    }
}
