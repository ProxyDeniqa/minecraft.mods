package dev.proxydeniqa.gnomon.boss;

import dev.proxydeniqa.gnomon.Gnomon;
import dev.proxydeniqa.gnomon.ModEntities;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A scripted boss: walks to its target, picks a move, plays its animation and runs the hit script of that move. */
public class BossEntity extends Monster {
    private static final int INTRO = 60;
    private static final int STAGGER = 40;
    private static final int TRANSFORM = 80;
    private static final int DEATH = 66;
    /** "name#sequence", so that the same move played twice in a row still restarts on the client. */
    private static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.STRING);

    public final BossKind kind;
    private final ServerBossEvent bar;
    private Attack attack;
    private int attackTime;
    private int cooldown = 20;
    private int locked;
    private int phase = 1;
    private int sequence;
    private int lastPick = -1;
    private boolean introduced;
    private boolean transforming;
    private Vec3 home;

    // client side animation state, read by the renderer
    public String clientAnim = "";
    public String previousAnim = "";
    public int animStart;
    public int previousStart;

    public BossEntity(EntityType<? extends BossEntity> type, Level level, BossKind kind) {
        super(type, level);
        this.kind = kind;
        this.bar = new ServerBossEvent(getDisplayName(), kind.bar, BossBarOverlay.NOTCHED_10);
        this.xpReward = 300;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(BossKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 6)
                .add(Attributes.STEP_HEIGHT, kind.giant ? 3 : 1.1).add(Attributes.SAFE_FALL_DISTANCE, 100);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANIM, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ANIM.equals(key) && level().isClientSide) {
            String raw = entityData.get(ANIM);
            previousAnim = clientAnim;
            previousStart = animStart;
            clientAnim = raw.isEmpty() ? "" : raw.substring(0, raw.indexOf('#'));
            animStart = tickCount;
        }
    }

    private void play(String anim) {
        entityData.set(ANIM, anim + "#" + ++sequence);
    }

    public int phase() {
        return phase;
    }

    private boolean inTower() {
        return level().dimension().location().equals(Gnomon.id("tower"));
    }

    // ------------------------------------------------------------------ behaviour
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) home = position();
        if (!introduced) {
            introduced = true;
            int players = Math.max(1, victims(48).size());
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1000, getMaxHealth() * (1 + 0.4 * (Math.min(5, players) - 1))));
            setHealth(getMaxHealth());
            locked = INTRO;
            play("intro");
            sound(kind == BossKind.DRAGON ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.WITHER_SPAWN, 1.5F, kind.giant ? 0.7F : 1.4F);
        }
        bar.setProgress(getHealth() / getMaxHealth());
        // giants would hang on pillars, so inside the tower they are kept on the arena floor by hand
        boolean guided = kind.giant && inTower();
        noPhysics = guided;
        setNoGravity(guided);
        if (guided) setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
        stayInArena(guided);

        if (locked > 0) {
            locked--;
            stop();
            if (locked == 0) {
                if (transforming) {
                    becomeColossus();
                    return;
                }
                play("");
                cooldown = 10;
            }
            return;
        }
        if (phase == 1 && getHealth() < getMaxHealth() / 2) {
            phase = 2;
            attack = null;
            transforming = kind == BossKind.GORAN;
            locked = transforming ? TRANSFORM : STAGGER;
            play(transforming ? "transform" : "stagger");
            sound(transforming ? SoundEvents.BELL_RESONATE : SoundEvents.WITHER_HURT, 3F, 0.6F);
            return;
        }
        Player target = target();
        if (attack != null) {
            attackTime++;
            if (attackTime == 1 || attackTime % 2 == 0) stop();
            attack.script().tick(this, attackTime);
            if (attackTime >= attack.length()) {
                attack = null;
                play("");
                cooldown = phase == 1 ? 22 + random.nextInt(14) : 9 + random.nextInt(8);
            }
            return;
        }
        if (target == null) {
            stop();
            return;
        }
        faceTarget(kind.giant ? 6 : 14);
        double distance = flat(target.position().subtract(position())).length() - kind.width / 2;
        if (distance > kind.reach) {
            Vec3 step = forward(0).scale(kind.speed * (phase == 1 ? 1 : 1.25));
            setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        } else {
            stop();
        }
        if (--cooldown <= 0) choose(distance);
    }

    private void choose(double distance) {
        List<Attack> all = kind.attacks();
        int best = -1;
        int seen = 0;
        for (int i = 0; i < all.size(); i++) {
            Attack a = all.get(i);
            if (a.phase() > phase || distance < a.minRange() || distance > a.maxRange() || (i == lastPick && all.size() > 2)) continue;
            if (random.nextInt(++seen) == 0) best = i;
        }
        if (best >= 0) begin(best);
        else cooldown = 5;
    }

    /** Starts move number {@code index}; also used by the self-test. */
    public void begin(int index) {
        lastPick = index;
        attack = kind.attacks().get(index);
        attackTime = 0;
        play(attack.anim());
    }

    private void stayInArena(boolean guided) {
        if (!inTower()) return;
        double limit = kind.giant ? 15.5 : 21;
        double x = getX() - 0.5;
        double z = getZ() - 0.5;
        double r = Math.sqrt(x * x + z * z);
        double k = r > limit ? limit / r : 1;
        double nx = x * k + 0.5;
        double nz = Math.min(z * k + 0.5, kind.giant ? 11 : 15.5);
        if (k < 1 || nz < getZ() || (guided && getY() != home.y)) setPos(nx, guided ? home.y : getY(), nz);
    }

    private void becomeColossus() {
        ServerLevel level = (ServerLevel) level();
        BossEntity giant = ModEntities.BOSSES.get(BossKind.COLOSSUS).get().create(level);
        if (giant != null) {
            giant.moveTo(getX(), getY(), getZ(), getYRot(), 0);
            getTags().forEach(giant::addTag);
            level.addFreshEntity(giant);
        }
        ring("ring_bell", 0.6, 22, 8, 1.6);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 3, getZ(), 6, 2, 3, 2, 0);
        sound(SoundEvents.BELL_BLOCK, 8F, 0.3F);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean absolute = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!absolute && (transforming || (!introduced || locked > 0 && phase == 1))) return false;
        if (!absolute && source.getEntity() == this) return false;
        return super.hurt(source, absolute ? amount : Math.min(amount, getMaxHealth() * 0.08F));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            attack = null;
            play("death");
            bar.setProgress(0);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) return;
        setDeltaMovement(Vec3.ZERO);
        if (deathTime > DEATH - 26 && deathTime % 3 == 0) dust(ParticleTypes.END_ROD, 14, kind.width * 0.7);
        if (deathTime >= DEATH && !isRemoved()) {
            dust(ParticleTypes.EXPLOSION, 8, kind.width * 0.6);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ tools for the scripts
    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    private static boolean valid(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private Player target() {
        return victims(64).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public List<Player> victims(double range) {
        double vertical = Math.max(14, kind.height + 4);
        return level().getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(range, vertical, range), BossEntity::valid);
    }

    public Vec3 forward(double offset) {
        return Vec3.directionFromRotation(0, getYRot() + (float) offset);
    }

    public Vec3 ahead(double distance, double offset) {
        return position().add(forward(offset).scale(distance));
    }

    public Vec3 lead(Player p, double ticks) {
        Vec3 v = flat(p.getDeltaMovement()).scale(ticks);
        return new Vec3(p.getX() + v.x, getY(), p.getZ() + v.z);
    }

    public Vec3 randomSpot(double radius) {
        double a = random.nextDouble() * Math.PI * 2;
        double r = Math.sqrt(random.nextDouble()) * radius;
        Vec3 centre = inTower() ? new Vec3(0.5, getY(), 0.5) : position();
        return centre.add(Math.cos(a) * r, 0, Math.min(14, Math.sin(a) * r));
    }

    public void faceTarget(float maxTurn) {
        Player p = target();
        if (p == null) return;
        float wanted = (float) (Mth.atan2(p.getZ() - getZ(), p.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
        float yaw = Mth.approachDegrees(getYRot(), wanted, maxTurn);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    public void lunge(double speed) {
        Vec3 v = forward(0).scale(speed);
        setDeltaMovement(v.x, getDeltaMovement().y, v.z);
    }

    /** Slow drift towards the target without turning. */
    public void creep(double speed) {
        Player p = target();
        if (p == null) return;
        Vec3 v = flat(p.position().subtract(position())).normalize().scale(speed);
        setDeltaMovement(v.x, getDeltaMovement().y, v.z);
    }

    private void stop() {
        setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
    }

    private void strike(Player p, float damage, double knock, Vec3 from) {
        if (p.hurt(damageSources().mobAttack(this), damage) && knock > 0) {
            Vec3 away = flat(p.position().subtract(from));
            push(p, (away.lengthSqr() < 1e-4 ? forward(0) : away.normalize()).scale(knock).add(0, 0.25 + knock * 0.12, 0));
        }
    }

    public void push(Player p, Vec3 v) {
        p.push(v.x, v.y, v.z);
        p.hurtMarked = true;
    }

    public void area(Vec3 at, double radius, float damage, double knock) {
        for (Player p : victims(40)) {
            if (flat(p.position().subtract(at)).length() <= radius + 0.3 && Math.abs(p.getY() - at.y) < 3.5) strike(p, damage, knock, at);
        }
    }

    public void cone(double range, double halfAngle, float damage, double knock) {
        double cos = Math.cos(Math.toRadians(halfAngle));
        for (Player p : victims(range + kind.width)) {
            Vec3 to = flat(p.position().subtract(position()));
            double d = to.length() - kind.width / 2;
            if (d <= range && (d < 0.4 || to.normalize().dot(forward(0)) >= cos) && Math.abs(p.getY() - getY()) < 4) strike(p, damage, knock, position());
        }
    }

    public void effectNear(double radius, Holder<MobEffect> effect, int time, int level) {
        effectNear(position(), radius, effect, time, level);
    }

    public void effectNear(Vec3 at, double radius, Holder<MobEffect> effect, int time, int level) {
        for (Player p : victims(40)) if (p.position().distanceTo(at) <= radius) p.addEffect(new MobEffectInstance(effect, time, level));
    }

    public void sound(SoundEvent s, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 1, getZ(), s, getSoundSource(), volume, pitch);
    }

    public void dust(ParticleOptions p, int count, double spread) {
        ((ServerLevel) level()).sendParticles(p, getX(), getY() + kind.height * 0.35, getZ(), count, spread, kind.height * 0.2, spread, 0.03);
    }

    public void trail(ParticleOptions p, Vec3 to) {
        Vec3 from = position().add(0, 1.2, 0);
        for (int i = 0; i <= 24; i++) {
            Vec3 q = from.lerp(to, i / 24.0);
            ((ServerLevel) level()).sendParticles(p, q.x, q.y, q.z, 2, 0.08, 0.08, 0.08, 0);
        }
    }

    public void debris(Vec3 at, int count) {
        BlockState ground = level().getBlockState(net.minecraft.core.BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!ground.isAir()) ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.3, at.z, count, 1.8, 0.4, 1.8, 0.2);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.2, at.z, count / 8, 1.6, 0.1, 1.6, 0.02);
    }

    private FxEntity fx(String model, Vec3 at, float yaw) {
        FxEntity fx = new FxEntity(ModEntities.FX.get(), level());
        fx.setup(this, model, at, yaw);
        getTags().stream().filter(t -> t.startsWith("gn.e")).forEach(fx::addTag);
        return fx;
    }

    /** A slash trail that hangs in front of the boss; damage comes from the script. */
    public void slash(String season, double offset, float scale) {
        level().addFreshEntity(fx(season, position().add(0, kind.height * 0.45, 0), getYRot() + (float) offset).trail(9, scale));
    }

    public void shootSlash(String season, double speed, float damage, double offset) {
        level().addFreshEntity(fx(season, ahead(1, offset).add(0, 0.9, 0), getYRot() + (float) offset).projectile(forward(offset).scale(speed), 40, 0.8F, damage, 2.0));
    }

    public void shootSlash(String season, double speed, float damage) {
        shootSlash(season, speed, damage, 0);
    }

    public void shoot(String model, Vec3 from, Vec3 velocity, float scale, float damage, double radius) {
        level().addFreshEntity(fx(model, from, getYRot()).projectile(velocity, 70, scale, damage, radius).falling(0.022));
    }

    /** Ballistic velocity towards the target with random spread in degrees. */
    public Vec3 spread(double speed, double degrees) {
        Player p = target();
        Vec3 goal = p == null ? ahead(8, 0) : p.position();
        double d = Math.max(3, flat(goal.subtract(position())).length());
        double time = d / speed;
        double start = kind == BossKind.COLOSSUS ? 6 : 4.4;
        double up = (goal.y + 0.5 - (getY() + start)) / time + 0.011 * time;
        Vec3 dir = flat(goal.subtract(position())).normalize().yRot((float) Math.toRadians((random.nextDouble() - 0.5) * 2 * degrees));
        return new Vec3(dir.x * speed, up, dir.z * speed);
    }

    public void serpent(double offset) {
        level().addFreshEntity(fx("serpent", ahead(1.5, offset).add(0, 0.6, 0), getYRot() + (float) offset).projectile(forward(offset).scale(0.42), 110, 1.1F, 9, 1.5).homing(target(), 3.2F));
    }

    public void mark(Vec3 at, int time, float radius) {
        level().addFreshEntity(fx("target", at.add(0, 0.03, 0), 0).trail(time, radius));
    }

    public void spike(String model, Vec3 at, int delay, int life, float scale, float damage, double radius) {
        spike(model, at, delay, life, scale, damage, radius, 0.45);
    }

    public void spike(String model, Vec3 at, int delay, int life, float scale, float damage, double radius, double lift) {
        if (inTower() && (at.x * at.x + at.z * at.z > 24 * 24 || at.z > 16)) return;
        mark(at, delay, (float) radius);
        level().addFreshEntity(fx(model, at, random.nextFloat() * 360).eruption(delay, delay + life, scale, damage, radius, lift));
    }

    public void ring(String model, double speed, double maxRadius, float damage, double knock) {
        level().addFreshEntity(fx(model, position().add(0, 0.06, 0), 0).ring(speed, maxRadius, damage, knock));
    }

    public void meteor(Vec3 at) {
        mark(at, 24, 2.6F);
        level().addFreshEntity(fx("eclipse_orb", at.add(0, 22, 0), 0).projectile(new Vec3(0, -0.92, 0), 26, 1.5F, 13, 2.6));
    }

    public void breathe(double sweep) {
        Vec3 mouth = position().add(forward(0).scale(4.6)).add(0, 4.2, 0);
        for (int i = 0; i < 2; i++) {
            Vec3 dir = forward(sweep + (random.nextDouble() - 0.5) * 16);
            level().addFreshEntity(fx("flame", mouth, getYRot()).projectile(dir.scale(0.85).add(0, -0.27 + random.nextDouble() * 0.05, 0), 26, 1.0F + random.nextFloat() * 0.6F, 8, 1.4));
        }
    }

    // ------------------------------------------------------------------ housekeeping
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase);
        tag.putBoolean("Introduced", introduced);
        if (home != null) tag.putDouble("HomeY", home.y);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) phase = Math.max(1, tag.getInt("Phase"));
        introduced = tag.getBoolean("Introduced");
        if (tag.contains("HomeY")) home = new Vec3(getX(), tag.getDouble("HomeY"), getZ());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(kind.giant ? 9 : 4);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind.giant ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind.giant ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.WITHER_DEATH;
    }
}
