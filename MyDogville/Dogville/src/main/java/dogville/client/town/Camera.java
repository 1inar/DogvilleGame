package dogville.client.town;

import dogville.common.Town;

public final class Camera {
    public int zoom = 2;
    public int x;
    public int y;
    public double viewW;
    public double viewH;

    public void update(int width, int height, double[] focus, double animTimeIgnored) {
        zoom = Math.max(2, Math.min(width / (20 * Town.TILE), height / (11 * Town.TILE)));
        viewW = width / (double) zoom;
        viewH = height / (double) zoom;

        double cx = focus != null ? focus[0] : Town.WIDTH / 2.0;
        double cy = focus != null ? focus[1] : Town.HEIGHT / 2.0;

        x = (int) Math.round(viewW >= Town.WIDTH
                ? (Town.WIDTH - viewW) / 2
                : clamp(cx - viewW / 2, 0, Town.WIDTH - viewW));
        y = (int) Math.round(viewH >= Town.HEIGHT
                ? (Town.HEIGHT - viewH) / 2
                : clamp(cy - viewH / 2, 0, Town.HEIGHT - viewH));
    }

    public int toScreenX(double wx) {
        return (int) ((wx - x) * zoom);
    }

    public int toScreenY(double wy) {
        return (int) ((wy - y) * zoom);
    }

    public double toWorldX(int sx) {
        return sx / (double) zoom + x;
    }

    public double toWorldY(int sy) {
        return sy / (double) zoom + y;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}