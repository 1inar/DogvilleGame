package dogville.client.town;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

public final class InputState {
    private final Set<Integer> held = new HashSet<>();

    public boolean press(int code) {
        return held.add(code);
    }

    public boolean release(int code) {
        return held.remove(code);
    }

    public void clear() {
        held.clear();
    }

    public boolean isHeld(int a, int b) {
        return held.contains(a) || held.contains(b);
    }

    public int dx() {
        int right = isHeld(KeyEvent.VK_D, KeyEvent.VK_RIGHT) ? 1 : 0;
        int left = isHeld(KeyEvent.VK_A, KeyEvent.VK_LEFT) ? 1 : 0;
        return right - left;
    }

    public int dy() {
        int down = isHeld(KeyEvent.VK_S, KeyEvent.VK_DOWN) ? 1 : 0;
        int up = isHeld(KeyEvent.VK_W, KeyEvent.VK_UP) ? 1 : 0;
        return down - up;
    }
}