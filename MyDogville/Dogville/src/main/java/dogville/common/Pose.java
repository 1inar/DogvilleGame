package dogville.common;

import java.util.Locale;

public final class Pose {
    public enum Facing {
        DOWN, LEFT, RIGHT, UP;

        public static Facing of(double dx, double dy, Facing fallback) {
            if (dx == 0 && dy == 0) {
                return fallback;
            }
            if (Math.abs(dx) > Math.abs(dy)) {
                return dx < 0 ? LEFT : RIGHT;
            }
            return dy < 0 ? UP : DOWN;
        }
    }

    public final double x;
    public final double y;
    public final Facing facing;
    public final boolean moving;

    public Pose(double x, double y, Facing facing, boolean moving) {
        this.x = x;
        this.y = y;
        this.facing = facing;
        this.moving = moving;
    }

    public String encode() {
        return String.format(Locale.ROOT, "%.1f,%.1f,%d,%d", x, y, facing.ordinal(), moving ? 1 : 0);
    }

    public static Pose parse(String s) {
        if (s == null) {
            return null;
        }
        String[] parts = s.split(",");
        if (parts.length != 4) {
            return null;
        }
        try {
            int f = Integer.parseInt(parts[2]);
            if (f < 0 || f >= Facing.values().length) {
                return null;
            }
            double x = Double.parseDouble(parts[0]);
            double y = Double.parseDouble(parts[1]);
            Facing facing = Facing.values()[f];
            boolean moving = parts[3].equals("1");
            return new Pose(x, y, facing, moving);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Pose && encode().equals(((Pose) o).encode());
    }

    @Override
    public int hashCode() {
        return encode().hashCode();
    }
}