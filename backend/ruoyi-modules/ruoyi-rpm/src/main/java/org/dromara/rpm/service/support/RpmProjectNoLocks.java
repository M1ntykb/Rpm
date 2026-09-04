package org.dromara.rpm.service.support;

/**
 * 项目编号生成锁公共常量。
 * <p>单实例 JVM 内串行化 {@code project_no} 生成。多实例以库表 {@code uk_rpm_project_no}
 * 唯一约束 + 冲突重试兜底（见 {@link RpmProjectNoConflict}）。</p>
 */
public final class RpmProjectNoLocks {

    private RpmProjectNoLocks() {
    }

    /**
     * 单机 project_no 生成串行锁。供 {@code RpmProjectServiceImpl} 与 {@code RpmApprovalManageServiceImpl} 共用，
     * 避免此前两处各自 {@code new Object()} 锁互不可见导致的跨方法并发重复。
     */
    public static final Object PROJECT_NO_GENERATE_LOCK = new Object();
}
