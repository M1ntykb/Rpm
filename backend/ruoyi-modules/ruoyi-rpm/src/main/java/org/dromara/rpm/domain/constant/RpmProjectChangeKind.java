package org.dromara.rpm.domain.constant;

/**
 * 项目变更申请业务类型
 */
public final class RpmProjectChangeKind {

    /** 字段变更（负责人/期限/任务/成员等） */
    public static final String FIELD_CHANGE = "FIELD_CHANGE";
    /** 经费/成果归集报批 */
    public static final String COLLECTION_SUBMIT = "COLLECTION_SUBMIT";

    private RpmProjectChangeKind() {
    }

    public static boolean isCollectionSubmit(String kind) {
        return COLLECTION_SUBMIT.equals(kind);
    }
}
