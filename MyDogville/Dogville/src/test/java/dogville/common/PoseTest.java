package dogville.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoseTest {
    @Test
    void encodeAndParseRoundTrip() {
        Pose p = new Pose(123.4, 56.7, Pose.Facing.LEFT, true);
        Pose q = Pose.parse(p.encode());
        assertNotNull(q);
        assertEquals(123.4, q.x, 0.05);
        assertEquals(56.7, q.y, 0.05);
        assertEquals(Pose.Facing.LEFT, q.facing);
        assertTrue(q.moving);
    }

    @Test
    void brokenInputIsRejected() {
        String[] bad = {null, "", "1,2", "a,b,0,0", "1,2,9,0", "1,2,-1,0", "1,2,3,4,5"};
        for (String s : bad) assertNull(Pose.parse(s), String.valueOf(s));
    }

    @Test
    void facingFollowsTheStrongerAxis() {
        assertEquals(Pose.Facing.LEFT, Pose.Facing.of(-1, 0, Pose.Facing.DOWN));
        assertEquals(Pose.Facing.RIGHT, Pose.Facing.of(1, 0, Pose.Facing.DOWN));
        assertEquals(Pose.Facing.UP, Pose.Facing.of(0, -1, Pose.Facing.DOWN));
        assertEquals(Pose.Facing.DOWN, Pose.Facing.of(0, 1, Pose.Facing.UP));
        assertEquals(Pose.Facing.DOWN, Pose.Facing.of(-1, 2, Pose.Facing.UP));
    }

    @Test
    void facingKeepsOldValueWhenStanding() {
        assertEquals(Pose.Facing.UP, Pose.Facing.of(0, 0, Pose.Facing.UP));
    }

    @Test
    void tinyShiftsAreNotConsideredChanges() {
        Pose a = new Pose(10.01, 20.01, Pose.Facing.DOWN, false);
        Pose b = new Pose(10.02, 20.02, Pose.Facing.DOWN, false);
        assertEquals(a, b);
        assertFalse(a.equals(new Pose(10.5, 20.0, Pose.Facing.DOWN, false)));
    }
}