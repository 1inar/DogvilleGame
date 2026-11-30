package dogville.common;

public final class Town {
    public static final int W = 1000;
    public static final int H = 600;

    public static final int MINE = 0;
    public static final int TOM = 1;
    public static final int MISSION = 2;
    public static final int STORE = 3;
    public static final int ORCHARD = 4;
    public static final int BUSHES = 5;

    public static final class House {
        public final int id;
        public final String name;
        public final int x, y, w, h;

        House(int id, String name, int x, int y, int w, int h) {
            this.id = id;
            this.name = name;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public double cx() {
            return x + w / 2.0;
        }

        public double cy() {
            return y + h / 2.0;
        }
    }

    public static final House[] HOUSES = {
            new House(MINE, "Шахта", 50, 60, 150, 95),
            new House(TOM, "Дом Тома", 250, 60, 160, 105),
            new House(MISSION, "Миссия", 460, 60, 180, 115),
            new House(STORE, "Лавка", 690, 60, 160, 105),
            new House(ORCHARD, "Сад Чака", 50, 390, 260, 150),
            new House(BUSHES, "Крыжовник", 380, 410, 170, 110)
    };

    public static final int STREET_Y = 235;
    public static final int STREET_H = 120;

    private Town() {
    }

    public static boolean isValid(int id) {
        return id >= 0 && id < HOUSES.length;
    }

    public static House house(int id) {
        return HOUSES[id];
    }

    public static int houseAt(double x, double y) {
        for (House h : HOUSES) {
            if (x >= h.x && x <= h.x + h.w && y >= h.y && y <= h.y + h.h) {
                return h.id;
            }
        }
        return -1;
    }
}