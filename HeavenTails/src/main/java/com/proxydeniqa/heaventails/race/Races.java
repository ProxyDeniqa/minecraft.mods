package com.proxydeniqa.heaventails.race;

import com.mojang.serialization.Codec;
import com.proxydeniqa.heaventails.Hovering;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.proxydeniqa.heaventails.WingAbilities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Расы: превращение, врождённые черты, ранги и способности. */
public final class Races {
    /** Что показать клиентам. Номера уходят по сети. */
    public static final int SHOW_TRANSFORM = 0;
    public static final int SHOW_PILLAR = 1;
    public static final int SHOW_GRACE = 2;
    public static final int SHOW_RIFT = 3;
    public static final int SHOW_RAGE = 4;
    public static final int SHOW_LAST_STAND = 5;
    public static final int SHOW_GATE = 6;
    public static final int SHOW_RANK = 7;

    /** Кнопки расы, номера уходят по сети. */
    public static final int KEY_FIRST = 0;
    public static final int KEY_SECOND = 1;
    public static final int KEY_ULTIMATE = 2;
    public static final int KEY_WINGS = 3;

    /** Временные данные, в сохранение не попадают. */
    public static final class State {
        private Race next;
        private int transformLeft;
        private int firstCooldown;
        private int secondCooldown;
        private int rageLeft;
        private int ultimateCooldown;
        private int judgementLeft;
        private int gateLeft;
        private Vec3 gateAt = new Vec3(0, 0, 0);
        private final List<Pillar> pillars = new ArrayList<>();
    }

    /** Столп света, который ударит через несколько тиков. */
    private static final class Pillar {
        private final Vec3 at;
        private int left = RaceTuning.PILLAR_DELAY;

        private Pillar(Vec3 at) {
            this.at = at;
        }
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, HeavenTailsMod.MODID);
    /** Раса остаётся после выхода и смерти. */
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> RACE = ATTACHMENTS.register("race",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    /** Накопленная сила, из неё получается ранг. */
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> POWER = ATTACHMENTS.register("power",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> WINGS_OUT = ATTACHMENTS.register("wings_out",
            () -> AttachmentType.builder(() -> Boolean.FALSE).serialize(Codec.BOOL).copyOnDeath().build());
    /** Игровое время, когда Серафим снова сможет избежать смерти. */
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LAST_STAND = ATTACHMENTS.register("last_stand",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().build());
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<State>> STATE =
            ATTACHMENTS.register("race_state", () -> AttachmentType.builder(() -> new State()).build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static Race of(Player player) {
        return Race.byId(player.getData(RACE));
    }

    static boolean isTransforming(Player player) {
        return player.getData(STATE).transformLeft > 0;
    }

    public static int power(Player player) {
        return player.getData(POWER);
    }

    public static int rank(Player player) {
        return Rank.of(power(player));
    }

    /** Крылья есть только у ангела и дьявола, и только когда не спрятаны. */
    public static boolean wingsOut(Player player) {
        return of(player) != Race.HUMAN && player.getData(WINGS_OUT);
    }

    /** Чем выше ранг, тем быстрее рывок и крепче щит. */
    public static double flightBonus(Player player) {
        return 0.94 + 0.08 * (rank(player) - 1);
    }

    public static float shieldCost(Player player) {
        float cost = 1.15F - 0.15F * rank(player);
        return of(player) == Race.ANGEL ? cost * 0.8F : cost;
    }

    /** Если ранга не хватает, говорит об этом игроку. */
    public static boolean locked(ServerPlayer player, int needed) {
        if (rank(player) >= needed) {
            return false;
        }
        player.displayClientMessage(Component.translatable("message.heaventails.locked",
                Rank.name(of(player), needed)), true);
        return true;
    }

    /** Для клиента: запомнить всё, что прислал сервер. */
    static void showRace(Player player, int race, int power, boolean wings) {
        player.setData(RACE, race);
        player.setData(POWER, power);
        player.setData(WINGS_OUT, wings);
    }

    // ---------- Превращение ----------

    /** Семя другой расы превращает, семя своей даёт силу. */
    static void eatSeed(ServerPlayer player, Race race) {
        if (of(player) == race) {
            gain(player, RaceTuning.SEED_POWER);
        } else {
            beginTransform(player, race);
        }
    }

    private static void beginTransform(ServerPlayer player, Race race) {
        State state = player.getData(STATE);
        if (of(player) == race || state.transformLeft > 0) {
            return;
        }
        state.next = race;
        state.transformLeft = RaceTuning.TRANSFORM_TICKS;
        // Тело мягко приподнимает над землёй, потом так же мягко опускает.
        player.addEffect(quiet(MobEffects.LEVITATION, RaceTuning.TRANSFORM_TICKS - 15, 0));
        player.addEffect(quiet(MobEffects.SLOW_FALLING, RaceTuning.TRANSFORM_TICKS + 60, 0));
        sound(player, race == Race.DEVIL ? SoundEvents.WITHER_AMBIENT : SoundEvents.BEACON_ACTIVATE, 0.8F,
                race == Race.DEVIL ? 0.6F : 1.2F);
        show(player, SHOW_TRANSFORM, race.ordinal(), player.position());
    }

    private static void finishTransform(ServerPlayer player, State state) {
        Race race = state.next;
        player.setData(RACE, race.ordinal());
        state.firstCooldown = 0;
        state.secondCooldown = 0;
        state.rageLeft = 0;
        state.ultimateCooldown = 0;
        state.judgementLeft = 0;
        state.gateLeft = 0;
        state.pillars.clear();
        // Новая сущность начинает путь с первого ранга и с раскрытыми крыльями.
        player.setData(POWER, 0);
        player.setData(WINGS_OUT, race != Race.HUMAN);
        applyBody(player, race);
        player.setHealth(player.getMaxHealth());
        sound(player, race == Race.DEVIL ? SoundEvents.BLAZE_SHOOT : SoundEvents.TOTEM_USE, 0.8F, race == Race.DEVIL ? 0.6F : 1.3F);
        shareRace(player);
        if (race != Race.HUMAN) {
            WingAbilities.flourish(player, false); // крылья разрывают кокон
        }
        player.displayClientMessage(Component.translatable("message.heaventails.became",
                race == Race.HUMAN ? race.displayName() : Rank.name(race, 1)), true);
    }

    private static void applyBody(Player player, Race race) {
        int rank = rank(player);
        modify(player, Attributes.MAX_HEALTH, "race_health", Rank.health(race, rank));
        modify(player, Attributes.ATTACK_DAMAGE, "race_damage", Rank.damage(race, rank));
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void modify(Player player, Holder<Attribute> attribute, String id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier now = instance.getModifier(HeavenTailsMod.id(id));
        if (amount == 0) {
            if (now != null) {
                instance.removeModifier(HeavenTailsMod.id(id));
            }
        } else if (now == null || now.amount() != amount) {
            // Постоянный: сохраняется, поэтому здоровье выше 20 не срежет при входе.
            instance.addOrReplacePermanentModifier(new AttributeModifier(HeavenTailsMod.id(id), amount,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }

    // ---------- Ранги ----------

    private static void gain(ServerPlayer player, int amount) {
        int before = rank(player);
        player.setData(POWER, Math.min(9999, power(player) + amount));
        int after = rank(player);
        if (after > before) {
            applyBody(player, of(player));
            player.setHealth(player.getMaxHealth());
            if (wingsOut(player) && !player.isFallFlying() && !Hovering.isHovering(player)) {
                WingAbilities.flourish(player, false);
            }
            sound(player, SoundEvents.TOTEM_USE, 0.7F, of(player) == Race.DEVIL ? 0.7F : 1.4F);
            show(player, SHOW_RANK, after, player.position());
            player.displayClientMessage(Component.translatable("message.heaventails.rank_up",
                    Rank.name(of(player), after)), false);
        }
        shareRace(player);
    }

    /** Достать или спрятать крылья. Спрятанные крылья прячут и нимб с рогами. */
    private static void toggleWings(ServerPlayer player) {
        boolean out = !player.getData(WINGS_OUT);
        player.setData(WINGS_OUT, out);
        boolean devil = of(player) == Race.DEVIL;
        sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.6F, out ? 1.3F : 1.7F);
        sound(player, devil ? SoundEvents.BLAZE_SHOOT : SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, out ? 1.2F : 0.7F);
        shareRace(player);
    }

    // ---------- Каждый тик ----------

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        State state = player.getData(STATE);
        if (state.transformLeft > 0 && --state.transformLeft == 0) {
            finishTransform(player, state);
        }
        state.firstCooldown = Math.max(0, state.firstCooldown - 1);
        state.secondCooldown = Math.max(0, state.secondCooldown - 1);
        state.rageLeft = Math.max(0, state.rageLeft - 1);
        state.ultimateCooldown = Math.max(0, state.ultimateCooldown - 1);
        state.pillars.removeIf(pillar -> {
            if (--pillar.left > 0) {
                return false;
            }
            strikePillar(player, pillar.at);
            return true;
        });
        if (state.judgementLeft > 0 && player.tickCount % RaceTuning.JUDGEMENT_INTERVAL == 0) {
            state.judgementLeft--;
            judge(player, state);
        }
        if (state.gateLeft > 0) {
            state.gateLeft--;
            gate(player, state);
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        Race race = of(player);
        applyBody(player, race);
        if (player.isSpectator()) {
            return;
        }
        if (race == Race.ANGEL) {
            angelTraits(player);
        } else if (race == Race.DEVIL) {
            devilTraits(player);
        }
    }

    private static void angelTraits(ServerPlayer player) {
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        boolean nether = player.level().dimension() == Level.NETHER;
        // Высокие ранги уже не боятся чужой земли.
        if (nether && rank(player) < 3) {
            player.addEffect(quiet(MobEffects.WEAKNESS, 50, 0));
        } else if (player.level().isDay() && player.level().canSeeSky(player.blockPosition()) && player.tickCount % 60 == 0) {
            player.heal(1);
        }
        if (Hovering.isHovering(player) && player.tickCount % 40 == 0) {
            player.heal(1); // в парении ангела держит свет
        }
    }

    private static void devilTraits(ServerPlayer player) {
        player.addEffect(quiet(MobEffects.FIRE_RESISTANCE, 60, 0));
        if (player.level().dimension() == Level.NETHER) {
            player.addEffect(quiet(MobEffects.MOVEMENT_SPEED, 50, 0));
        }
        if (rank(player) < 3 && player.isInWaterOrRain()) {
            player.addEffect(quiet(MobEffects.WEAKNESS, 50, 0));
            player.addEffect(quiet(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
        }
    }

    // ---------- Способности ----------

    static void cast(ServerPlayer player, int key) {
        State state = player.getData(STATE);
        Race race = of(player);
        if (race == Race.HUMAN || !player.isAlive() || player.isSpectator() || state.transformLeft > 0) {
            return;
        }
        if (key == KEY_WINGS) {
            toggleWings(player);
            return;
        }
        if (key == KEY_ULTIMATE) {
            ultimate(player, state);
            return;
        }
        boolean second = key == KEY_SECOND;
        if (second && locked(player, Rank.SECOND)) {
            return;
        }
        int left = second ? state.secondCooldown : state.firstCooldown;
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.heaventails.cooldown", (left + 19) / 20), true);
            return;
        }
        float haste = 1.1F - 0.1F * rank(player);
        if (race == Race.ANGEL) {
            if (second) {
                grace(player);
                state.secondCooldown = (int) (RaceTuning.GRACE_COOLDOWN * haste);
            } else {
                aimPillar(player, state);
                state.firstCooldown = (int) (RaceTuning.PILLAR_COOLDOWN * haste);
            }
        } else if (second) {
            if (rage(player, state)) {
                state.secondCooldown = (int) (RaceTuning.RAGE_COOLDOWN * haste);
            }
        } else if (rift(player)) {
            state.firstCooldown = (int) (RaceTuning.RIFT_COOLDOWN * haste);
        }
    }

    /** Столп света: сначала знак на земле, через мгновение удар с неба. */
    private static void aimPillar(ServerPlayer player, State state) {
        Vec3 eye = player.getEyePosition(1);
        Vec3 end = eye.add(player.getViewVector(1).scale(RaceTuning.PILLAR_RANGE));
        Vec3 hit = clip(player, eye, end);
        // Если смотрим в воздух, столп встаёт на землю под этой точкой.
        callPillar(player, state, hit);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
    }

    private static void callPillar(ServerPlayer player, State state, Vec3 above) {
        Vec3 ground = clip(player, above.add(0, 0.2, 0), above.add(0, -24, 0));
        state.pillars.add(new Pillar(ground));
        show(player, SHOW_PILLAR, 0, ground);
    }

    // ---------- Ультимейты ----------

    private static void ultimate(ServerPlayer player, State state) {
        if (locked(player, Rank.ULTIMATE)) {
            return;
        }
        if (state.ultimateCooldown > 0) {
            player.displayClientMessage(Component.translatable("message.heaventails.cooldown",
                    (state.ultimateCooldown + 19) / 20), true);
            return;
        }
        state.ultimateCooldown = RaceTuning.ULTIMATE_COOLDOWN;
        if (!wingsOut(player)) {
            toggleWings(player);
        }
        if (!player.isFallFlying() && !Hovering.isHovering(player)) {
            WingAbilities.flourish(player, false);
        }
        if (of(player) == Race.ANGEL) {
            state.judgementLeft = RaceTuning.JUDGEMENT_PILLARS;
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2));
            sound(player, SoundEvents.BEACON_POWER_SELECT, 1.2F, 0.6F);
            show(player, SHOW_GRACE, 0, player.position());
        } else {
            state.gateLeft = RaceTuning.GATE_TICKS;
            state.gateAt = player.position();
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RaceTuning.GATE_TICKS, 2));
            sound(player, SoundEvents.RAVAGER_ROAR, 1.2F, 0.5F);
            show(player, SHOW_GATE, 0, state.gateAt);
        }
    }

    /** Судный день: столпы один за другим находят врагов вокруг ангела. */
    private static void judge(ServerPlayer player, State state) {
        double r = RaceTuning.JUDGEMENT_RANGE;
        List<LivingEntity> foes = player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(r, r / 2, r), target -> target.isAlive() && isFoe(player, target));
        if (foes.isEmpty()) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            double far = 4 + player.getRandom().nextDouble() * 8;
            callPillar(player, state, player.position().add(Math.cos(angle) * far, 3, Math.sin(angle) * far));
        } else {
            LivingEntity foe = foes.get((int) (player.getRandom().nextDouble() * foes.size()));
            callPillar(player, state, foe.position().add(0, 0.5, 0));
        }
    }

    /** Врата ада: воронка стягивает врагов в центр, в конце взрывается. Блоки не ломает. */
    private static void gate(ServerPlayer player, State state) {
        double r = RaceTuning.GATE_RADIUS;
        Vec3 at = state.gateAt;
        boolean last = state.gateLeft == 0;
        boolean hurt = state.gateLeft % 10 == 0;
        for (LivingEntity foe : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(at.x - r, at.y - 3, at.z - r, at.x + r, at.y + 5, at.z + r),
                target -> target.isAlive() && isFoe(player, target))) {
            Vec3 pull = at.subtract(foe.position());
            if (last) {
                foe.hurt(player.damageSources().playerAttack(player), RaceTuning.GATE_BURST);
                foe.knockback(2.2, pull.x, pull.z);
                foe.igniteForSeconds(8);
                continue;
            }
            if (pull.x * pull.x + pull.z * pull.z > 1.5) {
                Vec3 step = new Vec3(pull.x, 0, pull.z).normalize().scale(0.16);
                foe.setDeltaMovement(foe.getDeltaMovement().scale(0.7).add(step));
                foe.hurtMarked = true;
            }
            if (hurt) {
                foe.hurt(player.damageSources().playerAttack(player), RaceTuning.GATE_DAMAGE);
                foe.igniteForSeconds(3);
                player.heal(1);
            }
        }
        if (last) {
            player.level().playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.4F);
            show(player, SHOW_RIFT, 0, at);
        } else if (state.gateLeft % 20 == 0) {
            player.level().playSound(null, at.x, at.y, at.z, SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6F, 0.5F);
        }
    }

    private static void strikePillar(ServerPlayer player, Vec3 at) {
        double r = RaceTuning.PILLAR_RADIUS;
        AABB area = new AABB(at.x - r, at.y - 1, at.z - r, at.x + r, at.y + 7, at.z + r);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (isFoe(player, target)) {
                boolean undead = target.getType().is(EntityTypeTags.UNDEAD);
                target.hurt(player.damageSources().playerAttack(player),
                        undead ? RaceTuning.PILLAR_DAMAGE_UNDEAD : RaceTuning.PILLAR_DAMAGE);
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            } else if (target instanceof Player) {
                target.heal(4);
            }
        }
        player.level().playSound(null, at.x, at.y, at.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    /** Благодать: снимает всё плохое и защищает себя и игроков рядом. */
    private static void grace(ServerPlayer player) {
        double r = RaceTuning.GRACE_RADIUS;
        for (Player friend : player.level().getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(r, 3, r), Player::isAlive)) {
            List<Holder<MobEffect>> bad = new ArrayList<>();
            for (MobEffectInstance effect : friend.getActiveEffects()) {
                if (!effect.getEffect().value().isBeneficial()) {
                    bad.add(effect.getEffect());
                }
            }
            bad.forEach(friend::removeEffect);
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RaceTuning.GRACE_TICKS, 1));
            friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, RaceTuning.GRACE_TICKS * 2, 1));
        }
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
        sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.4F);
        show(player, SHOW_GRACE, 0, player.position());
    }

    /** Адский шаг: рывок сквозь пространство, огонь остаётся на обоих концах. */
    private static boolean rift(ServerPlayer player) {
        Vec3 from = player.position();
        Vec3 look = player.getViewVector(1);
        Vec3 eye = player.getEyePosition(1);
        double reach = clip(player, eye, eye.add(look.scale(RaceTuning.RIFT_RANGE))).subtract(eye).dot(look) - 0.5;
        // Отступаем назад, пока тело не поместится целиком.
        for (; reach > 1.5; reach -= 0.5) {
            Vec3 step = look.scale(reach);
            for (double up = 0; up <= 1; up += 0.5) {
                if (player.level().noCollision(player, player.getBoundingBox().move(step.x, step.y + up, step.z))) {
                    player.stopRiding();
                    player.teleportTo(from.x + step.x, from.y + step.y + up, from.z + step.z);
                    player.resetFallDistance();
                    burst(player, from);
                    burst(player, player.position());
                    show(player, SHOW_RIFT, 0, from);
                    show(player, SHOW_RIFT, 1, player.position());
                    sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.6F);
                    return true;
                }
            }
        }
        player.displayClientMessage(Component.translatable("message.heaventails.no_room"), true);
        return false;
    }

    private static void burst(ServerPlayer player, Vec3 at) {
        double r = RaceTuning.RIFT_BURST;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(at.x - r, at.y - 1, at.z - r, at.x + r, at.y + 3, at.z + r), target -> isFoe(player, target))) {
            target.hurt(player.damageSources().playerAttack(player), RaceTuning.RIFT_DAMAGE);
            target.igniteForSeconds(5);
        }
    }

    /** Кровавый пакт: платишь здоровьем, получаешь силу и лечишься ударами. */
    private static boolean rage(ServerPlayer player, State state) {
        if (player.getHealth() <= RaceTuning.RAGE_COST + 1) {
            player.displayClientMessage(Component.translatable("message.heaventails.too_weak"), true);
            return false;
        }
        player.setHealth(player.getHealth() - RaceTuning.RAGE_COST);
        state.rageLeft = RaceTuning.RAGE_TICKS;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RaceTuning.RAGE_TICKS, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, RaceTuning.RAGE_TICKS, 1));
        sound(player, SoundEvents.RAVAGER_ROAR, 0.8F, 0.8F);
        show(player, SHOW_RAGE, RaceTuning.RAGE_TICKS, player.position());
        return true;
    }

    /** Враг: монстр или моб, который уже нападает на игрока. Других игроков и мирных мобов не трогаем. */
    private static boolean isFoe(Player player, LivingEntity target) {
        return target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == player;
    }

    private static Vec3 clip(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation();
    }

    // ---------- Бой ----------

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && of(attacker) == Race.ANGEL
                && event.getEntity().getType().is(EntityTypeTags.UNDEAD)) {
            event.setAmount(event.getAmount() * RaceTuning.ANGEL_VS_UNDEAD);
        }
    }

    public static void onDamageDone(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()
                && attacker.getData(STATE).rageLeft > 0) {
            attacker.heal(event.getNewDamage() * RaceTuning.RAGE_LIFESTEAL);
        }
    }

    public static void onDeath(LivingDeathEvent event) {
        // Серафим раз в 5 минут переживает смертельный удар. Пустота и команда /kill сильнее.
        if (event.getEntity() instanceof ServerPlayer player && of(player) == Race.ANGEL && rank(player) >= Rank.MAX
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && player.level().getGameTime() >= player.getData(LAST_STAND)) {
            event.setCanceled(true);
            player.setData(LAST_STAND, player.level().getGameTime() + RaceTuning.LAST_STAND_COOLDOWN);
            player.setHealth(8);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));
            sound(player, SoundEvents.TOTEM_USE, 1.0F, 1.2F);
            show(player, SHOW_LAST_STAND, 0, player.position());
            player.displayClientMessage(Component.translatable("message.heaventails.last_stand"), true);
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || killer == event.getEntity()) {
            return;
        }
        // Ангел растёт, очищая мир от монстров (нежить вдвойне), дьявол на любой жизни.
        LivingEntity victim = event.getEntity();
        int worth = Math.max(1, Math.min(60, Math.round(victim.getMaxHealth() / 5)));
        if (of(killer) == Race.ANGEL && victim instanceof Enemy) {
            gain(killer, victim.getType().is(EntityTypeTags.UNDEAD) ? worth * 2 : worth);
        } else if (of(killer) == Race.DEVIL) {
            killer.heal(RaceTuning.DEVIL_KILL_HEAL);
            gain(killer, victim instanceof Enemy ? worth + worth / 2 : worth);
            if (rank(killer) >= Rank.WAVE) {
                WingAbilities.refreshWave(killer);
            }
        }
    }

    /** Нежить принимает дьявола за своего, пока он сам не ударит. */
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && of(player) == Race.DEVIL
                && event.getEntity().getType().is(EntityTypeTags.UNDEAD)
                && event.getEntity().getLastHurtByMob() != player) {
            event.setCanceled(true);
        }
    }

    // ---------- Связь ----------

    private static void show(ServerPlayer player, int what, int extra, Vec3 at) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new RaceNetwork.Shown(player.getId(), what, extra, at.x, at.y, at.z));
    }

    private static void shareRace(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new RaceNetwork.Known(player.getId(), of(player).ordinal(), power(player), player.getData(WINGS_OUT)));
    }

    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher) {
            PacketDistributor.sendToPlayer(watcher, new RaceNetwork.Known(target.getId(), of(target).ordinal(), power(target), target.getData(WINGS_OUT)));
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            shareRace(player);
        }
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyBody(player, of(player));
            player.setHealth(player.getMaxHealth());
            shareRace(player);
        }
    }

    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State state = player.getData(STATE); // столпы и врата остались в другом мире
            state.pillars.clear();
            state.judgementLeft = 0;
            state.gateLeft = 0;
            shareRace(player);
        }
    }

    private static MobEffectInstance quiet(Holder<MobEffect> effect, int ticks, int level) {
        return new MobEffectInstance(effect, ticks, level, true, false, false);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private Races() {}
}
