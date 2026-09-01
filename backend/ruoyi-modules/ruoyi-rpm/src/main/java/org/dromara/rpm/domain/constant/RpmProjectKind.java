package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

/**
 * 项目赛道：标准 A/B/C 与开放/合作互斥。
 */
public final class RpmProjectKind {

    public static final String STANDARD = "STANDARD";
    public static final String OPEN_TOPIC = "OPEN_TOPIC";
    public static final String COOP_RD = "COOP_RD";

    private RpmProjectKind() {
    }

    public static String normalize(String kind) {
        if (StringUtils.isBlank(kind)) {
            return STANDARD;
        }
        return kind.trim().toUpperCase();
    }

    public static boolean isStandard(String kind) {
        return STANDARD.equals(normalize(kind));
    }

    public static boolean isSpecial(String kind) {
        String k = normalize(kind);
        return OPEN_TOPIC.equals(k) || COOP_RD.equals(k);
    }

    public static boolean isKnown(String kind) {
        String k = normalize(kind);
        return STANDARD.equals(k) || OPEN_TOPIC.equals(k) || COOP_RD.equals(k);
    }
}
