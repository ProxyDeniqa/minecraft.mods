package dev.proxydeniqa.gnomon.boss;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Slash trails, eruptions, projectiles and shock rings. Short-lived, never saved. */
public class FxEntity extends Entity {
    public static final int TRAIL = 0;
    public static final int ERUPTION = 1;
    public static final int PROJECTILE = 2;
    public static final int RING = 3;

    private static final EntityDataAccessor<String> MODEL = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> VELOCITY = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.VECTOR3);

    /** Client only: how hard the camera shakes right now. Read and faded by the client. */
    public static float shake;

    private BossEntity owner;
    private float damage;
    private double radius;
    private double knock;
    private double gravity;
    private Player prey;
    private float turn;
    private final Set<UUID> hit = new HashSet<>();

    public FxEntity(EntityType<? extends FxEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MODEL, "ring").define(MODE, TRAIL).define(LIFE, 20).define(DELAY, 0).define(SIZE, 1F).define(VELOCITY, new Vector3f());
    }

    void setup(BossEntity owner, String model, Vec3 at, float yaw) {
        this.owner = owner;
        entityData.set(MODEL, model);
        moveTo(at.x, at.y, at.z, yaw, 0);
    }

    FxEntity trail(int life, float size) {
        entityData.set(LIFE, life);
        entityData.set(SIZE, size);
        return this;
    }

    FxEntity eruption(int delay, int life, float size, float damage, double radius, double lift) {
        entityData.set(MODE, ERUPTION);
        entityData.set(DELAY, delay);
        this.damage = damage;
        this.radius = radius;
        this.knock = lift;
        return trail(life, size);
    }

    FxEntity projectile(Vec3 velocity, int life, float size, float damage, double radius) {
        entityData.set(MODE, PROJECTILE);
        entityData.set(VELOCITY, velocity.toVector3f());
        this.damage = damage;
        this.radius = radius;
        return trail(life, size);
    }

    FxEntity falling(double gravity) {
        this.gravity = gravity;
        return this;
    }

    FxEntity homing(Player prey, float turn) {
        this.prey = prey;
        this.turn = turn;
        return this;
    }

    FxEntity ring(double speed, double maxRadius, float damage, double knock) {
        entityData.set(MODE, RING);
        this.damage = damage;
        this.knock = knock;
        return trail((int) Math.ceil(maxRadius / speed), (float) speed);
    }

    public String model() {
        return entityData.get(MODEL);
    }

    public int mode() {
        return entityData.get(MODE);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public int delay() {
        return entityData.get(DELAY);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        int mode = mode();
        if (level().isClientSide) {
            if (mode == RING && tickCount == 1) shake = Math.max(shake, 1.6F);
            if (mode == ERUPTION && tickCount == delay()) shake = Math.max(shake, 0.35F);
        }
        if (mode == PROJECTILE) fly();
        if (level() instanceof ServerLevel level) {
            if (tickCount > life() || owner == null || (!owner.isAlive() && mode != TRAIL)) {
                discard();
                return;
            }
            if (mode == ERUPTION && tickCount == delay()) erupt(level);
            if (mode == RING) expand();
        }
    }

    private void fly() {
        Vector3f v = new Vector3f(entityData.get(VELOCITY));
        if (!level().isClientSide) {
            if (prey != null && prey.isAlive() && tickCount > 8) {
                Vec3 to = prey.position().add(0, 0.5, 0).subtract(position());
                float wanted = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
                float yaw = Mth.approachDegrees(getYRot(), wanted, turn);
                double speed = Math.sqrt(v.x * v.x + v.z * v.z);
                Vec3 dir = Vec3.directionFromRotation(0, yaw).scale(speed);
                setYRot(yaw);
                v.set((float) dir.x, (float) Mth.clamp(to.y * 0.05, -0.1, 0.1), (float) dir.z);
                entityData.set(VELOCITY, new Vector3f(v));
            }
            if (gravity != 0) {
                v.y -= (float) gravity;
                entityData.set(VELOCITY, new Vector3f(v));
            }
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (!level().isClientSide && owner != null) {
            for (Player p : near(radius + 0.4)) {
                if (hit.add(p.getUUID())) p.hurt(damageSources().mobAttack(owner), damage);
                if (!model().equals("autumn") && !model().equals("flame")) {
                    burst();
                    return;
                }
            }
            if (tickCount > 2 && getY() <= owner.getY() + 0.1 && v.y < 0) burst();
        }
    }

    private void burst() {
        for (Player p : near(radius + 0.8)) if (hit.add(p.getUUID())) p.hurt(damageSources().mobAttack(owner), damage);
        var particle = switch (model()) {
            case "serpent" -> ParticleTypes.SPLASH;
            case "ink_orb" -> ParticleTypes.SQUID_INK;
            case "molten", "flame" -> ParticleTypes.LAVA;
            default -> ParticleTypes.EXPLOSION;
        };
        ((ServerLevel) level()).sendParticles(particle, getX(), getY() + 0.4, getZ(), model().equals("eclipse_orb") ? 3 : 18, radius * 0.4, 0.3, radius * 0.4, 0.1);
        discard();
    }

    private void erupt(ServerLevel level) {
        for (Player p : near(radius + 0.3)) {
            if (p.hurt(damageSources().mobAttack(owner), damage)) {
                p.push(0, knock, 0);
                p.hurtMarked = true;
            }
        }
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 8, 0.6, 0.1, 0.6, 0.05);
    }

    private void expand() {
        double r = tickCount * size();
        for (Player p : level().getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(r + 2, 3, r + 2))) {
            double dx = p.getX() - getX();
            double dz = p.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            // jump over it
            if (Math.abs(d - r) < 0.75 && p.getY() - getY() < 0.45 && p.isAlive() && !p.isCreative() && !p.isSpectator() && hit.add(p.getUUID())
                    && p.hurt(damageSources().mobAttack(owner), damage)) {
                p.push(dx / Math.max(d, 0.1) * knock, 0.35, dz / Math.max(d, 0.1) * knock);
                p.hurtMarked = true;
            }
        }
    }

    private java.util.List<Player> near(double r) {
        return level().getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(r, r + 1.2, r), p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && Math.hypot(p.getX() - getX(), p.getZ() - getZ()) <= r);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        // both sides fly the same path; only correct a visible drift
        if (distanceToSqr(x, y, z) > 2.5) setPos(x, y, z);
        setYRot(yaw);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(mode() == RING ? 24 : 7);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
