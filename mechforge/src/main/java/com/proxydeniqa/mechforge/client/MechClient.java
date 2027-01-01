package com.proxydeniqa.mechforge.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import com.proxydeniqa.mechforge.Titan;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.core.BlockPos;
import com.mojang.blaze3d.platform.InputConstants;
import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Hook;
import com.proxydeniqa.mechforge.Limbs;
import com.proxydeniqa.mechforge.LooseLimb;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechForgeMod;
import com.proxydeniqa.mechforge.MechNetwork;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Skill;
import com.proxydeniqa.mechforge.Upgrade;
import com.proxydeniqa.mechforge.client.fx.FxHost;
import com.proxydeniqa.mechforge.client.fx.Quality;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Управление из кабины, приборы, камера и эффекты. */
@Mod(value = MechForgeMod.MODID, dist = Dist.CLIENT)
public class MechClient {
    /** Робот, чей пилот рисуется прямо сейчас, и его настоящий поворот. */
    @Nullable
    private static Mech turned;
    private static float turnedNow;
    private static float turnedWas;

    private static final KeyMapping VOICE = new KeyMapping("key.mechforge.voice", InputConstants.KEY_R, "key.categories.mechforge");
    private static final KeyMapping TAIL = new KeyMapping("key.mechforge.tail", InputConstants.KEY_X, "key.categories.mechforge");
    private static final KeyMapping WINGS = new KeyMapping("key.mechforge.wings", InputConstants.KEY_C, "key.categories.mechforge");
    private static final KeyMapping WELD = new KeyMapping("key.mechforge.weld", InputConstants.KEY_G, "key.categories.mechforge");
    private static final KeyMapping SPEAR = new KeyMapping("key.mechforge.spear", InputConstants.KEY_H, "key.categories.mechforge");
    private static final KeyMapping SONAR = new KeyMapping("key.mechforge.sonar", InputConstants.KEY_B, "key.categories.mechforge");
    private static final KeyMapping MUSIC = new KeyMapping("key.mechforge.music", InputConstants.KEY_M, "key.categories.mechforge");
    private static final KeyMapping CHEST = new KeyMapping("key.mechforge.chest", InputConstants.KEY_N, "key.categories.mechforge");
    private static final KeyMapping HOOK = new KeyMapping("key.mechforge.hook", InputConstants.KEY_V, "key.categories.mechforge");
    private static final KeyMapping DODGE = new KeyMapping("key.mechforge.dodge", InputConstants.KEY_Z, "key.categories.mechforge");
    /** Дракон Края и целые кристаллы рядом: метки на радаре. */
    private static List<Entity> prizes = List.of();
    private static final Random RANDOM = new Random();

    private static boolean firing;
    private static boolean shooting;
    /** Тряска камеры от шагов и ударов. */
    private static float shake;
    private static float shakeWas;
    @Nullable
    private static ClientLevel known;
    /** Радар обновляется четыре раза в секунду: список врагов рядом. */
    private static List<LivingEntity> enemies = List.of();
    /** Роботы других игроков, пилот внутри. */
    private static List<Mech> rivals = List.of();
    /** Ближайшая деталь на земле, до которой дотянется G. */
    @Nullable
    private static LooseLimb spare;

    public MechClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Quality.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigurationScreen(mod, parent));
        modBus.addListener(MechClient::registerKeys);
        modBus.addListener(MechClient::registerRenderer);
        NeoForge.EVENT_BUS.addListener(MechClient::readKeys);
        NeoForge.EVENT_BUS.addListener(MechClient::afterTick);
        NeoForge.EVENT_BUS.addListener(MechClient::takeMouse);
        NeoForge.EVENT_BUS.addListener(MechClient::moveCamera);
        NeoForge.EVENT_BUS.addListener(MechClient::shakeCamera);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MechClient::hidePilot);
        NeoForge.EVENT_BUS.addListener(MechClient::showPilot);
        NeoForge.EVENT_BUS.addListener(MechClient::hideHearts);
        NeoForge.EVENT_BUS.addListener(MechClient::drawHud);
        NeoForge.EVENT_BUS.addListener(SoundSpace::play);
        FxHost.start(modBus, new HeadFx());
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(VOICE);
        event.register(TAIL);
        event.register(HOOK);
        event.register(WINGS);
        event.register(WELD);
        event.register(SPEAR);
        event.register(SONAR);
        event.register(MUSIC);
        event.register(DODGE);
        event.register(CHEST);
    }

    private static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MechForgeMod.MECH.get(), MechRenderer::new);
        event.registerEntityRenderer(MechForgeMod.TITAN.get(), MechRenderer::new);
        event.registerEntityRenderer(MechForgeMod.LOOSE_LIMB.get(), LooseRenderer::new);
        event.registerEntityRenderer(MechForgeMod.HURLED_BLOCK.get(), HurledRenderer::new);
    }

    public static void open(MechNetwork.Open payload) {
        Minecraft.getInstance().setScreen(new HangarScreen(payload));
    }

    /** Сервер принял плату: у открытого меню новые уровни. */
    public static void levels(int levels) {
        if (Minecraft.getInstance().screen instanceof HangarScreen screen) {
            screen.levels(levels);
        }
    }

    /** Робот, которым сейчас управляет игрок. */
    @Nullable
    static Mech mount() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.getVehicle() instanceof Mech mech && mech.getControllingPassenger() == minecraft.player ? mech : null;
    }

    /** Чужой робот ударил: нашего сдвинуло. */
    public static void shoved(Vec3 push) {
        Mech mech = mount();
        if (mech != null) {
            mech.setDeltaMovement(mech.getDeltaMovement().add(push));
            rattle(mech.position(), (float) Math.min(0.5, push.length() * 0.6), 30);
        }
    }

    private static void order(int order) {
        PacketDistributor.sendToServer(new MechNetwork.Order(order));
    }

    private static void hook(Mech mech, int what) {
        mech.hook().letGo(mech.wantsUp);
        order(what);
    }

    private static void readKeys(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        Mech mech = mount();
        while (VOICE.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.VOICE);
            }
        }
        while (TAIL.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.TAIL);
            }
        }
        while (HOOK.consumeClick()) {
            if (mech != null) {
                hook(mech, MechNetwork.HOOK);
            }
        }
        while (WELD.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.WELD);
            }
        }
        while (CHEST.consumeClick()) {
            if (mech != null && mech.own().carries()) {
                order(MechNetwork.CHEST);
            }
        }
        while (DODGE.consumeClick()) {
            if (mech != null) {
                mech.dodge(minecraft.player);
            }
        }
        while (SPEAR.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.SPEAR);
            }
        }
        while (SONAR.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.SONAR);
            }
        }
        while (MUSIC.consumeClick()) {
            if (mech != null) {
                order(MechNetwork.MUSIC);
            }
        }
        while (WINGS.consumeClick()) {
            if (mech != null && mech.isFlying()) {
                mech.wings(false); // сложил и упал: можно бить с высоты
            } else if (mech != null && mech.canFly() && !mech.onGround() && !mech.isInWater()) {
                mech.wings(true);
            }
        }
        if (mech == null) {
            firing = false;
            shooting = false;
            return;
        }
        if (minecraft.screen == null) {
            // В кабине цифры 1-4 - приёмы. Читаем их раньше игры, поэтому слот на панели не сменится.
            for (int key = 0; key < Skill.KEYS; key++) {
                while (minecraft.options.keyHotbarSlots[key].consumeClick()) {
                    if (Skill.of(mech.build(), key) == Skill.GRAPPLE) {
                        hook(mech, MechNetwork.SKILL_1 + key);
                    } else {
                        order(MechNetwork.SKILL_1 + key);
                    }
                }
            }
        }
        mech.wantsUp = minecraft.options.keyJump.isDown();
        mech.wantsRun = minecraft.options.keySprint.isDown();
        boolean fire = minecraft.options.keyAttack.isDown() && minecraft.screen == null && mech.sealed();
        if (fire != firing) {
            firing = fire;
            order(fire ? MechNetwork.ATTACK_ON : MechNetwork.ATTACK_OFF);
        }
        boolean shoot = minecraft.options.keyUse.isDown() && minecraft.screen == null && mech.sealed();
        if (shoot != shooting) {
            shooting = shoot;
            order(shoot ? MechNetwork.FIRE_ON : MechNetwork.FIRE_OFF);
        }
    }

    private static double[] point(Vec3 v) {
        return HeadFx.point(v);
    }

    private static float[] tint(Build build) {
        return HeadFx.tint(build);
    }

    /** Пыль из-под ног, искры сварки и бура, дым сломанного, тряска камеры. */
    private static void afterTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            MechLoop.clear();
            MusicLoop.clear();
            enemies = List.of();
        }
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        SoundSpace.tick(minecraft);
        shakeWas = shake;
        shake *= 0.74F;
        for (Mech mech : level.getEntitiesOfClass(Mech.class, minecraft.player.getBoundingBox().inflate(96))) {
            MechMotion motion = mech.motion();
            Build build = mech.build();
            MechLoop.update(minecraft, mech);
            MusicLoop.update(minecraft, mech);
            SkillFx.update(mech);
            float weight = build.torsoPart() == Build.Torso.GIANT ? 1.25F : build.torsoPart() == Build.Torso.SCOUT ? 0.75F : 1;
            for (int leg = 0; leg < 2; leg++) {
                if ((motion.landed >> leg & 1) != 0) {
                    float power = (0.2F + 0.3F * motion.running()) * weight;
                    FxHost.SCENE.step(point(mech.foot(leg)), power);
                    rattle(mech.position(), 0.10F * power, 22);
                }
            }
            if (motion.flapped) {
                FxHost.SCENE.gust(point(mech.position()), level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(mech.getX()), Mth.floor(mech.getZ())), weight);
            }
            if (mech.dashed) {
                Vec3 way = mech.position().subtract(mech.xo, mech.yo, mech.zo).normalize();
                FxHost.SCENE.dash(point(mech.position().add(0, build.tall() * 0.6 * Build.PIXEL, 0).subtract(way.scale(2))), point(way), tint(build));
                rattle(mech.position(), 0.35F, 30);
            }
            if (mech.beamFade(1) >= 1) {
                rattle(mech.position(), 0.05F + 0.16F * mech.beamPower(1), 34);
            }
            if (motion.docked) {
                FxHost.SCENE.clash(point(mech.position().add(mech.point(0, built(build, motion.assembling), 8))), new double[] {0, 0.6, 0}, tint(build), 0.6F);
                rattle(mech.position(), 0.35F, 26);
            } else if (motion.assembling > 14 && mech.tickCount % 3 == 0) {
                double side = (RANDOM.nextBoolean() ? 1 : -1) * build.torsoPart().wide * 0.5;
                FxHost.SCENE.weld(point(mech.position().add(mech.point(side, built(build, motion.assembling) + RANDOM.nextInt(7) - 3, RANDOM.nextInt(13) - 4))), tint(build), 0.7F);
            }
            // Помятая деталь искрит, обрыв тоже: видно, куда бить и чего не хватает.
            if (mech.tickCount % 6 == 0) {
                int limb = RANDOM.nextInt(Limbs.COUNT);
                float left = mech.limbPart(limb);
                if (Limbs.exists(build, limb) && left < 0.35F && RANDOM.nextInt(left > 0 ? 2 : 5) == 0) {
                    FxHost.SCENE.weld(point(mech.limbAt(limb)), tint(build), left > 0 ? 0.35F : 0.25F);
                }
            }
            if (mech instanceof Titan titan && titan.phase() > 1 && !titan.isBroken() && mech.tickCount % (titan.phase() == 3 ? 7 : 16) == 0) { // раскалённый титан дымит из трещин
                double wide = build.torsoPart().wide * 0.5;
                Vec3 at = mech.position().add(mech.point((RANDOM.nextDouble() * 2 - 1) * wide, mech.waist() + build.torsoPart().high * (0.4 + 0.6 * RANDOM.nextDouble()), build.torsoPart().deep * 0.4));
                FxHost.SCENE.smoulder(point(at));
                if (titan.phase() == 3 && RANDOM.nextInt(3) == 0) {
                    FxHost.SCENE.weld(point(at), tint(build), 0.5F);
                }
            }
            if (mech.isBroken() && mech.tickCount % 5 == 0) {
                Vec3 at = mech.position().add(mech.point(RANDOM.nextInt(9) - 4, mech.waist() + build.torsoPart().high - 6, -6));
                FxHost.SCENE.smoulder(point(at));
                if (RANDOM.nextInt(7) == 0) {
                    FxHost.SCENE.weld(point(at), tint(build), 0.5F);
                }
            }
        }
        Mech mine = mount();
        if (mine == null || !mine.whole(Limbs.HEAD)) {
            prizes = List.of();
        } else if (mine.tickCount % 5 == 0) {
            prizes = level.getEntitiesOfClass(Entity.class, mine.getBoundingBox().inflate(150), entity -> entity.isAlive() && (entity instanceof EnderDragon || entity instanceof EndCrystal));
        }
        if (mine == null) {
            spare = null;
        } else if (mine.tickCount % 5 == 0) {
            spare = null;
            for (LooseLimb loose : level.getEntitiesOfClass(LooseLimb.class, mine.getBoundingBox().inflate(MechTuning.WELD_REACH_PILOT))) {
                spare = !loose.homing() && (spare == null || loose.distanceToSqr(mine) < spare.distanceToSqr(mine)) ? loose : spare;
            }
        }
        if (mine == null) {
            enemies = List.of();
            rivals = List.of();
        } else if (!mine.whole(Limbs.HEAD)) { // радар в голове
            enemies = List.of();
            rivals = List.of();
        } else if (mine.tickCount % 5 == 0) {
            enemies = level.getEntitiesOfClass(LivingEntity.class, mine.getBoundingBox().inflate(mine.build().range()),
                    entity -> entity instanceof Enemy && entity.isAlive() && !entity.isInvisible());
            rivals = level.getEntitiesOfClass(Mech.class, mine.getBoundingBox().inflate(mine.build().range()),
                    mech -> mech != mine && mech.isVehicle() && !mech.isBroken() && !mech.has(Mech.PHANTOM));
        }
    }

    /** На какой высоте сейчас собирают. */
    private static double built(Build build, int left) {
        float part = 1 - left / (float) MechTuning.ASSEMBLE;
        return part < 0.27F ? build.torsoPart().waist * 0.6 : part < 0.68F ? build.torsoPart().waist + build.torsoPart().high * (part < 0.47F ? 0.2 : 0.75) : build.torsoPart().waist + build.torsoPart().high + 1;
    }

    /** Трясёт тех, кто рядом: чем ближе, тем сильнее. */
    static void rattle(Vec3 at, float power, double reach) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            double far = Math.sqrt(minecraft.player.distanceToSqr(at));
            shake = Math.max(shake, (float) (power * Mth.clamp(1 - far / reach, 0, 1)));
        }
    }

    public static void show(int what, int id, Vec3 at, Vec3 dir, float power) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(id) instanceof Mech mech)) {
            return;
        }
        if (SkillFx.show(what, mech, level, at, dir, power)) {
            return;
        }
        float[] tint = tint(mech.build());
        // Обычные удары скромные: вся мощь эффектов и тряски остаётся ультимейтам.
        power *= what == MechNetwork.FX_PAINT || what == MechNetwork.FX_SURGE || what == MechNetwork.FX_UPGRADE || what == MechNetwork.FX_SHOCK ? 1 : 0.5F;
        double[] p = point(at);
        double[] d = point(dir);
        if (what == MechNetwork.FX_FIRE || what == MechNetwork.FX_SURGE || what == MechNetwork.FX_LASER) {
            tint = HeadFx.ray(mech.build());
        }
        switch (what) {
            case MechNetwork.FX_HIT -> {
                FxHost.SCENE.clash(p, d, tint, power);
                rattle(at, 0.35F * power, 24);
                freeze(level, mech, at, MechTuning.STOP_HIT, 1);
            }
            case MechNetwork.FX_CUT -> {
                FxHost.SCENE.cut(p, d, tint, power);
                rattle(at, 0.22F * power, 26);
                freeze(level, mech, at, MechTuning.STOP_CUT, 0.5F);
            }
            case MechNetwork.FX_LAND -> {
                FxHost.SCENE.land(p, tint, power);
                rattle(at, 0.15F + 0.5F * power, 34);
            }
            case MechNetwork.FX_DIG -> {
                FxHost.SCENE.drill(p, d, tint, power);
                rattle(at, 0.10F + 0.12F * power, 20);
            }
            case MechNetwork.FX_BREAK -> {
                FxHost.SCENE.wreck(p, tint);
                rattle(at, 0.6F, 40);
            }
            case MechNetwork.FX_FIRE, MechNetwork.FX_SURGE, MechNetwork.FX_LASER -> {
                // Вспышка выходит точно из дула модели.
                double[] mouth = point(HeadFx.muzzle(mech, 1));
                FxHost.SCENE.ink(tint);
                if (what == MechNetwork.FX_FIRE) {
                    FxHost.SCENE.fire(mouth, d);
                    rattle(at, 0.3F, 34);
                } else {
                    FxHost.SCENE.surge(mouth, d, what == MechNetwork.FX_LASER ? 1 : (int) power);
                    rattle(at, 0.15F, 30);
                }
            }
            case MechNetwork.FX_FUME -> FxHost.SCENE.fume(point(HeadFx.muzzle(mech, 1)));
            case MechNetwork.FX_SHOCK -> {
                FxHost.SCENE.ink(tint).shock(p, power, mech.getY());
                rattle(at, 0.4F, 36);
            }
            case MechNetwork.FX_STING -> {
                float[] tail = MechGeometry.ends(mech.build(), mech.pose(1))[MechGeometry.TAIL];
                FxHost.SCENE.sting(tail == null ? point(mech.position()) : point(mech.place(tail, 1)), p, tint);
                rattle(at, 0.2F, 26);
            }
            case MechNetwork.FX_ARC -> FxHost.SCENE.sting(p, point(at.add(dir)), tint);
            case MechNetwork.FX_UPGRADE -> upgraded(mech, (int) power, tint);
            case MechNetwork.FX_TEAR -> {
                FxHost.SCENE.clash(p, point(dir.normalize()), tint, 1);
                FxHost.SCENE.weld(p, tint, 1);
                rattle(at, 0.5F, 32);
                mech.motion().stop(MechTuning.STOP_HIT, 1.6F);
            }
            case MechNetwork.FX_WELD -> {
                FxHost.SCENE.clash(p, d, tint, 0.5F);
                FxHost.SCENE.weld(p, tint, 1);
                rattle(at, 0.2F, 22);
            }
            case MechNetwork.FX_PAINT -> { // краска вспыхивает новым цветом
                FxHost.SCENE.weld(p, HeadFx.tint((int) power), 1);
                mech.motion().flash = MechMotion.FLASH / 2;
            }
            case MechNetwork.FX_PHASE -> {
                FxHost.SCENE.ink(tint).ground(p, power >= 1.5F ? 11 : 8, true);
                FxHost.SCENE.wreck(point(mech.chest()), tint);
                rattle(at, 0.8F, 56);
                mech.motion().flash = MechMotion.FLASH;
            }
            case MechNetwork.FX_REPAIR -> FxHost.SCENE.weld(p, tint, 0.8F);
            default -> { }
        }
    }

    /** Стоп-кадр: замирают оба, кто ударил и кого ударили. */
    private static void freeze(ClientLevel level, Mech mech, Vec3 at, int ticks, float kick) {
        mech.motion().stop(ticks, kick * 0.6F);
        for (Mech other : level.getEntitiesOfClass(Mech.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.5))) {
            if (other != mech) {
                other.motion().stop(ticks, kick * 1.5F);
            }
        }
    }

    /** Молнии из ядра к той детали, которую прокачали. */
    private static void upgraded(Mech mech, int slot, float[] tint) {
        Build build = mech.build();
        MechPose pose = mech.pose(1);
        float[][] ends = MechGeometry.ends(build, pose);
        float[][] tips = MechGeometry.tips(build, pose);
        float waist = mech.waist();
        float back = build.torsoPart().deep / 2F + 4;
        float[][] at = switch (slot) {
            case 0 -> new float[][] {ends[MechGeometry.MUZZLE]};
            case 1 -> new float[][] {ends[MechGeometry.CORE]};
            case 2 -> tips;
            case 3 -> new float[][] {{8, waist * 0.45F, -4}, {-8, waist * 0.45F, -4}};
            case 4 -> build.tailed() ? new float[][] {ends[MechGeometry.TAIL]} : new float[][] {ends[MechGeometry.WING_RIGHT], ends[MechGeometry.WING_LEFT]};
            case 6 -> new float[][] {{0, waist + build.torsoPart().high * 0.6F, back}};
            default -> new float[][] {{build.torsoPart().wide * 0.5F, waist + build.torsoPart().high, 0}, {-build.torsoPart().wide * 0.5F, waist + build.torsoPart().high, 0}};
        };
        List<double[]> parts = new ArrayList<>();
        for (float[] part : at) {
            // Детали может ещё не быть на роботе: её выбрали в меню, но не собрали.
            if (part != null) {
                parts.add(point(mech.place(part, 1)));
            }
        }
        FxHost.SCENE.upgrade(point(mech.place(ends[MechGeometry.CORE], 1)), parts, tint);
        mech.motion().flash = MechMotion.FLASH;
    }

    /** В кабине мышь командует роботом, а не рукой игрока. */
    private static void takeMouse(InputEvent.InteractionKeyMappingTriggered event) {
        if (mount() == null || event.isPickBlock()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    /** Кто сидит внутри, того снаружи не видно. */
    private static void hidePilot(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity().getVehicle() instanceof Mech mech) || !mech.isInside(event.getEntity())) {
            return;
        }
        // Кабина открытая или за стеклом: пилот виден по пояс, повёрнут вместе с торсом и качается с ним.
        MechPose pose = mech.pose(event.getPartialTick());
        turned = mech;
        turnedNow = mech.yBodyRot;
        turnedWas = mech.yBodyRotO;
        mech.yBodyRot = mech.yBodyRotO = Mth.rotLerp(event.getPartialTick(), mech.yRotO, mech.getYRot()) + pose.twist;
        event.getPoseStack().pushPose();
        event.getPoseStack().translate(0, MechGeometry.bob(mech.build(), pose) * Build.PIXEL, 0);
        legs(event.getRenderer(), 0);
    }

    private static void showPilot(RenderPlayerEvent.Post event) {
        if (turned != null && event.getEntity().getVehicle() == turned) {
            turned.yBodyRot = turnedNow;
            turned.yBodyRotO = turnedWas;
            turned = null;
            event.getPoseStack().popPose();
            legs(event.getRenderer(), 1);
        }
    }

    /** Ноги пилота внутри машины. Размер, а не видимость: он передаётся и надетым штанам. */
    private static void legs(PlayerRenderer renderer, float size) {
        for (ModelPart leg : new ModelPart[] {renderer.getModel().rightLeg, renderer.getModel().leftLeg}) {
            leg.xScale = leg.yScale = leg.zScale = size;
        }
    }

    /** Сотни сердечек робота закрыли бы пол-экрана: вместо них полоска. */
    private static void hideHearts(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.VEHICLE_HEALTH) && mount() != null) {
            event.setCanceled(true);
        }
    }

    /** Вид со стороны отъезжает, чтобы робот помещался в кадр. */
    private static void moveCamera(CalculateDetachedCameraDistanceEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof Mech mech) {
            event.setDistance(Math.max(event.getDistance(), (7 + mech.build().tall() * 0.115F) / 2));
        }
    }

    private static void shakeCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float t = (float) event.getPartialTick();
        // Ползунок «Искажения экрана» ослабляет и эту тряску.
        float s = Mth.lerp(t, shakeWas, shake) * minecraft.options.screenEffectScale().get().floatValue();
        if (s < 0.004F || minecraft.level == null) {
            return;
        }
        float time = minecraft.level.getGameTime() % 100000 + t;
        event.setPitch(event.getPitch() + s * 2.6F * Mth.sin(time * 2.1F));
        event.setYaw(event.getYaw() + s * 1.2F * Mth.sin(time * 2.7F + 1));
        event.setRoll(event.getRoll() + s * 1.7F * Mth.sin(time * 1.7F + 2));
    }

    // ---------- Приборы ----------

    private static void drawHud(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Mech mech = mount();
        if (minecraft.options.hideGui || minecraft.player == null) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        if (mech == null) {
            return;
        }
        int neon = 0xFF000000 | mech.build().neon();
        int x = graphics.guiWidth() / 2 + 100;
        boolean bursts = MechTuning.bursts(mech.build());
        int y = graphics.guiHeight() - (bursts ? 74 : 62);
        float health = mech.getHealth() / mech.getMaxHealth();
        skills(graphics, mech, x, y - 54, neon);
        bar(graphics, x, y, "hud.mechforge.health", health, health < 0.3F ? 0xFFFF5A5A : 0xFF6BE38A);
        bar(graphics, x, y + 12, "hud.mechforge.energy", mech.energy() / mech.build().energy(), mech.isTired() ? 0xFFFF9A3C : neon);
        if (bursts) {
            y += 12;
            bar(graphics, x, y + 12, mech.build().headPart() == Build.Head.RAVEN ? "hud.mechforge.scream" : "hud.mechforge.shock", mech.shockReady(), mech.shockReady() >= 1 ? neon : 0xFF5C6472);
        }
        // Подсказки: только те кнопки, что есть у этой сборки.
        y += 24;
        graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.hands"), x, y, 0x9AA4AD);
        MutableComponent more = Component.translatable("hud.mechforge.voice", label(VOICE));
        if (mech.build().tailed()) {
            more = more.append("  ").append(Component.translatable("hud.mechforge.tail", label(TAIL)));
        }
        graphics.drawString(minecraft.font, more, x, y + 10, 0x9AA4AD);
        if (mech.hook().arm() >= 0) {
            boolean holds = mech.hook().mode() != Hook.NONE;
            graphics.drawString(minecraft.font, Component.translatable(holds ? "hud.mechforge.hook_off" : "hud.mechforge.hook", label(HOOK)), x, y + (mech.canFly() ? 30 : 20), holds ? 0xFFFFFF : 0x9AA4AD);
            if (mech.hook().mode() == Hook.WALL) {
                Component how = Component.translatable("hud.mechforge.hook_how");
                graphics.drawString(minecraft.font, how, (graphics.guiWidth() - minecraft.font.width(how)) / 2, graphics.guiHeight() - 98, 0xFFFFFF);
            }
        }
        if (mech.canFly()) {
            graphics.drawString(minecraft.font, mech.isFlying() ? Component.translatable("hud.mechforge.fold", label(WINGS)) : Component.translatable("hud.mechforge.fly"), x, y + 20, 0x9AA4AD);
        }
        // Подсказки набора и пластинки: над радаром, там пусто.
        int left = 8;
        int line0 = graphics.guiHeight() - 74;
        if (!mech.disc().isEmpty()) {
            JukeboxSong song = mech.song();
            graphics.drawString(minecraft.font, Component.literal("\u266A ").append(song == null ? mech.disc().getHoverName() : song.description()), left, line0, mech.plays() ? neon : 0x9AA4AD);
            graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.music", label(MUSIC)), left, line0 - 10, 0x9AA4AD);
            line0 -= 22;
        }
        if (mech.own().carries()) {
            graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.chest", label(CHEST)), left, line0, 0x9AA4AD);
            line0 -= 12;
        }
        if (mech.jet()) {
            bar(graphics, left, line0, "hud.mechforge.dodge", mech.dodgeReady(), mech.dodgeReady() >= 1 ? neon : 0xFF5C6472);
            graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.dodge_key", label(DODGE)), left, line0 - 11, 0x9AA4AD);
            line0 -= 24;
        }
        if (mech.marine()) {
            bar(graphics, left, line0, "hud.mechforge.spear", mech.spearReady(), mech.spearReady() >= 1 ? neon : 0xFF5C6472);
            graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.marine", label(SPEAR), label(SONAR)), left, line0 - 11, 0x9AA4AD);
            if (mech.ship().isPresent()) {
                graphics.drawString(minecraft.font, Component.translatable("hud.mechforge.ship", Math.round(mech.away(mech.ship().get()))), left, line0 - 22, 0xFFF2B632);
            }
        }
        if (mech.isTired()) {
            Component dry = Component.translatable("hud.mechforge.dry");
            graphics.drawString(minecraft.font, dry, (graphics.guiWidth() - minecraft.font.width(dry)) / 2, graphics.guiHeight() - 74, 0xFFFF9A3C);
        }
        if (spare != null && !spare.isRemoved()) { // что лежит рядом: трофей золотым
            int slot = Limbs.slot(spare.limb());
            Component line = Component.translatable("hud.mechforge.weld", label(WELD), Component.translatable("part.mechforge." + slot + "." + Build.part(slot, spare.build().slot(slot))), spare.build().level(slot));
            graphics.drawString(minecraft.font, line, (graphics.guiWidth() - minecraft.font.width(line)) / 2, graphics.guiHeight() - 86, spare.build().trophy(slot) ? 0xFFF2B632 : 0xFFE0E0E0);
        }
        body(graphics, mech);
        radar(graphics, mech, minecraft.player.getViewYRot(event.getPartialTick().getGameTimeDeltaPartialTick(false)), neon);
    }

    /** Буквы всегда латинские: на русской раскладке клавиша подписана иначе и её путают. */
    private static Component label(KeyMapping key) {
        int code = key.getKey().getType() == InputConstants.Type.KEYSYM ? key.getKey().getValue() : 0;
        return code >= 65 && code <= 90 ? Component.literal(String.valueOf((char) code)) : key.getTranslatedKeyMessage();
    }

    private static void bar(GuiGraphics graphics, int x, int y, String name, float part, int color) {
        graphics.fill(x - 1, y - 1, x + 49, y + 9, 0xB0101820);
        graphics.fill(x, y, x + Math.round(48 * Mth.clamp(part, 0, 1)), y + 8, color);
        graphics.drawString(Minecraft.getInstance().font, Component.translatable(name), x + 53, y, 0xFFFFFF);
    }

    /** Четыре приёма: клавиша, перезарядка полоской и имя. Нижняя строка - заряд ультимейта цветом ядра. */
    private static void skills(GuiGraphics graphics, Mech mech, int x, int y, int neon) {
        Minecraft minecraft = Minecraft.getInstance();
        Build build = mech.build();
        for (int key = 0; key < Skill.KEYS; key++) {
            Skill skill = Skill.of(build, key);
            boolean ultimate = key == Skill.ULTIMATE;
            float ready = mech.ready(key);
            boolean can = ready >= 1 && mech.able(key) && (ultimate || mech.energy() >= skill.cost);
            int row = y + key * 12 + (ultimate ? 2 : 0);
            int color = ultimate ? 0xFF000000 | build.coreColor() : neon;
            if (ultimate && can && mech.tickCount % 16 < 8) {
                color = 0xFFFFFFFF; // мигает: пора
            }
            graphics.fill(x - 1, row - 1, x + 49, row + 9, 0xB0101820);
            graphics.fill(x, row, x + Math.round(48 * Mth.clamp(ready, 0, 1)), row + 8, can ? color : ready >= 1 ? 0xFF6B4A2A : 0xFF5C6472);
            graphics.fill(x, row, x + 9, row + 8, 0xD0101820);
            graphics.drawString(minecraft.font, label(minecraft.options.keyHotbarSlots[key]), x + 2, row, 0xFFFFFF);
            graphics.drawString(minecraft.font, Component.translatable("skill.mechforge." + skill.id()), x + 53, row, can ? 0xFFFFFF : 0x9AA4AD);
        }
    }

    /** Фигурка робота рядом с радаром: цвет - прочность детали, пустая рамка - оторвана. */
    private static void body(GuiGraphics graphics, Mech mech) {
        int x = 68;
        int y = graphics.guiHeight() - 46;
        Build build = mech.build();
        graphics.fill(x - 2, y - 2, x + 34, y + 40, 0x90101820);
        piece(graphics, mech, Limbs.WING_LEFT, x + 1, y + 2, 7, 9);
        piece(graphics, mech, Limbs.WING_RIGHT, x + 24, y + 2, 7, 9);
        piece(graphics, mech, Limbs.HEAD, x + 12, y, 8, 7);
        graphics.fill(x + 10, y + 8, x + 22, y + 22, tone(mech.getHealth() / mech.getMaxHealth()));
        piece(graphics, mech, Limbs.ARM_LEFT, x + 4, y + 12, 5, 13);
        piece(graphics, mech, Limbs.ARM_RIGHT, x + 23, y + 12, 5, 13);
        piece(graphics, mech, Limbs.LEGS, x + 10, y + 23, 5, 14);
        piece(graphics, mech, Limbs.LEGS, x + 17, y + 23, 5, 14);
        piece(graphics, mech, Limbs.TAIL, x + 26, y, 4, 10);
    }

    private static void piece(GuiGraphics graphics, Mech mech, int limb, int x, int y, int w, int h) {
        if (!Limbs.exists(mech.build(), limb)) {
            return;
        }
        float left = mech.limbPart(limb);
        if (left > 0) {
            graphics.fill(x, y, x + w, y + h, tone(left));
            return;
        }
        int color = mech.tickCount % 20 < 10 ? 0xFFFF5A5A : 0xFF6A2A30;
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Зелёный, жёлтый, красный. */
    private static int tone(float part) {
        return part > 0.66F ? 0xFF6BE38A : part > 0.33F ? 0xFFFFC94A : 0xFFFF5A5A;
    }

    /** Радар слева внизу: вверху то, что перед пилотом. Дальность даёт голова. */
    private static void radar(GuiGraphics graphics, Mech mech, float yaw, int neon) {
        int r = 26;
        int cx = 8 + r;
        int cy = graphics.guiHeight() - 8 - r;
        int soft = neon & 0x00FFFFFF | 0x50000000;
        for (int row = -r; row <= r; row++) { // круг полосками
            int half = (int) Math.round(Math.sqrt(r * r - row * row));
            graphics.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, 0xA0101820);
            graphics.fill(cx - half, cy + row, cx - half + 1, cy + row + 1, neon);
            graphics.fill(cx + half, cy + row, cx + half + 1, cy + row + 1, neon);
        }
        graphics.fill(cx - 3, cy - r, cx + 4, cy - r + 1, neon);
        graphics.fill(cx - 3, cy + r, cx + 4, cy + r + 1, neon);
        graphics.fill(cx - r + 2, cy, cx + r - 1, cy + 1, soft);
        graphics.fill(cx, cy - r + 2, cx + 1, cy + r - 1, soft);
        double range = mech.build().range();
        float a = yaw * Mth.DEG_TO_RAD;
        List<LivingEntity> seen = new ArrayList<>(enemies);
        seen.addAll(rivals);
        for (LivingEntity enemy : seen) {
            double dx = enemy.getX() - mech.getX();
            double dz = enemy.getZ() - mech.getZ();
            // Вправо и вперёд относительно взгляда.
            double right = -dx * Mth.cos(a) - dz * Mth.sin(a);
            double ahead = -dx * Mth.sin(a) + dz * Mth.cos(a);
            double far = Math.sqrt(dx * dx + dz * dz);
            if (far > range) {
                continue;
            }
            int px = cx + (int) Math.round(right / range * (r - 3));
            int py = cy - (int) Math.round(ahead / range * (r - 3));
            if (enemy instanceof Mech rival) { // роботы своим неоном
                graphics.fill(px - 2, py - 2, px + 2, py + 2, 0xFF000000 | rival.build().neon());
                continue;
            }
            graphics.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFF4646);
        }
        for (Entity prize : prizes) { // дракон крупной меткой, кристаллы мелкой, далёкие на краю
            double dx = prize.getX() - mech.getX();
            double dz = prize.getZ() - mech.getZ();
            double far = Math.max(1, Math.sqrt(dx * dx + dz * dz));
            double k = Math.min(1, far / range) / far * (r - 3);
            int px = cx + (int) Math.round((-dx * Mth.cos(a) - dz * Mth.sin(a)) * k);
            int py = cy - (int) Math.round((-dx * Mth.sin(a) + dz * Mth.cos(a)) * k);
            int big = prize instanceof EnderDragon ? 3 : 1;
            graphics.fill(px - big, py - big, px + big, py + big, big == 3 ? 0xFFC45CFF : 0xFFFF9AE8);
        }
        if (mech.marine() && mech.ship().isPresent()) { // корабль: золотая метка, далёкий показан на краю радара
            BlockPos ship = mech.ship().get();
            double dx = ship.getX() + 0.5 - mech.getX();
            double dz = ship.getZ() + 0.5 - mech.getZ();
            double far = Math.max(1, Math.sqrt(dx * dx + dz * dz));
            double k = Math.min(1, far / range) / far * (r - 3);
            int px = cx + (int) Math.round((-dx * Mth.cos(a) - dz * Mth.sin(a)) * k);
            int py = cy - (int) Math.round((-dx * Mth.sin(a) + dz * Mth.cos(a)) * k);
            graphics.fill(px - 2, py - 2, px + 3, py + 3, 0xFF2A2010);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, 0xFFF2B632);
        }
        graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
    }
}
