package org.dromara.rpm.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("dev")
class RpmWorkflowBusinessKeysTest {

    @Test
    void composeAndParse_plainAndComposite() {
        assertEquals("42:rpm_project_pre_apply", RpmWorkflowBusinessKeys.compose(42L, "rpm_project_pre_apply"));
        assertEquals("42:rpm_project_approval:3", RpmWorkflowBusinessKeys.compose(42L, "rpm_project_approval", 3));
        assertEquals(42L, RpmWorkflowBusinessKeys.parseEntityId("42"));
        assertEquals(42L, RpmWorkflowBusinessKeys.parseEntityId("42:rpm_project_approval:3"));
        assertNull(RpmWorkflowBusinessKeys.parseEntityIdOrNull("not-a-number"));
        assertNull(RpmWorkflowBusinessKeys.parseEntityIdOrNull(" "));
    }
}
