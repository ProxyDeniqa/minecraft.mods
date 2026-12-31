package dev.proxydeniqa.gnomon.boss;

import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Move sets. Hit frames match the animations made in tools/bosses. */
final class Attacks {
    private Attacks() {}

    static List<Attack> of(BossKind kind) {
        return switch (kind) {
            case IVA -> IVA;
            case MARA -> MARA;
            case TIDAN -> TIDAN;
            case GORAN -> GORAN;
            case COLOSSUS -> COLOSSUS;
            case SCORPION -> SCORPION;
            case DRAGON -> DRAGON;
        };
    }

    // ---- Iva: one stroke for every season
    private static final List<Attack> IVA = List.of(
            new Attack("spring", 26, 0, 11, 1, (b, t) -> {
                if (t < 9) b.faceTarget(20);
                if (t >= 9 && t <= 13) b.lunge(1.15);
                if (t == 11) {
                    b.slash("spring", 0, 1.35F);
                    b.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.8F);
                }
                if (t >= 10 && t <= 14) b.cone(4.2, 75, 9, 0.6);
                if (t > 8 && t < 18) b.dust(ParticleTypes.CHERRY_LEAVES, 6, 1.2);
            }),
            new Attack("summer", 34, 0, 7, 1, (b, t) -> {
                if (t < 12) b.faceTarget(15);
                if (t >= 13 && t <= 26 && t % 3 == 1) {
                    b.slash("summer", (t - 13) * 60, 1.5F);
                    b.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.2F);
                }
                if (t >= 13 && t <= 26) {
                    b.area(b.position(), 4.6, 8, 0.8);
                    b.dust(ParticleTypes.FLAME, 8, 2.6);
                    b.creep(0.14);
                }
            }),
            new Attack("autumn", 40, 3, 24, 1, (b, t) -> {
                b.faceTarget(12);
                if (t == 11 || t == 21 || t == 31) {
                    b.shootSlash("autumn", 0.75, 9);
                    if (b.phase() > 1) {
                        b.shootSlash("autumn", 0.75, 9, 24);
                        b.shootSlash("autumn", 0.75, 9, -24);
                    }
                    b.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.6F);
                }
            }),
            new Attack("winter", 46, 0, 18, 2, (b, t) -> {
                if (t < 20) b.faceTarget(12);
                if (t == 27) {
                    b.slash("winter", 0, 1.8F);
                    b.sound(SoundEvents.GLASS_BREAK, 2F, 0.6F);
                    for (int side = -1; side <= 1; side++) {
                        for (int i = 1; i <= 7; i++) b.spike("ice_spike", b.ahead(1.5 + i * 2.2, side * 28), 4 + i * 2, 30, 1.0F, 10, 1.7);
                    }
                }
                if (t > 27 && t < 40) b.effectNear(9, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            }));

    // ---- Mara: living ink
    private static final List<Attack> MARA = List.of(
            new Attack("lash", 32, 0, 6.5, 1, (b, t) -> {
                if (t < 10) b.faceTarget(14);
                if (t == 11) b.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.5F);
                if (t >= 12 && t <= 17) {
                    b.area(b.position(), 6.2, 9, 1.0);
                    b.dust(ParticleTypes.SQUID_INK, 6, 3.5);
                }
            }),
            new Attack("spear", 42, 0, 26, 1, (b, t) -> {
                int waves = b.phase() > 1 ? 4 : 2;
                if (t >= 14 && (t - 14) % 7 == 0 && (t - 14) / 7 < waves) {
                    for (Player p : b.victims(30)) b.spike("ink_spike", b.lead(p, 6), 13, 30, 1.15F, 10, 1.9);
                    b.sound(SoundEvents.SQUID_SQUIRT, 1.6F, 0.6F);
                }
            }),
            new Attack("rain", 60, 0, 30, 1, (b, t) -> {
                b.faceTarget(6);
                if (t >= 16 && t <= 46 && t % 3 == 0) {
                    double a = t * 0.9;
                    b.shoot("ink_orb", b.position().add(Math.cos(a) * 2, 4.4, Math.sin(a) * 2), b.spread(0.45, 26), 0.8F, 7, 1.1);
                    b.sound(SoundEvents.SQUID_SQUIRT, 0.8F, 1.3F);
                }
            }),
            new Attack("lash", 32, 6, 22, 2, (b, t) -> {
                b.faceTarget(14);
                if (t == 12) {
                    b.sound(SoundEvents.FISHING_BOBBER_RETRIEVE, 2F, 0.5F);
                    for (Player p : b.victims(22)) {
                        Vec3 pull = b.position().subtract(p.position());
                        b.push(p, pull.scale(1.5 / Math.max(3, pull.length())).add(0, 0.35, 0));
                        b.trail(ParticleTypes.SQUID_INK, p.position().add(0, 1, 0));
                    }
                }
                if (t >= 20 && t <= 24) b.area(b.position(), 5.5, 9, 0.9);
            }));

    // ---- Tidan: tide and serpents
    private static final List<Attack> TIDAN = List.of(
            new Attack("serpent", 40, 0, 30, 1, (b, t) -> {
                if (t < 18) b.faceTarget(12);
                if (t == 18) {
                    int n = b.phase() > 1 ? 3 : 1;
                    for (int i = 0; i < n; i++) b.serpent((i - (n - 1) / 2.0) * 38);
                    b.sound(SoundEvents.DOLPHIN_JUMP, 2F, 0.5F);
                }
            }),
            new Attack("geyser", 50, 0, 30, 1, (b, t) -> {
                if (t == 6 || t == 18 || (t == 30 && b.phase() > 1)) {
                    for (Player p : b.victims(30)) b.spike("geyser", b.lead(p, 5), 18, 26, 1.0F, 9, 1.9, 1.05);
                    for (int i = 0; i < 4; i++) b.spike("geyser", b.randomSpot(13), 18, 26, 0.9F, 9, 1.8, 1.05);
                    b.sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2F, 0.6F);
                }
            }),
            new Attack("tide", 64, 0, 24, 1, (b, t) -> {
                if (t < 34) b.dust(ParticleTypes.SPLASH, 12, 2.5);
                if (t == 37 || (t == 47 && b.phase() > 1)) {
                    b.ring("wave", 0.42, 21, 11, 1.1);
                    b.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.5F, 0.6F);
                }
            }));

    // ---- Goran: a bell founder with a hammer
    private static final List<Attack> GORAN = List.of(
            new Attack("slam", 40, 0, 6, 1, (b, t) -> {
                if (t < 15) b.faceTarget(14);
                if (t >= 15 && t <= 18) b.lunge(0.5);
                if (t == 19) {
                    b.area(b.ahead(2.6, 0), 3.4, 12, 1.0);
                    b.ring("ring", 0.38, 9, 6, 0.6);
                    b.debris(b.ahead(2.6, 0), 60);
                    b.sound(SoundEvents.ANVIL_LAND, 1.6F, 0.6F);
                }
            }),
            new Attack("toll", 44, 0, 20, 1, (b, t) -> {
                if (t == 17) {
                    b.sound(SoundEvents.BELL_BLOCK, 4F, 0.5F);
                    b.ring("ring_bell", 0.5, 20, 9, 0.8);
                    b.effectNear(16, MobEffects.CONFUSION, 100, 0);
                }
            }));

    // ---- the Colossus he turns into
    private static final List<Attack> COLOSSUS = List.of(
            new Attack("stomp", 50, 0, 12, 1, (b, t) -> {
                if (t < 14) b.faceTarget(5);
                if (t == 21) {
                    b.area(b.ahead(2, -20), 4.5, 15, 1.2);
                    b.ring("ring", 0.45, 20, 10, 0.9);
                    b.debris(b.ahead(2, -20), 140);
                    b.sound(SoundEvents.GENERIC_EXPLODE.value(), 2F, 0.6F);
                }
            }),
            new Attack("punch", 48, 0, 13, 1, (b, t) -> {
                if (t < 16) b.faceTarget(7);
                if (t >= 20 && t <= 24) b.cone(9.5, 38, 17, 1.8);
                if (t == 22) {
                    b.debris(b.ahead(7, 0), 120);
                    b.sound(SoundEvents.ANVIL_LAND, 2F, 0.4F);
                }
            }),
            new Attack("toll", 70, 0, 26, 1, (b, t) -> {
                if (t == 22 || t == 38 || t == 54) {
                    b.ring("ring_bell", 0.45, 21, 11, 0.8);
                    b.sound(SoundEvents.BELL_BLOCK, 6F, 0.35F);
                    b.effectNear(20, MobEffects.CONFUSION, 80, 0);
                }
            }),
            new Attack("molten", 60, 0, 30, 1, (b, t) -> {
                b.faceTarget(4);
                if (t >= 24 && t <= 46 && t % 4 == 0) {
                    b.shoot("molten", b.position().add(b.forward(0).scale(1.6)).add(0, 6, 0), b.spread(0.7, 9), 1.5F, 11, 1.8);
                    b.sound(SoundEvents.BLAZE_SHOOT, 2F, 0.5F);
                }
            }));

    // ---- the scorpion that carries an hourglass
    private static final List<Attack> SCORPION = List.of(
            new Attack("claw", 32, 0, 7.5, 1, (b, t) -> {
                if (t < 9) b.faceTarget(12);
                if (t == 12 || t == 23) {
                    b.cone(6.6, 60, 11, 0.9);
                    b.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2F, 0.5F);
                }
            }),
            new Attack("sting", 40, 2, 11, 1, (b, t) -> {
                if (t < 15) b.faceTarget(10);
                if (t == 6) b.mark(b.ahead(5.2, 0), 13, 2.4F);
                if (t == 19) {
                    b.area(b.ahead(5.2, 0), 2.5, 15, 0.5);
                    b.effectNear(b.ahead(5.2, 0), 2.5, MobEffects.POISON, 120, 1);
                    b.debris(b.ahead(5.2, 0), 70);
                    b.sound(SoundEvents.TRIDENT_HIT_GROUND, 2F, 0.5F);
                }
            }),
            new Attack("quake", 60, 0, 22, 1, (b, t) -> {
                if (t == 18 || t == 34) {
                    int rows = b.phase() > 1 ? 10 : 7;
                    for (int a = 0; a < rows; a++) {
                        for (int i = 1; i <= 5; i++) b.spike("sand_spike", b.ahead(3 + i * 2.8, a * 360.0 / rows + (t == 34 ? 180.0 / rows : 0)), 3 + i * 3, 24, 0.9F + i * 0.06F, 10, 1.6);
                    }
                    b.debris(b.position(), 120);
                    b.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.6F, 0.8F);
                }
            }),
            new Attack("charge", 50, 6, 30, 1, (b, t) -> {
                if (t < 14) b.faceTarget(14);
                if (t >= 16 && t <= 40) {
                    b.faceTarget(2.2F);
                    b.lunge(0.62);
                    b.cone(4.6, 80, 12, 1.4);
                    b.dust(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), 14, 2.4);
                }
            }));

    // ---- the eclipse dragon
    private static final List<Attack> DRAGON = List.of(
            new Attack("breath", 70, 0, 26, 1, (b, t) -> {
                if (t < 20) b.faceTarget(6);
                if (t == 20) b.sound(SoundEvents.ENDER_DRAGON_GROWL, 3F, 0.8F);
                if (t >= 23 && t <= 58) {
                    b.faceTarget(1.2F);
                    double sweep = Math.sin((t - 22) / 18.0 * Math.PI) * -18;
                    b.breathe(sweep);
                    if (t % 3 == 0) b.sound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F);
                }
            }),
            new Attack("eclipse", 70, 0, 30, 1, (b, t) -> {
                if (t == 16) b.sound(SoundEvents.BEACON_DEACTIVATE, 3F, 0.5F);
                if (t >= 18 && t <= 54 && t % (b.phase() > 1 ? 3 : 5) == 0) b.meteor(t % 2 == 0 && !b.victims(30).isEmpty() ? b.lead(b.victims(30).getFirst(), 8) : b.randomSpot(16));
            }),
            new Attack("swoop", 56, 5, 30, 1, (b, t) -> {
                if (t < 18) b.faceTarget(12);
                if (t == 16) b.sound(SoundEvents.PHANTOM_SWOOP, 3F, 0.4F);
                if (t >= 20 && t <= 40) {
                    b.lunge(0.85);
                    b.area(b.position().add(b.forward(0).scale(2)), 4.4, 15, 1.5);
                    b.dust(ParticleTypes.CLOUD, 10, 3);
                }
            }),
            new Attack("gust", 48, 0, 12, 1, (b, t) -> {
                b.faceTarget(5);
                if (t >= 14 && t <= 38) {
                    if (t % 6 == 0) b.sound(SoundEvents.ENDER_DRAGON_FLAP, 3F, 0.7F);
                    for (Player p : b.victims(16)) {
                        Vec3 away = p.position().subtract(b.position());
                        b.push(p, new Vec3(away.x, 0, away.z).normalize().scale(0.22).add(0, 0.04, 0));
                    }
                    b.dust(ParticleTypes.CLOUD, 16, 6);
                }
                if (t == 26 && b.phase() > 1) b.ring("ring", 0.5, 20, 9, 0.8);
            }));
}
