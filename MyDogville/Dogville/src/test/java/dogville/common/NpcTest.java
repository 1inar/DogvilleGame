package dogville.common;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcTest {
    @Test
    void thereAreFiveResidentsWithUniqueIdsAndPlaces() {
        assertEquals(5, Npc.ALL.length);
        Set<Integer> ids = new HashSet<>();
        Set<String> spots = new HashSet<>();
        for (Npc n : Npc.ALL) {
            assertTrue(ids.add(n.id), n.name);
            assertTrue(spots.add(n.tx + ":" + n.ty), n.name);
            assertEquals(n.id, java.util.Arrays.asList(Npc.ALL).indexOf(n));
        }
    }

    @Test
    void everyResidentAlwaysHasSomethingToSay() {
        for (Npc n : Npc.ALL)
            for (int chapter = -1; chapter <= 10; chapter++)
                for (int cruelty : new int[]{0, 30, Npc.HARSH_FROM - 1, Npc.HARSH_FROM, 100}) {
                    String line = n.line(chapter, cruelty);
                    assertNotNull(line);
                    assertFalse(line.trim().isEmpty(), n.name + " " + chapter + " " + cruelty);
                }
    }

    @Test
    void crueltyChangesTheTone() {
        for (Npc n : Npc.ALL)
            assertFalse(n.line(3, 0).equals(n.line(3, Npc.HARSH_FROM)), n.name);
    }

    @Test
    void storyProgressChangesWhatTheySay() {
        for (Npc n : Npc.ALL) assertFalse(n.line(0, 0).equals(n.line(9, 0)), n.name);
    }

    @Test
    void residentsStandOnTheMap() {
        for (Npc n : Npc.ALL) {
            assertTrue(n.tx >= 0 && n.tx < Town.COLS, n.name);
            assertTrue(n.ty >= 0 && n.ty < Town.ROWS, n.name);
        }
    }
}