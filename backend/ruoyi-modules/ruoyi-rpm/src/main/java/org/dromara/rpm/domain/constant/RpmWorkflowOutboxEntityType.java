package org.dromara.rpm.domain.constant;

/**
 * Outbox 回写目标聚合。归集报批与字段变更共用 {@link #CHANGE}（同一张申请表）。
 */
public enum RpmWorkflowOutboxEntityType {
    PROJECT,
    CLOSURE_REQUEST,
    STATUS_REQUEST,
    CHANGE,
    ACCEPTANCE,
    TERMINATE,
    UPGRADE
}
