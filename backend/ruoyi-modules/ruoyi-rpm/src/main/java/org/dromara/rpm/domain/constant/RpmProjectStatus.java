package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

import java.util.Set;

/**
 * 项目生命周期状态码（与 {@code rpm_project.project_status} 存库值一致）。
 */
public final class RpmProjectStatus {

    public static final String PREPARING = "PREPARING";
    public static final String APPROVING = "APPROVING";
    public static final String CHANGING = "CHANGING";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String CLOSING = "CLOSING";
    public static final String COMPLETED = "COMPLETED";
    public static final String CLOSED = "CLOSED";
    public static final String ARCHIVED = "ARCHIVED";
    public static final String SUSPENDED = "SUSPENDED";
    public static final String PENDING_ACCEPTANCE = "PENDING_ACCEPTANCE";
    public static final String TERMINATED = "TERMINATED";
    public static final String HISTORICAL_DRAFT = "HISTORICAL_DRAFT";

    /**
     * 在研业务可读状态（里程碑列表等），与历史 {@code IN_RESEARCH_BUSINESS_READ_STATUSES} 口径一致。
     */
    public static final Set<String> IN_RESEARCH_BUSINESS_READ = Set.of(
        PREPARING, APPROVING, CHANGING, IN_PROGRESS, CLOSING, COMPLETED, CLOSED, ARCHIVED,
        SUSPENDED, PENDING_ACCEPTANCE, TERMINATED);

    /** 已完结/结题/归档/终止：禁止申报与在研业务写入 */
    public static final Set<String> TERMINAL_FOR_BUSINESS_WRITE = Set.of(
        COMPLETED, CLOSED, ARCHIVED, TERMINATED);

    private RpmProjectStatus() {
    }

    public static boolean is(String raw, String expected) {
        return expected != null && expected.equals(raw);
    }

    public static boolean isKnown(String raw) {
        return StringUtils.isNotBlank(raw) && (IN_RESEARCH_BUSINESS_READ.contains(raw) || HISTORICAL_DRAFT.equals(raw));
    }

    public static boolean isTerminalForBusinessWrite(String raw) {
        return raw != null && TERMINAL_FOR_BUSINESS_WRITE.contains(raw);
    }

    public static boolean allowsInResearchBusinessRead(String raw) {
        return raw != null && IN_RESEARCH_BUSINESS_READ.contains(raw);
    }
}
