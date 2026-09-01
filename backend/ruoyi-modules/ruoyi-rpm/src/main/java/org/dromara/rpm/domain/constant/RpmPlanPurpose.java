package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

/**
 * 申报计划用途。
 */
public final class RpmPlanPurpose {

    public static final String NEW_APPLY = "NEW_APPLY";
    public static final String UPGRADE = "UPGRADE";
    public static final String OPEN_TOPIC = "OPEN_TOPIC";
    public static final String COOP_RD = "COOP_RD";

    private RpmPlanPurpose() {
    }

    public static String normalize(String purpose) {
        if (StringUtils.isBlank(purpose)) {
            return NEW_APPLY;
        }
        return purpose.trim().toUpperCase();
    }

    public static boolean isKnown(String purpose) {
        String p = normalize(purpose);
        return NEW_APPLY.equals(p) || UPGRADE.equals(p) || OPEN_TOPIC.equals(p) || COOP_RD.equals(p);
    }
}
