package dogville.client.art;

import dogville.common.Look;
import dogville.common.Npc;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class Art {
    public static final int T = Town.TILE;
    public static final int CHAR_W = CharacterArt.CHAR_W;
    public static final int CHAR_H = CharacterArt.CHAR_H;

    private static final BufferedImage[] BUILDINGS = new BufferedImage[Town.PLACES.length];
    private static final BufferedImage[][][] CHARACTERS =
            new BufferedImage[Role.values().length][Pose.Facing.values().length][4];
    private static final BufferedImage[][] NPC_SPRITES = new BufferedImage[Npc.ALL.length][Pose.Facing.values().length];
    private static final BufferedImage[] ROLE_PORTRAITS = new BufferedImage[Role.values().length];
    private static final BufferedImage[] NPC_PORTRAITS = new BufferedImage[Npc.ALL.length];

    static {
        for (Town.Place p : Town.PLACES) {
            if (p.kind == Town.Kind.BUILDING || p.kind == Town.Kind.CAVE) {
                BUILDINGS[p.id] = BuildingArt.building(p);
            }
        }
        for (Role r : Role.values()) {
            for (Pose.Facing f : Pose.Facing.values()) {
                for (int frame = 0; frame < 4; frame++) {
                    CHARACTERS[r.ordinal()][f.ordinal()][frame] =
                            CharacterArt.character(CharacterArt.lookOf(r), f, frame);
                }
            }
        }
        for (Role r : Role.values()) {
            ROLE_PORTRAITS[r.ordinal()] = CharacterArt.portrait(CharacterArt.lookOf(r));
        }
        for (Npc n : Npc.ALL) {
            NPC_PORTRAITS[n.id] = CharacterArt.portrait(n.look);
            for (Pose.Facing f : Pose.Facing.values()) {
                NPC_SPRITES[n.id][f.ordinal()] = CharacterArt.character(n.look, f, 0);
            }
        }
    }

    private Art() {
    }

    public static BufferedImage grass(int v) {
        return TileArt.grass(v);
    }

    public static BufferedImage path(int v) {
        return TileArt.path(v);
    }

    public static BufferedImage water(int f) {
        return TileArt.water(f);
    }

    public static BufferedImage tree(int v) {
        return TileArt.tree(v);
    }

    public static BufferedImage appleTree() {
        return TileArt.appleTree();
    }

    public static BufferedImage bush() {
        return TileArt.bush();
    }

    public static BufferedImage fenceH() {
        return TileArt.fenceH();
    }

    public static BufferedImage fenceV() {
        return TileArt.fenceV();
    }

    public static BufferedImage fencePost() {
        return TileArt.fencePost();
    }

    public static BufferedImage gate() {
        return TileArt.gate();
    }

    public static BufferedImage building(int placeId) {
        return BUILDINGS[placeId];
    }

    public static BufferedImage character(Role role, Pose.Facing facing, int frame) {
        return CHARACTERS[role.ordinal()][facing.ordinal()][frame];
    }

    public static Look lookOf(Role role) {
        return CharacterArt.lookOf(role);
    }

    public static BufferedImage portrait(Role role) {
        return ROLE_PORTRAITS[role.ordinal()];
    }

    public static BufferedImage portrait(Npc npc) {
        return NPC_PORTRAITS[npc.id];
    }

    public static BufferedImage npcSprite(Npc npc, Pose.Facing facing) {
        return NPC_SPRITES[npc.id][facing.ordinal()];
    }

    public static void panel(Graphics2D g, int x, int y, int w, int h, int s) {
        ArtSupport.fill(g, Palette.WOOD_DARK, x, y, w, h);
        ArtSupport.fill(g, Palette.WOOD_MID, x + s, y + s, w - 2 * s, h - 2 * s);
        ArtSupport.fill(g, Palette.WOOD_LIGHT, x + 2 * s, y + 2 * s, w - 4 * s, h - 4 * s);
        ArtSupport.fill(g, Palette.WOOD_MID, x + 3 * s, y + 3 * s, w - 6 * s, h - 6 * s);
        ArtSupport.fill(g, Palette.PAPER, x + 4 * s, y + 4 * s, w - 8 * s, h - 8 * s);
        ArtSupport.fill(g, Palette.WOOD_DARK, x + 2 * s, y + 2 * s, s, s);
        ArtSupport.fill(g, Palette.WOOD_DARK, x + w - 3 * s, y + 2 * s, s, s);
        ArtSupport.fill(g, Palette.WOOD_DARK, x + 2 * s, y + h - 3 * s, s, s);
        ArtSupport.fill(g, Palette.WOOD_DARK, x + w - 3 * s, y + h - 3 * s, s, s);
    }
}