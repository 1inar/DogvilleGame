package dogville.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTest {
    @Test
    void everyRoleHasExactlyOnePassAction() {
        for (Role r : Role.values()) {
            int passes = 0;
            for (Action a : Action.forRole(r)) {
                assertEquals(r, a.role);
                if (a.isPass()) passes++;
            }
            assertEquals(1, passes, r.name());
            assertTrue(Action.passFor(r).isPass());
        }
    }

    @Test
    void actionsParseByName() {
        for (Action a : Action.values()) assertEquals(a, Action.parse(a.name()));
        assertEquals(null, Action.parse("NOPE"));
    }

    @Test
    void passIsAvailableEverywhere() {
        for (Role r : Role.values()) assertTrue(Action.passFor(r).isAvailable(0, 0, 500, 300));
    }

    @Test
    void everyRoleCanChooseSeveralActions() {
        for (Role r : Role.values()) {
            assertNotNull(Action.forRole(r));
            assertTrue(Action.forRole(r).size() >= 4, r.name());
        }
    }
}