package org.dromara.workflow.common;

import org.dromara.common.core.utils.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 科研 9 条 Warm-Flow 的业务名称与短码，供列表类别、起流标题、路由图共用。
 */
public final class RpmFlowCatalog {

    public static final String CODE_PREFIX = "rpm_";
    public static final long ADMIN_ROLE_ID = 2003L;

    private static final Map<String, String> LABELS = new LinkedHashMap<>();
    private static final Map<String, String> SHORT_CODES = new LinkedHashMap<>();

    static {
        put("rpm_project_pre_apply", "预申报审批", "YSB");
        put("rpm_project_approval", "立项审批", "LX");
        put("rpm_project_status_request", "状态变更", "ZT");
        put("rpm_project_change", "字段变更", "BG");
        put("rpm_project_acceptance", "验收评审", "YS");
        put("rpm_collection_submit", "归集报批", "GJ");
        put("rpm_project_terminate", "项目终止", "ZZ");
        put("rpm_project_closure", "结题完结", "JT");
        put("rpm_project_upgrade", "升类申报", "SL");
    }

    private RpmFlowCatalog() {
    }

    private static void put(String flowCode, String label, String shortCode) {
        LABELS.put(flowCode, label);
        SHORT_CODES.put(flowCode, shortCode);
    }

    public static boolean isRpm(String flowCode) {
        return StringUtils.isNotBlank(flowCode) && flowCode.startsWith(CODE_PREFIX);
    }

    public static String label(String flowCode) {
        if (StringUtils.isBlank(flowCode)) {
            return "";
        }
        return LABELS.getOrDefault(flowCode, flowCode);
    }

    public static String shortCode(String flowCode) {
        if (StringUtils.isBlank(flowCode)) {
            return "KY";
        }
        return SHORT_CODES.getOrDefault(flowCode, "KY");
    }
}
