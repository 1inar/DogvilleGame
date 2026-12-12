package dogville.common;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TownTest {
    @Test
    void spawnPointsAreWalkable() {
        for (Role r : Role.values()) {
            Pose p = Town.spawn(r);
            assertTrue(Town.canStand(p.x, p.y), r.name());
        }
    }

    @Test
    void residentsBlockTheirTiles() {
        for (Npc n : Npc.ALL) {
            assertEquals(Town.Tile.NPC, Town.tile(n.tx, n.ty), n.name);
            assertFalse(Town.canStand(n.tx * Town.TILE + 8, n.ty * Town.TILE + 8), n.name);
        }
    }

    @Test
    void randomWalkNeverLeavesWalkableGround() {
        Random rnd = new Random(42);
        Pose p = Town.spawn(Role.GRACE);
        double x = p.x, y = p.y;
        for (int i = 0; i < 5000; i++) {
            int dx = rnd.nextInt(3) - 1, dy = rnd.nextInt(3) - 1;
            double[] n = Town.step(x, y, dx, dy, 0.05);
            assertTrue(Town.canStand(n[0], n[1]));
            assertTrue(Math.hypot(n[0] - x, n[1] - y) <= Town.SPEED * 0.05 + 1e-6);
            x = n[0];
            y = n[1];
        }
    }

    @Test
    void standingStillDoesNotMove() {
        Pose p = Town.spawn(Role.TOM);
        double[] n = Town.step(p.x, p.y, 0, 0, 0.1);
        assertEquals(p.x, n[0], 1e-9);
        assertEquals(p.y, n[1], 1e-9);
    }

    @Test
    void doorsAreNearTheirPlaces() {
        for (Town.Place pl : Town.PLACES) assertEquals(pl.id, Town.nearPlace(pl.px(), pl.py()), pl.name);
    }
}