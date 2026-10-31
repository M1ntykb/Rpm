package org.dromara.workflow.common;

import org.dromara.workflow.common.constant.FlowConstant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTTP 客户端不得传入流程引擎内部绕过标志。
 */
@Tag("dev")
class FlowInternalBypassFlagsTest {

    @Test
    void strip_removesIgnoreFamilyKeys() {
        Map<String, Object> vars = new HashMap<>();
        vars.put(FlowConstant.VAR_IGNORE, true);
        vars.put(FlowConstant.VAR_IGNORE_DEPUTE, true);
        vars.put(FlowConstant.VAR_IGNORE_COOPERATE, "true");
        vars.put("businessId", "biz-1");

        FlowInternalBypassFlags.strip(vars);

        assertFalse(vars.containsKey(FlowConstant.VAR_IGNORE));
        assertFalse(vars.containsKey(FlowConstant.VAR_IGNORE_DEPUTE));
        assertFalse(vars.containsKey(FlowConstant.VAR_IGNORE_COOPERATE));
        assertEquals("biz-1", vars.get("businessId"));
    }

    @Test
    void strip_nullSafe() {
        assertNull(FlowInternalBypassFlags.strip(null));
    }

    @Test
    void isProtectedKey_matchesInternalFlagsOnly() {
        assertTrue(FlowInternalBypassFlags.isProtectedKey(FlowConstant.VAR_IGNORE));
        assertTrue(FlowInternalBypassFlags.isProtectedKey(FlowConstant.VAR_IGNORE_DEPUTE));
        assertTrue(FlowInternalBypassFlags.isProtectedKey(FlowConstant.VAR_IGNORE_COOPERATE));
        assertFalse(FlowInternalBypassFlags.isProtectedKey("businessId"));
        assertFalse(FlowInternalBypassFlags.isProtectedKey(null));
    }
}
