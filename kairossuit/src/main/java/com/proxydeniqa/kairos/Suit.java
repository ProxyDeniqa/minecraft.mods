package com.proxydeniqa.kairos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Состояние костюма и все его правила. Решения принимает сервер, клиент только показывает. */
public final class Suit {
    /** Кнопки, номера уходят по сети. */
    public static final int KEY_TOGGLE = 0;
    public static final int KEY_WEAPON = 1;
    public static final int KEY_SHIELD = 2;
    public static final int KEY_SWARM = 3;
    public static final int KEY_BOOST = 4;
    public static final int KEY_JUMP = 5;
    public static final int KEY_BLADE = 6;
    public static final int KEY_SLASH = 7;
    public static final int KEY_DASH = 8;
    public static final int KEY_GUARD = 9;
    public static final int KEY_NOVA = 10;

    private static final float NORMAL_FLY_SPEED = 0.05F;

    /** Одна стая роя: охотится на врага, летит за добычей или несёт её. */
    private static final class Squad {
        private LivingEntity prey;
        /** Предмет, к которому летит или который несёт стая, и всё, что лежало рядом с ним. */
        private Entity find;
        private final List<Entity> cargo = new ArrayList<>();
        /** Тики до прилёта, следующего укуса или нового поиска. */
        private int wait;

        private int target() {
            return prey != null ? prey.getId() : find != null ? find.getId() : -1;
        }

        private void free(int pause) {
            prey = null;
            find = null;
            cargo.clear();
            wait = pause;
        }
    }

    /** Летящая дуга клинка. */
    private static final class Slash {
        private Vec3 at;
        private Vec3 dir;
        private double left;
        private double wide;
        private float damage;
        /** На кого смотрел игрок: его дуга достанет, даже если это мирный моб. */
        private Entity aimed;
        private final Set<Integer> hit = new HashSet<>();
    }

    /** Данные одного игрока. Не сохраняются: после входа костюм всегда снят. */
    public static final class State {
        private boolean on;
        private boolean aim;
        private boolean charge;
        private boolean fire;
        private boolean shield;
        private boolean boost;
        private boolean slam;
        private boolean blade;
        /** Тик «Сверхновой», 0 = не идёт. */
        private int nova;
        private int novaWait;
        private int slashWait;
        private int combo;
        private int comboLeft;
        private int dashSafe;
        private int dashWait;
        private final List<Slash> slashes = new ArrayList<>();
        private SuitGuard guard;
        /** Стража сломали, костюм чинится. */
        private int repair;
        /** Костюм сняли в воздухе: первое падение не бьёт. */
        private boolean soft;
        private boolean drained;
        private float energy = SuitTuning.ENERGY;
        private float stored;
        private int age;
        private int held;
        private int pulseWait;
        private int slamAge;
        private double slamTop;
        private int swarmLeft;
        private int swarmWait;
        private final Squad[] squads = new Squad[SuitTuning.SWARM_SQUADS];
        /** Что уже принесли, но не влезло в инвентарь: второй раз не таскаем. */
        private final Set<Integer> brought = new HashSet<>();

        public boolean on() {
            return on;
        }

        public boolean aim() {
            return aim;
        }

        public boolean charge() {
            return charge;
        }

        public boolean fire() {
            return fire;
        }

        public boolean shield() {
            return shield;
        }

        public boolean boost() {
            return boost;
        }

        public boolean slam() {
            return slam;
        }

        public boolean blade() {
            return blade;
        }

        public boolean nova() {
            return nova > 0;
        }

        public SuitGuard guard() {
            return guard;
        }

        public float energy() {
            return energy;
        }

        /** Сколько щит накопил, 0..1. */
        public float stored() {
            return stored;
        }

        /** Для клиента: принять состояние от сервера. */
        public void show(int flags) {
            on = (flags & 1) != 0;
            aim = (flags & 2) != 0;
            charge = (flags & 4) != 0;
            fire = (flags & 8) != 0;
            shield = (flags & 16) != 0;
            boost = (flags & 32) != 0;
            slam = (flags & 64) != 0;
            blade = (flags & 128) != 0;
            nova = (flags & 256) != 0 ? 1 : 0;
        }

        public void showEnergy(float value, float hoard) {
            energy = value;
            stored = hoard;
        }

        /** Для клиента: чужой щит светится сильнее после ударов. */
        public void showStored(float hoard) {
            stored = hoard;
        }

        private int flags() {
            return (on ? 1 : 0) | (aim ? 2 : 0) | (charge ? 4 : 0) | (fire ? 8 : 0) | (shield ? 16 : 0) | (boost ? 32 : 0) | (slam ? 64 : 0) | (blade ? 128 : 0) | (nova > 0 ? 256 : 0);
        }

        private void rest() {
            aim = charge = fire = shield = boost = slam = false;
            held = 0;
        }
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KairosMod.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<State>> STATE =
            ATTACHMENTS.register("suit", () -> AttachmentType.builder(() -> new State()).build());

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static State of(Player player) {
        return player.getData(STATE);
    }

    private static boolean hasCore(Player player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(KairosMod.NANO_CORE.get()));
    }

    static void key(ServerPlayer player, int key, boolean down) {
        State state = of(player);
        if (key == KEY_TOGGLE) {
            if (down) {
                toggle(player);
            }
            return;
        }
        // Способности доступны, когда костюм собрался целиком.
        boolean ready = state.on && state.age >= SuitTuning.ASSEMBLE_TICKS && !player.isSpectator() && player.isAlive();
        if (down && ready && state.drained) {
            tell(player, "message.kairossuit.drained");
            sound(player, SuitSounds.EMPTY.get(), 0.7F, 1);
        }
        boolean use = down && ready && !state.drained && state.nova == 0;
        if (key == KEY_GUARD && down && state.guard != null) {
            recall(player, state);
            return;
        }
        switch (key) {
            case KEY_WEAPON -> weapon(player, state, use && !state.slam);
            case KEY_SHIELD -> shield(player, state, use && !state.slam);
            case KEY_SWARM -> {
                if (use) {
                    swarm(player, state);
                }
            }
            case KEY_BOOST -> {
                if (state.boost != use) {
                    state.boost = use;
                    if (use) {
                        sound(player, SuitSounds.BOOST.get(), 1, 1);
                        fx(player, SuitNetwork.FX_BOOST, player.position().add(0, 1, 0), player.getViewVector(1), 1);
                    }
                    share(player);
                }
            }
            case KEY_BLADE -> {
                if (use) {
                    state.blade = !state.blade;
                    sound(player, SuitSounds.BLADE_ON.get(), 0.9F, state.blade ? 1 : 0.75F);
                    share(player);
                }
            }
            case KEY_SLASH -> {
                if (use && state.blade && !state.aim && !state.shield && !state.slam && state.slashWait == 0) {
                    swing(player, state);
                }
            }
            case KEY_DASH -> {
                if (use && !state.slam && state.dashWait == 0 && !player.isPassenger()) {
                    state.dashWait = SuitTuning.DASH_COOLDOWN;
                    state.dashSafe = SuitTuning.DASH_SAFE;
                    sound(player, SuitSounds.DASH.get(), 0.9F, 0.95F + player.getRandom().nextFloat() * 0.1F);
                    fx(player, SuitNetwork.FX_DASH, player.position(), Vec3.ZERO, 1);
                    spend(player, state, SuitTuning.DASH_COST);
                }
            }
            case KEY_GUARD -> {
                if (use && !state.slam) {
                    release(player);
                }
            }
            case KEY_NOVA -> {
                if (use && !state.slam && !player.isPassenger()) {
                    startNova(player, state);
                }
            }
            case KEY_JUMP -> {
                if (use && !state.slam) {
                    jump(player, state);
                }
            }
            default -> { }
        }
    }

    static void toggle(ServerPlayer player) {
        State state = of(player);
        if (!state.on && !hasCore(player)) {
            tell(player, "message.kairossuit.no_core");
            return;
        }
        if (state.guard != null) {
            recall(player, state);
            return;
        }
        if (!state.on && state.repair > 0) {
            player.displayClientMessage(Component.translatable("message.kairossuit.repair", state.repair / 20 + 1), true);
            return;
        }
        if (!player.isSpectator()) {
            set(player, !state.on);
        }
    }

    private static void set(ServerPlayer player, boolean on) {
        State state = of(player);
        if (state.on == on) {
            return;
        }
        state.on = on;
        state.age = 0;
        state.rest();
        state.stored = 0;
        state.blade = false;
        state.nova = 0;
        state.slashes.clear();
        state.soft = !on;
        endSwarm(player, state);
        modify(player, Attributes.ARMOR, SuitTuning.ARMOR, on);
        modify(player, Attributes.ARMOR_TOUGHNESS, SuitTuning.TOUGHNESS, on);
        modify(player, Attributes.KNOCKBACK_RESISTANCE, SuitTuning.KNOCKBACK_RESISTANCE, on);
        modify(player, Attributes.ATTACK_DAMAGE, SuitTuning.PUNCH_DAMAGE, on);
        modify(player, NeoForgeMod.CREATIVE_FLIGHT, 1, on);
        if (!on && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().flying = false;
        }
        player.getAbilities().setFlyingSpeed(on ? SuitTuning.FLY_SPEED : NORMAL_FLY_SPEED);
        player.onUpdateAbilities();
        sound(player, on ? SuitSounds.ASSEMBLE.get() : SuitSounds.DISSOLVE.get(), 1, 1);
        share(player);
    }

    private static void modify(Player player, Holder<Attribute> attribute, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (on) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(KairosMod.id("suit"), amount,
                    AttributeModifier.Operation.ADD_VALUE));
        } else {
            instance.removeModifier(KairosMod.id("suit"));
        }
    }

    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        State state = of(player);
        state.swarmWait = Math.max(0, state.swarmWait - 1);
        state.pulseWait = Math.max(0, state.pulseWait - 1);
        state.novaWait = Math.max(0, state.novaWait - 1);
        state.slashWait = Math.max(0, state.slashWait - 1);
        state.dashWait = Math.max(0, state.dashWait - 1);
        state.dashSafe = Math.max(0, state.dashSafe - 1);
        state.repair = Math.max(0, state.repair - 1);
        if (--state.comboLeft <= 0) {
            state.combo = 0;
        }
        if (player.onGround() && state.age > 5) {
            state.soft = false;
        }
        tickSlashes(player, state);
        if (state.guard != null) {
            tickGuard(player, state);
            return;
        }
        if (!state.on) {
            state.age++;
            state.energy = Math.min(SuitTuning.ENERGY, state.energy + SuitTuning.ENERGY_REGEN);
            return;
        }
        state.age++;
        if (!player.isAlive() || player.isSpectator() || player.tickCount % 10 == 0 && !hasCore(player)) {
            set(player, false);
            return;
        }
        if (state.age == SuitTuning.ASSEMBLE_TICKS) {
            sound(player, SuitSounds.LOCK.get(), 1, 1);
        }
        boolean busy = false;
        if (state.aim) {
            busy = tickWeapon(player, state);
        }
        if (state.shield) {
            busy = true;
            spend(player, state, SuitTuning.SHIELD_COST);
        }
        if (state.boost) {
            busy = true;
            spend(player, state, SuitTuning.BOOST_COST);
            ram(player);
        }
        if (state.slam) {
            busy = true;
            tickSlam(player, state);
        }
        if (state.swarmLeft > 0) {
            tickSwarm(player, state);
        }
        if (state.nova > 0) {
            busy = true;
            tickNova(player, state);
        }
        if (!busy) {
            state.energy = Math.min(SuitTuning.ENERGY, state.energy + SuitTuning.ENERGY_REGEN);
            // Наночастицы понемногу чинят и хозяина.
            if (player.tickCount % 40 == 0 && state.energy > 30 && player.getHealth() < player.getMaxHealth()) {
                player.heal(1);
            }
        }
        if (state.drained && state.energy >= SuitTuning.RESTART_AT) {
            state.drained = false;
        }
        if (player.tickCount % 4 == 0) {
            PacketDistributor.sendToPlayer(player, new SuitNetwork.Energy(state.energy, state.stored / SuitTuning.SHIELD_STORE));
        }
    }

    // ---------- Пушка: короткое нажатие - импульс, долгое - луч ----------

    /** Куда попадает выстрел: точка, нормаль поверхности и существо, если есть. hit = false: ушёл в небо. */
    public record Aim(Vec3 point, Vec3 normal, Entity entity, boolean hit) {}

    public static Aim aim(Player player, double range, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean wall = block.getType() != HitResult.Type.MISS;
        end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end,
                player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1, 1, 1),
                entity -> entity instanceof LivingEntity && entity.isAlive() && !(entity instanceof Player) && !(entity instanceof SuitGuard));
        if (hit != null) {
            return new Aim(hit.getLocation(), look.scale(-1), hit.getEntity(), true);
        }
        Direction side = block.getDirection();
        return new Aim(end, wall ? new Vec3(side.getStepX(), side.getStepY(), side.getStepZ()) : look.scale(-1), null, wall);
    }

    private static void weapon(ServerPlayer player, State state, boolean use) {
        if (state.aim == use) {
            return;
        }
        if (use) {
            state.aim = true;
            state.shield = false;
            state.held = 0;
        } else {
            boolean tap = state.aim && !state.charge && !state.fire && !state.drained && !state.slam;
            state.aim = state.charge = state.fire = false;
            if (tap) {
                pulse(player, state);
            }
        }
        share(player);
    }

    private static boolean tickWeapon(ServerPlayer player, State state) {
        state.held++;
        if (state.held == SuitTuning.TAP_TICKS) {
            state.charge = true;
            sound(player, SuitSounds.CHARGE.get(), 1, 1);
            share(player);
        } else if (state.held == SuitTuning.TAP_TICKS + SuitTuning.BEAM_CHARGE) {
            state.charge = false;
            state.fire = true;
            sound(player, SuitSounds.IGNITE.get(), 1, 1);
            share(player);
        }
        if (!state.fire) {
            return state.charge;
        }
        int burning = state.held - SuitTuning.TAP_TICKS - SuitTuning.BEAM_CHARGE;
        float power = Math.min(1, burning / (float) SuitTuning.BEAM_GROW);
        spend(player, state, SuitTuning.BEAM_COST + (SuitTuning.BEAM_COST_FULL - SuitTuning.BEAM_COST) * power);
        if (state.fire && burning % SuitTuning.BEAM_INTERVAL == 0
                && aim(player, SuitTuning.BEAM_RANGE, 1).entity() instanceof LivingEntity target) {
            strike(player, target, SuitTuning.BEAM_DAMAGE + (SuitTuning.BEAM_DAMAGE_FULL - SuitTuning.BEAM_DAMAGE) * power);
            target.igniteForSeconds(3);
        }
        return true;
    }

    private static void pulse(ServerPlayer player, State state) {
        if (state.pulseWait > 0) {
            return;
        }
        state.pulseWait = SuitTuning.PULSE_COOLDOWN;
        Vec3 look = player.getViewVector(1);
        Aim aim = aim(player, SuitTuning.PULSE_RANGE, 1);
        if (aim.entity() instanceof LivingEntity target) {
            strike(player, target, SuitTuning.PULSE_DAMAGE);
            shove(target, look, SuitTuning.PULSE_PUSH);
        }
        if (aim.hit()) {
            for (Mob mob : enemies(player, aim.point(), SuitTuning.PULSE_BLAST)) {
                if (mob != aim.entity()) {
                    strike(player, mob, SuitTuning.PULSE_DAMAGE * 0.5F);
                    shove(mob, away(aim.point(), mob), SuitTuning.PULSE_PUSH * 0.7);
                }
            }
        }
        sound(player, SuitSounds.PULSE.get(), 1, 0.95F + player.getRandom().nextFloat() * 0.1F);
        fx(player, SuitNetwork.FX_PULSE, aim.point(), aim.normal(), aim.hit() ? 1 : 0);
        spend(player, state, SuitTuning.PULSE_COST);
    }

    // ---------- Общее для ударов ----------

    private static void strike(ServerPlayer player, LivingEntity target, float damage) {
        target.invulnerableTime = 0; // бьём часто, обычная пауза между ударами мешает
        target.hurt(player.damageSources().playerAttack(player), damage);
    }

    /** Удары по площади не задевают мирных: только монстров и тех, кто уже напал. */
    static List<Mob> enemies(ServerPlayer player, Vec3 at, double range) {
        return new ArrayList<>(player.level().getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(range, range, range),
                mob -> mob.isAlive() && (mob instanceof Enemy || mob.getTarget() == player) && mob.distanceToSqr(at) <= (range + 1) * (range + 1)));
    }

    private static Vec3 away(Vec3 from, Entity target) {
        Vec3 d = target.position().subtract(from);
        return new Vec3(d.x, 0, d.z).lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : new Vec3(d.x, 0, d.z).normalize();
    }

    private static void shove(LivingEntity target, Vec3 way, double force) {
        target.setDeltaMovement(target.getDeltaMovement().add(way.x * force, 0.18 + 0.22 * force, way.z * force));
        target.hurtMarked = true;
    }

    // ---------- Рой ----------

    private static void swarm(ServerPlayer player, State state) {
        if (state.swarmLeft > 0) { // второе нажатие зовёт рой домой
            endSwarm(player, state);
            return;
        }
        if (state.swarmWait > 0) {
            tell(player, "message.kairossuit.swarm_wait");
            return;
        }
        if (state.energy < SuitTuning.SWARM_COST) {
            tell(player, "message.kairossuit.low_energy");
            return;
        }
        state.swarmLeft = SuitTuning.SWARM_TICKS;
        state.brought.clear();
        for (int i = 0; i < state.squads.length; i++) {
            state.squads[i] = new Squad();
            state.squads[i].wait = 14 + i * 2; // сначала рой собирается вокруг хозяина
        }
        spend(player, state, SuitTuning.SWARM_COST);
        sound(player, SuitSounds.SWARM_ON.get(), 1, 1);
        shareSwarm(player, state);
    }

    private static void shareSwarm(ServerPlayer player, State state) {
        List<Integer> targets = new ArrayList<>();
        int carry = 0;
        for (int i = 0; i < state.squads.length; i++) {
            Squad squad = state.squads[i];
            targets.add(squad == null || state.swarmLeft <= 0 ? -1 : squad.target());
            if (squad != null && !squad.cargo.isEmpty()) {
                carry |= 1 << i;
            }
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SuitNetwork.Swarm(player.getId(), state.swarmLeft, carry, targets));
    }

    private static void endSwarm(ServerPlayer player, State state) {
        if (state.swarmLeft > 0) {
            state.swarmLeft = 0;
            state.swarmWait = SuitTuning.SWARM_COOLDOWN;
            for (Squad squad : state.squads) {
                squad.free(0); // недонесённое просто упадёт на землю
            }
            state.brought.clear();
            shareSwarm(player, state);
        }
    }

    /** Каждая стая живёт сама: враги важнее, потом добыча, потом помощь соседней стае. */
    private static void tickSwarm(ServerPlayer player, State state) {
        if (state.swarmLeft == 1) {
            endSwarm(player, state);
            return;
        }
        state.swarmLeft--;
        boolean changed = false;
        List<Mob> enemies = null;
        List<Entity> loot = null;
        for (Squad squad : state.squads) {
            if (squad.prey != null) {
                changed |= hunt(player, squad);
                continue;
            }
            if (squad.find != null) {
                changed |= fetch(player, state, squad);
                continue;
            }
            if (--squad.wait > 0) {
                continue;
            }
            squad.wait = 5;
            if (enemies == null) { // ищем один раз на все стаи
                enemies = enemies(player, player.position(), SuitTuning.SWARM_RANGE);
                enemies.removeIf(mob -> !player.hasLineOfSight(mob));
                enemies.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
                loot = loot(player, state);
            }
            Mob prey = free(state, enemies, 1);
            Entity find = prey == null && !loot.isEmpty() ? loot.get(0) : null;
            if (prey == null && find == null) {
                prey = free(state, enemies, SuitTuning.SWARM_SHARE);
            }
            if (prey != null) {
                squad.prey = prey;
                squad.wait = SuitTuning.SWARM_TRAVEL;
                changed = true;
            } else if (find != null) {
                squad.find = find;
                squad.wait = SuitTuning.SWARM_TRAVEL;
                // Соседние предметы достанутся этой же стае.
                Vec3 at = find.position();
                loot.removeIf(item -> item.distanceToSqr(at) <= sq(SuitTuning.LOOT_GRAB));
                changed = true;
            }
        }
        if (changed) {
            shareSwarm(player, state);
        }
    }

    /** Ближайший враг, на котором сидит меньше стай, чем limit. */
    private static Mob free(State state, List<Mob> enemies, int limit) {
        for (Mob mob : enemies) {
            int busy = 0;
            for (Squad squad : state.squads) {
                busy += squad.prey == mob ? 1 : 0;
            }
            if (busy < limit) {
                return mob;
            }
        }
        return null;
    }

    /** true, если стая освободилась. */
    private static boolean hunt(ServerPlayer player, Squad squad) {
        LivingEntity prey = squad.prey;
        if (!prey.isAlive() || prey.level() != player.level() || prey.distanceToSqr(player) > sq(SuitTuning.SWARM_RANGE * 1.6)) {
            if (!prey.isAlive()) {
                fx(player, SuitNetwork.FX_SCATTER, prey.position().add(0, prey.getBbHeight() * 0.5, 0), Vec3.ZERO, 1);
            }
            squad.free(2);
            return true;
        }
        if (--squad.wait <= 0) {
            squad.wait = SuitTuning.SWARM_BITE;
            strike(player, prey, SuitTuning.SWARM_DAMAGE);
            // Облепленный враг почти не может идти.
            prey.setDeltaMovement(prey.getDeltaMovement().scale(0.2));
            prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false));
        }
        return false;
    }

    /** Предметы и опыт вокруг, ближние первыми. То, что игроки выбросили сами, и уже занятое не трогаем. */
    private static List<Entity> loot(ServerPlayer player, State state) {
        double range = SuitTuning.LOOT_RANGE;
        List<Entity> found = new ArrayList<>(player.level().getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(range, range, range),
                entity -> canTake(entity) && !state.brought.contains(entity.getId()) && entity.distanceToSqr(player) > 4));
        for (Squad squad : state.squads) {
            if (squad.find != null) {
                Vec3 at = squad.find.position();
                found.removeIf(entity -> squad.cargo.contains(entity) || squad.cargo.isEmpty() && entity.distanceToSqr(at) <= sq(SuitTuning.LOOT_GRAB));
            }
        }
        found.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)));
        return found;
    }

    private static boolean canTake(Entity entity) {
        if (!entity.isAlive()) {
            return false;
        }
        return entity instanceof ExperienceOrb
                || entity instanceof ItemEntity item && !item.hasPickUpDelay() && !(item.getOwner() instanceof Player);
    }

    /** Долететь, захватить всё рядом и принести хозяину. true, если что-то изменилось. */
    private static boolean fetch(ServerPlayer player, State state, Squad squad) {
        if (squad.cargo.isEmpty()) {
            if (!squad.find.isAlive() || squad.find.level() != player.level()) {
                squad.free(1);
                return true;
            }
            if (--squad.wait > 0) {
                return false;
            }
            Vec3 at = squad.find.position();
            squad.cargo.add(squad.find);
            for (Entity entity : player.level().getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(SuitTuning.LOOT_GRAB, SuitTuning.LOOT_GRAB, SuitTuning.LOOT_GRAB),
                    entity -> canTake(entity) && !state.brought.contains(entity.getId()))) {
                boolean taken = false;
                for (Squad other : state.squads) {
                    taken |= other.cargo.contains(entity);
                }
                if (!taken && squad.cargo.size() < SuitTuning.LOOT_CARGO) {
                    squad.cargo.add(entity);
                }
            }
            return true;
        }
        Vec3 home = player.position().add(0, 0.9, 0);
        boolean changed = false;
        for (Entity entity : List.copyOf(squad.cargo)) {
            if (!entity.isAlive() || entity.level() != player.level()) { // подобрал кто-то другой или стопки слиплись
                squad.cargo.remove(entity);
                continue;
            }
            Vec3 way = home.subtract(entity.position());
            double far = way.length();
            if (far <= 1.3) {
                squad.cargo.remove(entity);
                state.brought.add(entity.getId());
                entity.playerTouch(player); // обычный подбор: звук, статистика и проверка места остаются игре
                continue;
            }
            // Дальние куски догоняют, поэтому добыча стягивается в плотный груз.
            double speed = Math.min(far, SuitTuning.LOOT_SPEED + 0.03 * far);
            Vec3 next = entity.position().add(way.scale(speed / far));
            entity.setPos(next.x, next.y, next.z);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.resetFallDistance();
            entity.hasImpulse = true; // чтобы клиент видел движение каждый тик
        }
        if (squad.cargo.isEmpty()) {
            squad.free(1);
            return true;
        }
        if (!squad.cargo.contains(squad.find)) {
            squad.find = squad.cargo.get(0);
            changed = true;
        }
        return changed;
    }

    static double sq(double v) {
        return v * v;
    }

    // ---------- Полёт: таран, старт, метеор ----------

    private static void ram(ServerPlayer player) {
        Vec3 look = player.getViewVector(1);
        for (Mob mob : enemies(player, player.position().add(0, 1, 0).add(look), 1.6)) {
            if (mob.invulnerableTime <= 0) {
                mob.hurt(player.damageSources().playerAttack(player), SuitTuning.BOOST_RAM);
                shove(mob, look, 1.6);
                sound(player, SuitSounds.BLOCK.get(), 1, 0.7F);
            }
        }
    }

    /** С земли - рывок вверх, в воздухе - падение метеором. Само движение делает клиент хозяина. */
    private static void jump(ServerPlayer player, State state) {
        if (player.isPassenger() || player.isInWater()) {
            return;
        }
        if (player.onGround()) {
            sound(player, SuitSounds.LAUNCH.get(), 1, 1);
            fx(player, SuitNetwork.FX_LAUNCH, player.position(), Vec3.ZERO, 1);
            for (Mob mob : enemies(player, player.position(), 3)) {
                strike(player, mob, 4);
                shove(mob, away(player.position(), mob), 0.9);
            }
            return;
        }
        if (state.energy < SuitTuning.SLAM_COST) {
            tell(player, "message.kairossuit.low_energy");
            return;
        }
        spend(player, state, SuitTuning.SLAM_COST);
        state.rest();
        state.slam = true;
        state.slamAge = 0;
        state.slamTop = player.getY();
        sound(player, SuitSounds.DIVE.get(), 1, 1);
        share(player);
    }

    private static void tickSlam(ServerPlayer player, State state) {
        state.slamAge++;
        state.slamTop = Math.max(state.slamTop, player.getY());
        if (player.isInWater() || player.isPassenger() || state.slamAge > 160) {
            state.slam = false;
            share(player);
            return;
        }
        if (state.slamAge <= SuitTuning.SLAM_WINDUP || !player.onGround()) {
            return;
        }
        state.slam = false;
        double fall = Math.max(0, state.slamTop - player.getY());
        double radius = Math.min(SuitTuning.SLAM_RADIUS_MAX, SuitTuning.SLAM_RADIUS + fall * 0.16);
        float damage = (float) Math.min(SuitTuning.SLAM_DAMAGE_MAX, SuitTuning.SLAM_DAMAGE + fall * 0.8);
        Vec3 at = player.position();
        for (Mob mob : enemies(player, at, radius)) {
            double near = 1 - Math.sqrt(mob.distanceToSqr(at)) / (radius + 2);
            strike(player, mob, (float) (damage * (0.45 + 0.55 * Math.max(0, near))));
            shove(mob, away(at, mob), 0.7 + 1.1 * Math.max(0, near));
        }
        sound(player, SuitSounds.SLAM.get(), 1, 1);
        fx(player, SuitNetwork.FX_SLAM, at, Vec3.ZERO, (float) radius);
        share(player);
    }

    // ---------- Наноклинок ----------

    private static void swing(ServerPlayer player, State state) {
        int kind = state.combo;
        state.combo = (kind + 1) % 3;
        state.comboLeft = 26; // пауза дольше - серия начинается заново
        state.slashWait = SuitTuning.BLADE_COOLDOWN + (kind == 2 ? 4 : 0);
        Vec3 look = player.getViewVector(1);
        slash(player, player, player.getEyePosition(1).add(look.scale(0.7)).add(0, -0.35, 0), look, kind);
        spend(player, state, SuitTuning.BLADE_COST);
    }

    /** Отправляет дугу. who - кто махнул: сам игрок или его страж. */
    static void slash(ServerPlayer owner, LivingEntity who, Vec3 from, Vec3 dir, int kind) {
        Slash slash = new Slash();
        slash.at = from;
        slash.dir = dir;
        slash.left = slashRange(owner.level(), who, from, dir);
        slash.wide = kind == 2 ? SuitTuning.BLADE_WIDE_THIRD : SuitTuning.BLADE_WIDE;
        slash.damage = kind == 2 ? SuitTuning.BLADE_DAMAGE_THIRD : SuitTuning.BLADE_DAMAGE;
        slash.aimed = who == owner ? aim(owner, SuitTuning.BLADE_SPEED * SuitTuning.BLADE_LIFE, 1).entity() : null;
        of(owner).slashes.add(slash);
        SoundEvent sound = kind == 2 ? SuitSounds.SLASH_BIG.get() : SuitSounds.SLASH.get();
        owner.level().playSound(null, from.x, from.y, from.z, sound, SoundSource.PLAYERS, 0.9F, kind == 1 ? 1.12F : 1);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new SuitNetwork.Fx(SuitNetwork.FX_SLASH, who.getId(), from, dir, kind));
    }

    /** Сколько дуга пролетит до стены. Клиент считает так же. */
    public static double slashRange(Level level, Entity who, Vec3 from, Vec3 dir) {
        Vec3 end = from.add(dir.scale(SuitTuning.BLADE_SPEED * SuitTuning.BLADE_LIFE));
        return level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getLocation().subtract(from).length();
    }

    /** Дуга проходит сквозь врагов, каждого ранит один раз. */
    private static void tickSlashes(ServerPlayer player, State state) {
        for (Slash slash : List.copyOf(state.slashes)) {
            double step = Math.min(SuitTuning.BLADE_SPEED, slash.left);
            Vec3 middle = slash.at.add(slash.dir.scale(step / 2));
            List<LivingEntity> near = new ArrayList<>(enemies(player, middle, slash.wide + step));
            if (slash.aimed instanceof LivingEntity target && target.isAlive()) {
                near.add(target);
            }
            for (LivingEntity target : near) {
                Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(slash.at);
                double ahead = to.dot(slash.dir);
                double body = target.getBbWidth() * 0.5;
                Vec3 off = to.subtract(slash.dir.scale(ahead));
                double flat = Math.sqrt(off.x * off.x + off.z * off.z);
                if (ahead > -1 - body && ahead < step + 0.6 + body && flat < slash.wide + body
                        && Math.abs(off.y) < 1.1 + target.getBbHeight() * 0.5 && slash.hit.add(target.getId())) {
                    strike(player, target, slash.damage);
                    shove(target, slash.dir, 0.35);
                    fx(player, SuitNetwork.FX_CUT, target.position().add(0, target.getBbHeight() * 0.6, 0), slash.dir, 1);
                }
            }
            slash.at = slash.at.add(slash.dir.scale(step));
            slash.left -= SuitTuning.BLADE_SPEED;
            if (slash.left <= 0) {
                state.slashes.remove(slash);
            }
        }
    }

    // ---------- Костюм-страж ----------

    /** Снять костюм и отправить его драться. */
    private static void release(ServerPlayer player) {
        SuitGuard guard = KairosMod.GUARD.get().create(player.level());
        if (guard == null) {
            return;
        }
        Vec3 look = player.getViewVector(1);
        guard.moveTo(player.getX() + look.x * 1.6, player.getY() + 0.3, player.getZ() + look.z * 1.6, player.getYRot(), 0);
        if (!player.level().noCollision(guard, guard.getBoundingBox())) {
            guard.moveTo(player.getX(), player.getY() + 0.1, player.getZ(), player.getYRot(), 0);
        }
        guard.serve(player);
        set(player, false);
        of(player).guard = guard;
        player.level().addFreshEntity(guard);
        // Самого стража клиент ещё не знает, поэтому частицы летят просто в точку.
        fx(player, SuitNetwork.FX_FLOW, player.position().add(0, 1.1, 0), guard.position().add(0, 1.1, 0), 2);
        tell(player, "message.kairossuit.guard_out");
    }

    /** Костюм возвращается и собирается на хозяине. */
    private static void recall(ServerPlayer player, State state) {
        SuitGuard guard = state.guard;
        state.guard = null;
        if (guard != null && guard.isAlive()) {
            fx(player, SuitNetwork.FX_FLOW, guard.position().add(0, 1.1, 0), Vec3.ZERO, 1);
            guard.leave();
        }
        if (player.isAlive() && !player.isSpectator() && hasCore(player)) {
            set(player, true);
        }
    }

    private static void tickGuard(ServerPlayer player, State state) {
        SuitGuard guard = state.guard;
        if (guard.isRemoved() || guard.level() != player.level() || !player.isAlive() || player.isSpectator()
                || player.tickCount % 10 == 0 && !hasCore(player)) {
            state.guard = null;
            guard.discard();
            return;
        }
        state.energy -= SuitTuning.GUARD_COST;
        if (state.energy <= 0) {
            state.energy = 0;
            state.drained = true;
            tell(player, "message.kairossuit.drained");
            recall(player, state);
        } else if (player.tickCount % 4 == 0) {
            PacketDistributor.sendToPlayer(player, new SuitNetwork.Energy(state.energy, 0));
        }
    }

    static void guardBroken(ServerPlayer player, SuitGuard guard) {
        State state = of(player);
        if (state.guard == guard) {
            state.guard = null;
            state.repair = SuitTuning.GUARD_REPAIR;
            sound(player, SuitSounds.DISSOLVE.get(), 1, 0.8F);
            tell(player, "message.kairossuit.guard_broken");
        }
    }

    static void guardPulse(ServerPlayer owner, SuitGuard guard, LivingEntity target, Vec3 aim) {
        strike(owner, target, SuitTuning.GUARD_PULSE);
        shove(target, aim, 0.5);
        guard.level().playSound(null, guard.getX(), guard.getY(), guard.getZ(), SuitSounds.PULSE.get(), SoundSource.PLAYERS, 0.7F, 1.15F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(guard, new SuitNetwork.Fx(SuitNetwork.FX_PULSE, guard.getId(),
                target.position().add(0, target.getBbHeight() * 0.5, 0), aim.scale(-1), 1));
    }

    // ---------- Сверхновая ----------

    private static void startNova(ServerPlayer player, State state) {
        if (state.novaWait > 0) {
            player.displayClientMessage(Component.translatable("message.kairossuit.nova_wait", state.novaWait / 20 + 1), true);
            return;
        }
        if (state.energy < SuitTuning.NOVA_COST) {
            tell(player, "message.kairossuit.low_energy");
            return;
        }
        state.rest();
        endSwarm(player, state);
        state.nova = 1;
        state.novaWait = SuitTuning.NOVA_COOLDOWN;
        sound(player, SuitSounds.NOVA_CHARGE.get(), 1, 1);
        fx(player, SuitNetwork.FX_NOVA_START, player.position(), Vec3.ZERO, 1);
        share(player);
        spend(player, state, SuitTuning.NOVA_COST - 0.01F);
    }

    /** Где горит звезда: над головой хозяина. */
    public static Vec3 star(Vec3 feet) {
        return feet.add(0, 3.1, 0);
    }

    private static void tickNova(ServerPlayer player, State state) {
        state.nova++;
        int charge = state.nova - SuitTuning.NOVA_RISE;
        if (charge < 0) {
            return;
        }
        Vec3 core = star(player.position());
        double radius = SuitTuning.NOVA_RADIUS;
        if (charge < SuitTuning.NOVA_CHARGE) { // звезда затягивает врагов
            for (Mob mob : enemies(player, player.position(), radius)) {
                Vec3 to = player.position().subtract(mob.position());
                double far = Math.sqrt(to.x * to.x + to.z * to.z);
                if (far > 2) {
                    mob.setDeltaMovement(mob.getDeltaMovement().scale(0.6).add(to.x / far * 0.16, 0, to.z / far * 0.16));
                    mob.hurtMarked = true;
                }
            }
            return;
        }
        state.nova = 0;
        for (Mob mob : enemies(player, core, radius)) {
            double near = Math.max(0, 1 - Math.sqrt(mob.distanceToSqr(core)) / (radius + 2));
            strike(player, mob, (float) (SuitTuning.NOVA_DAMAGE * (0.4 + 0.6 * near)));
            mob.igniteForSeconds(5);
            shove(mob, away(core, mob), 1 + 1.6 * near);
        }
        sound(player, SuitSounds.NOVA.get(), 1, 1);
        fx(player, SuitNetwork.FX_NOVA, core, Vec3.ZERO, (float) radius);
        share(player);
    }

    // ---------- Щит и защита ----------

    private static void shield(ServerPlayer player, State state, boolean use) {
        if (state.shield == use) {
            return;
        }
        state.shield = use;
        if (use) {
            state.aim = state.charge = state.fire = false;
            sound(player, SuitSounds.SHIELD_ON.get(), 1, 1);
        } else {
            release(player, state);
        }
        share(player);
    }

    /** Отпустил щит: всё, что он впитал, уходит вперёд волной. */
    private static void release(ServerPlayer player, State state) {
        float stored = state.stored;
        state.stored = 0;
        if (stored < SuitTuning.SHIELD_RELEASE_FROM) {
            return;
        }
        float power = Math.min(1, stored / SuitTuning.SHIELD_STORE);
        Vec3 look = player.getViewVector(1);
        Vec3 from = player.position().add(0, 1.2, 0);
        for (Mob mob : enemies(player, from, SuitTuning.SHIELD_RELEASE_RANGE)) {
            Vec3 to = mob.position().add(0, mob.getBbHeight() * 0.5, 0).subtract(from);
            if (to.normalize().dot(look) > 0.35) {
                strike(player, mob, 4 + stored * 0.7F);
                shove(mob, look, 1 + 1.6 * power);
            }
        }
        sound(player, SuitSounds.RELEASE.get(), 1, 1.15F - 0.3F * power);
        fx(player, SuitNetwork.FX_RELEASE, from, look, power);
    }

    static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()) {
            return;
        }
        State state = of(player);
        DamageSource source = event.getSource();
        // В рывке и пока горит звезда хозяина не достать.
        if ((state.dashSafe > 0 || state.nova > 0) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        Vec3 from = source.getSourcePosition();
        if (!state.shield || from == null || source.is(DamageTypeTags.BYPASSES_SHIELD)) {
            return;
        }
        // Энергощит стоит спереди и прикрывает примерно половину круга.
        Vec3 look = player.getViewVector(1);
        Vec3 to = from.subtract(player.position().add(0, 1.2, 0));
        if (to.x * look.x + to.z * look.z < 0) {
            return;
        }
        event.setCanceled(true);
        state.stored = Math.min(SuitTuning.SHIELD_STORE, state.stored + event.getAmount());
        float power = Math.min(1, 0.3F + event.getAmount() / 16);
        sound(player, SuitSounds.BLOCK.get(), 0.7F + 0.3F * power, 1.2F - 0.35F * power);
        fx(player, SuitNetwork.FX_BLOCK, to.normalize(), new Vec3(state.stored / SuitTuning.SHIELD_STORE, 0, 0), power);
        spend(player, state, SuitTuning.SHIELD_COST_PER_HIT + event.getAmount() * SuitTuning.SHIELD_COST_PER_DAMAGE);
    }

    static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && (of(player).on || of(player).soft)) {
            of(player).soft = false;
            event.setCanceled(true);
        }
    }

    private static void spend(ServerPlayer player, State state, float amount) {
        state.energy -= amount;
        if (state.energy <= 0) {
            boolean guarded = state.shield;
            boolean diving = state.slam;
            state.energy = 0;
            state.drained = true;
            state.rest();
            state.slam = diving; // начатое падение всё равно закончится ударом
            if (guarded) {
                release(player, state);
            }
            endSwarm(player, state);
            sound(player, SuitSounds.EMPTY.get(), 1, 0.8F);
            tell(player, "message.kairossuit.drained");
            share(player);
        }
    }

    // ---------- Связь и события ----------

    private static void share(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new SuitNetwork.Seen(player.getId(), of(player).flags()));
    }

    private static void fx(ServerPlayer player, int what, Vec3 a, Vec3 b, float size) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SuitNetwork.Fx(what, player.getId(), a, b, size));
    }

    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher
                && of(target).on) {
            PacketDistributor.sendToPlayer(watcher, new SuitNetwork.Seen(target.getId(), of(target).flags()));
        }
    }

    // Клиент при смене измерения создаёт игрока заново, поэтому состояние нужно прислать ещё раз.
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && of(player).on) {
            share(player);
            player.onUpdateAbilities();
        }
    }

    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // На случай аварийного выхода в костюме: возвращаем обычную скорость полёта.
        if (event.getEntity().getAbilities().getFlyingSpeed() == SuitTuning.FLY_SPEED) {
            event.getEntity().getAbilities().setFlyingSpeed(NORMAL_FLY_SPEED);
            event.getEntity().onUpdateAbilities();
        }
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SuitGuard guard = of(player).guard;
            of(player).guard = null;
            if (guard != null) {
                guard.discard();
            }
            set(player, false);
        }
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private Suit() {}
}
