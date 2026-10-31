package org.dromara.workflow.common;

import org.dromara.workflow.common.constant.FlowConstant;

import java.util.Map;

/**
 * 流程引擎内部绕过标志（ignore / ignoreDepute / ignoreCooperate）。
 * <p>
 * HTTP 办理入口必须剥离客户端传入的这些标志；服务端可信调用（如起流自动越过 submit）
 * 仍可通过 variables 携带 ignore 直接调用 {@code FlwTaskServiceImpl#completeTask}。
 * </p>
 */
public final class FlowInternalBypassFlags {

    private FlowInternalBypassFlags() {
    }

    /**
     * 从流程变量中移除内部绕过标志。对 null map 安全。
     *
     * @param variables 流程变量（通常来自 HTTP body）
     * @return 同一 map 引用，便于链式调用；variables 为 null 时返回 null
     */
    public static Map<String, Object> strip(Map<String, Object> variables) {
        if (variables == null) {
            return null;
        }
        variables.remove(FlowConstant.VAR_IGNORE);
        variables.remove(FlowConstant.VAR_IGNORE_DEPUTE);
        variables.remove(FlowConstant.VAR_IGNORE_COOPERATE);
        return variables;
    }

    /**
     * 是否为受保护的内部绕过标志键。
     */
    public static boolean isProtectedKey(String key) {
        if (key == null) {
            return false;
        }
        return FlowConstant.VAR_IGNORE.equals(key)
            || FlowConstant.VAR_IGNORE_DEPUTE.equals(key)
            || FlowConstant.VAR_IGNORE_COOPERATE.equals(key);
    }
}
