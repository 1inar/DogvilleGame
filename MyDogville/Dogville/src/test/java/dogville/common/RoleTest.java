package dogville.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTest {
    @Test
    void threePlayableRoles() {
        assertEquals(3, Role.values().length);
    }

    @Test
    void parseFindsEveryRoleByName() {
        for (Role r : Role.values()) assertEquals(r, Role.parse(r.name()));
    }

    @Test
    void parseRejectsUnknownValues() {
        assertNull(Role.parse(null));
        assertNull(Role.parse(""));
        assertNull(Role.parse("NOBODY"));
    }

    @Test
    void everyRoleHasATitle() {
        for (Role r : Role.values()) assertTrue(r.title.length() > 0, r.name());
    }
}