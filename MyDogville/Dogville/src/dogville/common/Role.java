package dogville.common;

import java.awt.Color;

public enum Role {
    GRACE("Грейс", new Color(0xF2E6C9)),
    TOM("Том", new Color(0x7FB3D5)),
    CHUCK("Чак", new Color(0xD98880));

    public final String title;
    public final Color color;

    Role(String title, Color color) {
        this.title = title;
        this.color = color;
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