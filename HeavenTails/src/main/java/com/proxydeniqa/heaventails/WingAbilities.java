package com.proxydeniqa.heaventails;

import com.proxydeniqa.heaventails.race.Races;
import com.proxydeniqa.heaventails.race.Rank;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Способности крыльев: щит, волна и взлёт. Все решения принимает сервер, клиент только показывает. */
public final class WingAbilities {
    /** Что произошло. Порядок важен: номер уходит по сети. */
    public enum Action {
        SHIELD_ON, SHIELD_OFF, SHIELD_HIT, WAVE, LEAP, FLOURISH;

        static Action byId(int id) {
            Action[] all = values();
            return id >= 0 && id < all.length ? all[id] : SHIELD_OFF;
        }
    }

    /** Запасы и перезарядки одного игрока. Не сохраняются. */
    public static final class Reserves {
        private boolean shielding;
        private float energy = FlightTuning.SHIELD_ENERGY;
        private boolean broken;
        private int waveCooldown;
        private int waveHitIn;
        private int leapCooldown;
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, HeavenTailsMod.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Reserves>> RESERVES =
            ATTACHMENTS.register("reserves", () -> AttachmentType.builder(() -> new Reserves()).build());

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean isShielding(Player player) {
        return player.getData(RESERVES).shielding;
    }

    /** Для клиента: запомнить, поднят ли щит. */
    public static void showShield(Player player, boolean up) {
        player.getData(RESERVES).shielding = up;
    }

    private static boolean canShield(Player player) {
        return HeavenTailsMod.hasWingsOut(player) && player.isAlive() && !player.isSpectator()
                && !player.isFallFlying() && !Hovering.isHovering(player);
    }

    /** Просьба клиента. */
    static void request(ServerPlayer player, Action action) {
        if (!HeavenTailsMod.hasWingsOut(player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Reserves reserves = player.getData(RESERVES);
        switch (action) {
            case SHIELD_ON -> {
                if (Races.locked(player, Rank.SHIELD)) {
                    return;
                }
                if (reserves.broken) {
                    tell(player, "message.heaventails.shield_broken");
                } else if (canShield(player) && !reserves.shielding) {
                    setShield(player, reserves, true);
                    sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.5F, 1.6F);
                }
            }
            case SHIELD_OFF -> setShield(player, reserves, false);
            case WAVE -> {
                if (Races.locked(player, Rank.WAVE)) {
                    return;
                }
                if (reserves.waveCooldown > 0) {
                    tellCooldown(player, reserves.waveCooldown);
                } else if (!player.isFallFlying()) {
                    setShield(player, reserves, false);
                    reserves.waveCooldown = Races.rank(player) >= Rank.MAX ? FlightTuning.WAVE_COOLDOWN * 2 / 3 : FlightTuning.WAVE_COOLDOWN;
                    reserves.waveHitIn = FlightTuning.WAVE_HIT_TICK;
                    show(player, Action.WAVE);
                }
            }
            case LEAP -> {
                if (reserves.leapCooldown > 0) {
                    tellCooldown(player, reserves.leapCooldown);
                } else if (player.onGround() && !Hovering.isHovering(player)) {
                    setShield(player, reserves, false);
                    reserves.leapCooldown = FlightTuning.LEAP_COOLDOWN;
                    show(player, Action.LEAP);
                }
            }
            default -> { }
        }
    }

    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Reserves reserves = player.getData(RESERVES);
        reserves.waveCooldown = Math.max(0, reserves.waveCooldown - 1);
        reserves.leapCooldown = Math.max(0, reserves.leapCooldown - 1);
        if (reserves.waveHitIn > 0 && --reserves.waveHitIn == 0 && HeavenTailsMod.hasWingsOut(player)) {
            wave(player);
        }
        if (reserves.shielding) {
            spend(player, reserves, FlightTuning.SHIELD_DRAIN * Races.shieldCost(player));
            if (reserves.shielding && !canShield(player)) {
                setShield(player, reserves, false);
            }
            if (reserves.shielding && player.tickCount % 4 == 0) {
                player.displayClientMessage(Component.translatable("message.heaventails.shield", bar(reserves.energy)), true);
            }
        } else if (reserves.energy < FlightTuning.SHIELD_ENERGY) {
            reserves.energy = Math.min(FlightTuning.SHIELD_ENERGY, reserves.energy + FlightTuning.SHIELD_REGEN);
            if (reserves.broken && reserves.energy >= FlightTuning.SHIELD_ENERGY * 0.4F) {
                reserves.broken = false;
                tell(player, "message.heaventails.shield_ready");
            }
        }
    }

    /** Щит гасит удар целиком, но тратит запас. Пустота, команды и голод сквозь него проходят. */
    static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()) {
            return;
        }
        Reserves reserves = player.getData(RESERVES);
        DamageSource source = event.getSource();
        if (!reserves.shielding || event.getAmount() <= 0 || source.is(DamageTypeTags.BYPASSES_SHIELD)) {
            return;
        }
        event.setCanceled(true);
        // Огонь и лава бьют каждый тик, поэтому слабые удары тратят немного.
        boolean loud = source.getEntity() != null || event.getAmount() >= 4;
        spend(player, reserves, (event.getAmount() * FlightTuning.SHIELD_COST_PER_DAMAGE + (loud ? 4 : 0))
                * Races.shieldCost(player));
        if (loud) {
            sound(player, SoundEvents.SHIELD_BLOCK, 0.9F, HeavenTailsMod.isDevil(player) ? 0.7F : 1.3F);
            show(player, Action.SHIELD_HIT);
        }
        // Ответ тому, кто бил вплотную.
        if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker
                && attacker != player) {
            attacker.knockback(0.9, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
            if (HeavenTailsMod.isDevil(player)) {
                attacker.igniteForSeconds(4);
            } else {
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            }
        }
    }

    /** Хлопок крыльями: откидывает врагов и чужие снаряды. Мирных мобов и игроков не трогает. */
    private static void wave(ServerPlayer player) {
        boolean devil = HeavenTailsMod.isDevil(player);
        double reach = FlightTuning.WAVE_RADIUS + (Races.rank(player) >= Rank.MAX ? 2 : 0);
        AABB area = player.getBoundingBox().inflate(reach, 2.5, reach);
        int hits = 0;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, area,
                mob -> mob.isAlive() && (mob instanceof Enemy || mob.getTarget() == player))) {
            hits++;
            float damage = !devil && mob.getType().is(EntityTypeTags.UNDEAD) ? 9 : 4;
            mob.hurt(player.damageSources().playerAttack(player), damage + Races.rank(player));
            mob.knockback(1.8, player.getX() - mob.getX(), player.getZ() - mob.getZ());
            if (devil) {
                mob.igniteForSeconds(6);
            } else {
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            }
        }
        if (devil) {
            player.heal(Math.min(8, hits * 2)); // волна дьявола пьёт жизнь
        }
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class, area,
                shot -> shot.getOwner() != player && !shot.onGround())) {
            shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.8));
            shot.hurtMarked = true;
        }
        if (!devil) {
            for (Player friend : player.level().getEntitiesOfClass(Player.class, area, Player::isAlive)) {
                friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            }
        }
    }

    /** Дьявол высокого ранга после убийства сразу готов к новой волне. */
    public static void refreshWave(ServerPlayer player) {
        player.getData(RESERVES).waveCooldown = 0;
    }

    private static void spend(ServerPlayer player, Reserves reserves, float amount) {
        reserves.energy -= amount;
        if (reserves.energy <= 0) {
            reserves.energy = 0;
            reserves.broken = true;
            setShield(player, reserves, false);
            sound(player, SoundEvents.SHIELD_BREAK, 0.9F, 0.8F);
            tell(player, "message.heaventails.shield_broken");
        }
    }

    private static void setShield(ServerPlayer player, Reserves reserves, boolean up) {
        if (reserves.shielding != up) {
            reserves.shielding = up;
            show(player, up ? Action.SHIELD_ON : Action.SHIELD_OFF);
        }
    }

    /** Взмах-хлопок без удара: так крылья вырываются из кокона и отмечают новый ранг. */
    public static void flourish(ServerPlayer player, boolean wave) {
        show(player, wave ? Action.WAVE : Action.FLOURISH);
    }

    private static void show(ServerPlayer player, Action action) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new FlapNetwork.AbilitySeen(player.getId(), action.ordinal()));
    }

    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher
                && isShielding(target)) {
            PacketDistributor.sendToPlayer(watcher,
                    new FlapNetwork.AbilitySeen(target.getId(), Action.SHIELD_ON.ordinal()));
        }
    }

    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            setShield(player, player.getData(RESERVES), false);
        }
    }

    private static String bar(float energy) {
        int full = Math.round(energy / FlightTuning.SHIELD_ENERGY * 10);
        return "▮".repeat(full) + "▯".repeat(10 - full);
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static void tellCooldown(ServerPlayer player, int ticks) {
        player.displayClientMessage(Component.translatable("message.heaventails.cooldown", (ticks + 19) / 20), true);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private WingAbilities() {}
}
