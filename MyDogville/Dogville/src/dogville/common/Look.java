package dogville.common;

import java.awt.Color;

public final class Look {
    public final Color hair;
    public final Color shirt;
    public final Color pants;
    public Color skin = new Color(0xF2C9A0);
    public Color cap;
    public boolean skirt;
    public boolean longHair;
    public boolean glasses;
    public boolean darkGlasses;
    public boolean mustache;

    public Look(Color hair, Color shirt, Color pants) {
        this.hair = hair;
        this.shirt = shirt;
        this.pants = pants;
    }

    public Look(int hair, int shirt, int pants) {
        this(new Color(hair), new Color(shirt), new Color(pants));
    }

    public Look skin(int rgb) { skin = new Color(rgb); return this; }
    public Look cap(int rgb) { cap = new Color(rgb); return this; }
    public Look skirt() { skirt = true; return this; }
    public Look longHair() { longHair = true; return this; }
    public Look glasses() { glasses = true; return this; }
    public Look darkGlasses() { darkGlasses = true; return this; }
    public Look mustache() { mustache = true; return this; }
}