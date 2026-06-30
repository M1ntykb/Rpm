package org.dromara.rpm.service.support;

/**
 * 项目编号生成锁公共常量。
 * <p>仅用于单实例 JVM 内串行化 {@code project_no} 生成（避免并发下重复编号）。
 * <b>多实例部署须知</b>：单机锁跨实例互不可见，需补库表唯一约束 + 重试或序列表，否则会重复生成 project_no。
 * 当前为技术债：暂保留单机锁，待多实例部署方案确认后再升级为 Redisson 分布式锁或 DB 序列表。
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
