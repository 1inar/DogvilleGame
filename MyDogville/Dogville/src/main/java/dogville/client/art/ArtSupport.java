package dogville.client.art;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class ArtSupport {
    private ArtSupport() {
    }

    static BufferedImage image(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    static void fill(Graphics2D g, Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    static void outline(BufferedImage im, Color oc) {
        int w = im.getWidth();
        int h = im.getHeight();
        int[] src = new int[w * h];
        im.getRGB(0, 0, w, h, src, 0, w);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((src[y * w + x] >>> 24) != 0) {
                    continue;
                }
                boolean next = (x > 0 && (src[y * w + x - 1] >>> 24) != 0)
                        || (x < w - 1 && (src[y * w + x + 1] >>> 24) != 0)
                        || (y > 0 && (src[(y - 1) * w + x] >>> 24) != 0)
                        || (y < h - 1 && (src[(y + 1) * w + x] >>> 24) != 0);
                if (next) {
                    im.setRGB(x, y, oc.getRGB());
                }
            }
        }
    }
}