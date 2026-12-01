package dogville.common;

import java.awt.Color;

public enum Role {
    GRACE("Грейс", new Color(0xF2E6C9), new Color(0xD9A441)),
    TOM("Том", new Color(0x7FB3D5), new Color(0x4B3621)),
    CHUCK("Чак", new Color(0xD98880), new Color(0x2C1B10));

    public final String title;
    public final Color color;
    public final Color hair;

    Role(String title, Color color, Color hair) {
        this.title = title;
        this.color = color;
        this.hair = hair;
    }

    public static Role parse(String s) {
        if (s == null) {
            return null;
        }
        try {
            return valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}