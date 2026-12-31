package dev.proxydeniqa.gnomon.boss;

import java.util.List;
import net.minecraft.world.BossEvent.BossBarColor;

/** Everything that differs between bosses: size, stats and move set. */
public enum BossKind {
    IVA("iva", 0.9F, 2.4F, 260, 0.27, 2.2, false, BossBarColor.GREEN, 0x4A8E76, 0xFFAAC8),
    MARA("mara", 1.0F, 2.4F, 280, 0.20, 5.0, false, BossBarColor.PURPLE, 0x7A223A, 0x0E1A20),
    TIDAN("tidan", 1.1F, 2.6F, 300, 0.19, 5.0, false, BossBarColor.BLUE, 0x2C3A76, 0x6ED6F0),
    GORAN("goran", 1.4F, 2.9F, 200, 0.21, 2.6, false, BossBarColor.YELLOW, 0x70422A, 0xC4823A),
    COLOSSUS("colossus", 4.0F, 9.8F, 420, 0.15, 4.5, true, BossBarColor.YELLOW, 0xB07032, 0x46968A),
    SCORPION("scorpion", 4.0F, 3.4F, 240, 0.22, 4.5, true, BossBarColor.YELLOW, 0xD6A052, 0x543028),
    DRAGON("dragon", 5.0F, 6.0F, 520, 0.24, 7.0, true, BossBarColor.RED, 0x342C4E, 0xFFAA46);

    public final String id;
    public final float width;
    public final float height;
    public final double health;
    public final double speed;
    /** Distance at which the boss stops walking towards its target. */
    public final double reach;
    public final boolean giant;
    public final BossBarColor bar;
    public final int eggBase;
    public final int eggSpots;

    BossKind(String id, float width, float height, double health, double speed, double reach, boolean giant, BossBarColor bar, int eggBase, int eggSpots) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.health = health;
        this.speed = speed;
        this.reach = reach;
        this.giant = giant;
        this.bar = bar;
        this.eggBase = eggBase;
        this.eggSpots = eggSpots;
    }

    public List<Attack> attacks() {
        return Attacks.of(this);
    }
}
