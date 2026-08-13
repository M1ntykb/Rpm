package org.dromara.common.security.auth;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class TokenClientBindingTest {

    @Test
    void headerTokenMustMatchClientId() {
        assertTrue(TokenClientBinding.matchesRequest("web", "web", null, false));
        assertTrue(TokenClientBinding.matchesRequest("web", null, "web", false));
        assertFalse(TokenClientBinding.matchesRequest("web", "app", null, false));
        assertFalse(TokenClientBinding.matchesRequest("web", null, "app", false));
        assertFalse(TokenClientBinding.matchesRequest("web", null, null, false));
        assertFalse(TokenClientBinding.matchesRequest(null, "web", null, false));
    }

    @Test
    void cookieSessionMayOmitClientIdButExplicitMismatchIsRejected() {
        assertTrue(TokenClientBinding.matchesRequest("web", null, null, true));
        assertTrue(TokenClientBinding.matchesRequest("web", "", "", true));
        assertTrue(TokenClientBinding.matchesRequest("web", "web", null, true));
        assertFalse(TokenClientBinding.matchesRequest("web", "app", null, true));
        assertFalse(TokenClientBinding.matchesRequest("web", null, "app", true));
    }
}
