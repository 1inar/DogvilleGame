package dogville.client.art;

import dogville.common.Look;
import dogville.common.Pose;
import dogville.common.Role;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static dogville.client.art.Palette.*;

final class CharacterArt {
    static final int CHAR_W = 16;
    static final int CHAR_H = 24;

    private CharacterArt() {
    }

    static Look lookOf(Role role) {
        switch (role) {
            case GRACE:
                return new Look(role.hair, role.color, SKIN).skirt().longHair();
            case TOM:
                return new Look(role.hair, role.color, new Color(0x4A5A7A));
            default:
                return new Look(role.hair, role.color, new Color(0x4A5A7A)).cap(0x8B5A2B);
        }
    }

    static BufferedImage character(Look look, Pose.Facing f, int frame) {
        BufferedImage im = ArtSupport.image(CHAR_W, CHAR_H);
        Graphics2D g = im.createGraphics();
        Color skin = look.skin;
        Color skinDark = look.skin.darker();
        Color hair = look.hair;
        Color shirt = look.shirt;
        Color shirtDark = shirt.darker();
        Color pants = look.pants;
        Color shoes = new Color(0x4A3224);
        Color rim = new Color(0x5B4A3A);
        boolean side = f == Pose.Facing.LEFT || f == Pose.Facing.RIGHT;
        int legA = frame == 1 ? -1 : 0;
        int legB = frame == 3 ? -1 : 0;
        int arm = frame == 1 ? 1 : frame == 3 ? -1 : 0;

        if (!side) {
            ArtSupport.fill(g, pants, 5, 17, 3, 4 + legA);
            ArtSupport.fill(g, shoes, 5, 21 + legA, 3, 2);
            ArtSupport.fill(g, pants, 8, 17, 3, 4 + legB);
            ArtSupport.fill(g, shoes, 8, 21 + legB, 3, 2);
        } else {
            int s = frame == 1 ? 1 : frame == 3 ? -1 : 0;
            int shift = f == Pose.Facing.LEFT ? -1 : 0;
            ArtSupport.fill(g, pants, 6 - s, 17, 3, 4);
            ArtSupport.fill(g, shoes, 6 - s + shift, 21, 4, 2);
            ArtSupport.fill(g, pants, 7 + s, 17, 3, 4);
            ArtSupport.fill(g, shoes, 7 + s + shift, 21, 4, 2);
        }

        if (!side) {
            ArtSupport.fill(g, shirt, 4, 10, 8, 7);
            ArtSupport.fill(g, shirtDark, 4, 15, 8, 2);
            if (look.skirt) {
                ArtSupport.fill(g, shirt, 3, 14, 10, 4);
                ArtSupport.fill(g, shirtDark, 3, 17, 10, 1);
            }
            ArtSupport.fill(g, shirtDark, 2, 11 + arm, 2, 5);
            ArtSupport.fill(g, skin, 2, 16 + arm, 2, 1);
            ArtSupport.fill(g, shirtDark, 12, 11 - arm, 2, 5);
            ArtSupport.fill(g, skin, 12, 16 - arm, 2, 1);
        } else {
            ArtSupport.fill(g, shirt, 5, 10, 6, 7);
            ArtSupport.fill(g, shirtDark, 5, 15, 6, 2);
            if (look.skirt) {
                ArtSupport.fill(g, shirt, 4, 14, 8, 4);
                ArtSupport.fill(g, shirtDark, 4, 17, 8, 1);
            }
            ArtSupport.fill(g, shirtDark, 7, 11 + arm, 3, 5);
            ArtSupport.fill(g, skin, 7, 16 + arm, 3, 1);
        }

        ArtSupport.fill(g, skin, 4, 2, 8, 8);
        switch (f) {
            case DOWN:
                ArtSupport.fill(g, hair, 4, 2, 8, 3);
                ArtSupport.fill(g, hair, 4, 5, 1, 2);
                ArtSupport.fill(g, hair, 11, 5, 1, 2);
                ArtSupport.fill(g, INK, 6, 6, 1, 2);
                ArtSupport.fill(g, INK, 9, 6, 1, 2);
                ArtSupport.fill(g, new Color(0xC0766B), 7, 8, 2, 1);
                break;
            case UP:
                ArtSupport.fill(g, hair, 4, 2, 8, 7);
                break;
            case LEFT:
                ArtSupport.fill(g, hair, 4, 2, 8, 3);
                ArtSupport.fill(g, hair, 7, 5, 5, 4);
                ArtSupport.fill(g, INK, 5, 6, 1, 2);
                ArtSupport.fill(g, skinDark, 4, 8, 1, 1);
                break;
            default:
                ArtSupport.fill(g, hair, 4, 2, 8, 3);
                ArtSupport.fill(g, hair, 4, 5, 5, 4);
                ArtSupport.fill(g, INK, 10, 6, 1, 2);
                ArtSupport.fill(g, skinDark, 11, 8, 1, 1);
        }

        if (look.longHair) {
            switch (f) {
                case DOWN:
                    ArtSupport.fill(g, hair, 3, 4, 1, 8);
                    ArtSupport.fill(g, hair, 12, 4, 1, 8);
                    break;
                case UP:
                    ArtSupport.fill(g, hair, 3, 4, 10, 9);
                    break;
                case LEFT:
                    ArtSupport.fill(g, hair, 8, 9, 4, 4);
                    break;
                default:
                    ArtSupport.fill(g, hair, 4, 9, 4, 4);
            }
        }

        if (look.cap != null) {
            Color brim = look.cap.darker();
            ArtSupport.fill(g, look.cap, 4, 1, 8, 3);
            switch (f) {
                case DOWN:
                    ArtSupport.fill(g, brim, 4, 4, 8, 1);
                    break;
                case LEFT:
                    ArtSupport.fill(g, brim, 2, 4, 5, 1);
                    break;
                case RIGHT:
                    ArtSupport.fill(g, brim, 9, 4, 5, 1);
                    break;
                default:
                    break;
            }
        }

        if (look.glasses || look.darkGlasses) {
            switch (f) {
                case DOWN:
                    if (look.darkGlasses) {
                        ArtSupport.fill(g, INK, 5, 6, 6, 2);
                    } else {
                        for (int x : new int[]{5, 8}) {
                            ArtSupport.fill(g, rim, x, 5, 3, 1);
                            ArtSupport.fill(g, rim, x, 8, 3, 1);
                            ArtSupport.fill(g, rim, x, 6, 1, 2);
                            ArtSupport.fill(g, rim, x + 2, 6, 1, 2);
                        }
                    }
                    break;
                case LEFT:
                    if (look.darkGlasses) {
                        ArtSupport.fill(g, INK, 4, 6, 3, 2);
                        ArtSupport.fill(g, INK, 7, 6, 3, 1);
                    } else {
                        ArtSupport.fill(g, rim, 4, 5, 3, 1);
                        ArtSupport.fill(g, rim, 4, 8, 3, 1);
                        ArtSupport.fill(g, rim, 4, 6, 1, 2);
                        ArtSupport.fill(g, rim, 6, 6, 1, 2);
                        ArtSupport.fill(g, rim, 7, 6, 3, 1);
                    }
                    break;
                case RIGHT:
                    if (look.darkGlasses) {
                        ArtSupport.fill(g, INK, 9, 6, 3, 2);
                        ArtSupport.fill(g, INK, 6, 6, 3, 1);
                    } else {
                        ArtSupport.fill(g, rim, 9, 5, 3, 1);
                        ArtSupport.fill(g, rim, 9, 8, 3, 1);
                        ArtSupport.fill(g, rim, 9, 6, 1, 2);
                        ArtSupport.fill(g, rim, 11, 6, 1, 2);
                        ArtSupport.fill(g, rim, 6, 6, 3, 1);
                    }
                    break;
                default:
                    break;
            }
        }

        if (look.mustache) {
            switch (f) {
                case DOWN:
                    ArtSupport.fill(g, hair, 6, 8, 4, 1);
                    break;
                case LEFT:
                    ArtSupport.fill(g, hair, 4, 8, 2, 1);
                    break;
                case RIGHT:
                    ArtSupport.fill(g, hair, 10, 8, 2, 1);
                    break;
                default:
                    break;
            }
        }
        g.dispose();
        ArtSupport.outline(im, OUTLINE);
        return im;
    }

    static BufferedImage portrait(Look look) {
        BufferedImage im = ArtSupport.image(32, 32);
        Graphics2D g = im.createGraphics();
        Color skin = look.skin;
        Color skinDark = look.skin.darker();
        Color hair = look.hair;

        ArtSupport.fill(g, new Color(0xD9C48F), 0, 0, 32, 32);
        ArtSupport.fill(g, new Color(0xE6D3A1), 0, 0, 32, 20);
        ArtSupport.fill(g, new Color(0xEFE0B4), 0, 0, 32, 9);

        if (look.longHair) {
            g.setColor(hair);
            g.fillOval(5, 4, 22, 24);
            ArtSupport.fill(g, hair, 6, 14, 20, 14);
        }

        g.setColor(look.shirt);
        g.fillOval(1, 25, 30, 18);
        ArtSupport.fill(g, look.shirt.darker(), 11, 25, 10, 2);
        ArtSupport.fill(g, skinDark, 13, 20, 6, 7);
        ArtSupport.fill(g, skin, 13, 20, 6, 5);

        g.setColor(skin);
        g.fillOval(8, 5, 16, 19);
        ArtSupport.fill(g, skin, 7, 14, 2, 4);
        ArtSupport.fill(g, skin, 23, 14, 2, 4);
        ArtSupport.fill(g, skinDark, 7, 15, 1, 2);
        ArtSupport.fill(g, skinDark, 24, 15, 1, 2);

        g.setColor(hair);
        g.fillArc(7, 3, 18, 16, 0, 180);
        ArtSupport.fill(g, hair, 7, 10, 2, 6);
        ArtSupport.fill(g, hair, 23, 10, 2, 6);
        ArtSupport.fill(g, hair, 9, 9, 14, 2);

        if (look.cap != null) {
            ArtSupport.fill(g, look.cap, 7, 4, 18, 6);
            ArtSupport.fill(g, look.cap.brighter(), 9, 4, 6, 1);
            ArtSupport.fill(g, look.cap.darker(), 5, 10, 22, 2);
        }

        Color eyeWhite = new Color(0xFBF7EC);
        ArtSupport.fill(g, eyeWhite, 11, 14, 4, 3);
        ArtSupport.fill(g, eyeWhite, 17, 14, 4, 3);
        ArtSupport.fill(g, INK, 12, 14, 2, 3);
        ArtSupport.fill(g, INK, 18, 14, 2, 3);
        ArtSupport.fill(g, eyeWhite, 12, 14, 1, 1);
        ArtSupport.fill(g, eyeWhite, 18, 14, 1, 1);

        Color brow = hair.darker();
        ArtSupport.fill(g, brow, 11, 12, 4, 1);
        ArtSupport.fill(g, brow, 17, 12, 4, 1);
        ArtSupport.fill(g, skinDark, 15, 17, 2, 2);
        ArtSupport.fill(g, new Color(0xE9A58C), 10, 18, 2, 1);
        ArtSupport.fill(g, new Color(0xE9A58C), 20, 18, 2, 1);
        ArtSupport.fill(g, new Color(0xB5524A), 14, 21, 4, 1);
        ArtSupport.fill(g, new Color(0xC9736A), 15, 22, 2, 1);

        if (look.glasses) {
            Color rim = new Color(0x5B4A3A);
            for (int x : new int[]{10, 16}) {
                ArtSupport.fill(g, rim, x, 13, 6, 1);
                ArtSupport.fill(g, rim, x, 17, 6, 1);
                ArtSupport.fill(g, rim, x, 14, 1, 3);
                ArtSupport.fill(g, rim, x + 5, 14, 1, 3);
            }
            ArtSupport.fill(g, rim, 15, 14, 2, 1);
        }

        if (look.darkGlasses) {
            ArtSupport.fill(g, INK, 10, 13, 12, 4);
            ArtSupport.fill(g, new Color(0x5E6B78), 11, 14, 2, 1);
            ArtSupport.fill(g, new Color(0x5E6B78), 17, 14, 2, 1);
        }

        if (look.mustache) {
            ArtSupport.fill(g, hair, 12, 19, 8, 2);
            ArtSupport.fill(g, hair.darker(), 12, 20, 8, 1);
        }

        ArtSupport.fill(g, OUTLINE, 0, 0, 32, 1);
        ArtSupport.fill(g, OUTLINE, 0, 31, 32, 1);
        ArtSupport.fill(g, OUTLINE, 0, 0, 1, 32);
        ArtSupport.fill(g, OUTLINE, 31, 0, 1, 32);

        g.dispose();
        return im;
    }
}