package com.gigacreeper;

import com.gigacreeper.entity.BossState;
import com.gigacreeper.entity.Dynamite;
import com.gigacreeper.entity.GigaBoss;
import com.gigacreeper.entity.GuardCreeper;
import com.gigacreeper.entity.MiniCreeper;
import com.gigacreeper.entity.ThrownSword;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.util.TreeSet;

/** Прогоняет весь бой на настоящем сервере. Запускается только задачей runSelfTest. */
public final class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static int tick, problems;
    private static GigaBoss boss;
    private static IronGolem dummy;
    private static final TreeSet<Integer> SEEN = new TreeSet<>();
    private static boolean dynamite, sword, guards, minis;
    private static float dealt;

    private SelfTest() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SelfTest::onTick);
    }

    private static void check(String name, boolean ok) {
        if (!ok) problems++;
        LOG.info("SELFTEST {} {}", ok ? "ok" : "FAIL", name);
    }

    private static void onTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        try {
            step(level);
        } catch (Throwable t) {
            LOG.error("SELFTEST crash at tick " + tick, t);
            problems++;
            tick = 100000;
        }
        if (tick >= 100000) {
            LOG.info("SELFTEST DONE problems={}", problems);
            event.getServer().halt(false);
        }
    }

    private static void step(ServerLevel level) {
        tick++;
        if (tick == 20) start(level);
        if (tick <= 20) return;
        AABB area = new AABB(-60, -80, -60, 60, 120, 60);
        dynamite |= !level.getEntitiesOfClass(Dynamite.class, area).isEmpty();
        sword |= !level.getEntitiesOfClass(ThrownSword.class, area).isEmpty();
        guards |= level.getEntitiesOfClass(GuardCreeper.class, area).size() == 2;
        minis |= !level.getEntitiesOfClass(MiniCreeper.class, area).isEmpty();
        if (!boss.isRemoved()) {
            if (SEEN.add(boss.getState())) LOG.info("SELFTEST state {} at tick {}", boss.getState(), tick);
            boss.setTarget(dummy);
            for (MiniCreeper m : level.getEntitiesOfClass(MiniCreeper.class, area)) m.setTarget(dummy);
            for (GuardCreeper g : level.getEntitiesOfClass(GuardCreeper.class, area)) g.setTarget(dummy);
            if (tick % 120 == 0) {
                // манекен ходит по кругу у центра, чтобы бой не ушёл за загруженные чанки
                double r = 4.0D + (tick / 120 % 3) * 5.0D, angle = tick / 120.0D;
                dummy.teleportTo(Math.cos(angle) * r, dummy.getY(), Math.sin(angle) * r);
            }
        }
        dealt += dummy.getMaxHealth() - dummy.getHealth();
        dummy.setHealth(dummy.getMaxHealth());

        if (tick == 200) kinds(level);
        if (tick == 300) deflect(level);
        if (tick == 1200) {
            check("phase 1 keeps swords on the back", boss.getSwords() == 0);
            check("throws dynamite", dynamite && SEEN.contains(BossState.THROW));
            boss.setHealth(boss.getMaxHealth() * 0.6F);
        }
        if (tick == 1320) {
            check("phase 2 draws both swords", boss.getSwords() == 2);
            check("summons two guards", guards);
            check("summons mini creepers", minis);
            float before = boss.getHealth();
            boss.hurt(level.damageSources().generic(), 500.0F);
            check("one hit is capped", before - boss.getHealth() <= boss.getMaxHealth() * 0.1F + 1.0F);
        }
        if (tick == 2600) check("boss stays in the arena " + boss.position(), area.contains(boss.position()));
        if (tick == 2600) boss.setHealth(boss.getMaxHealth() * 0.3F);
        if (tick == 2800) {
            check("throws a sword at 35%", sword && boss.getSwords() == 1);
            boss.setHealth(0.0F);
            check("lethal hit starts the sacrifice", boss.isAlive() && boss.getState() == BossState.FINALE);
        }
        if (tick == 2900) check("sword is in the ground", boss.getSwords() == 3);
        if (tick == 2990) check("still burning before the blast", !boss.isRemoved());
        if (tick == 3040) {
            check("boss is gone after the blast", boss.isRemoved());
            check("minions are gone", level.getEntitiesOfClass(GuardCreeper.class, area).isEmpty());
            check("drops the blast sword", level.getEntitiesOfClass(ItemEntity.class, area).stream()
                    .anyMatch(i -> i.getItem().is(ModItems.SWORD.get())));
            check("states seen " + SEEN, SEEN.contains(BossState.TRANSITION) && SEEN.contains(BossState.SWORD_THROW));
            check("damage dealt " + dealt, dealt > 100.0F);
            check("protein recipe", level.getRecipeManager().byKey(GigaCreeper.id("gunpowder_protein")).isPresent());
            check("dynamite recipe", level.getRecipeManager().byKey(GigaCreeper.id("dynamite")).isPresent());
            check("advancement", level.getServer().getAdvancements().get(GigaCreeper.id("kill")) != null);
            tick = 100000;
        }
    }

    private static void start(ServerLevel level) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced(x, z, true);
        BlockPos rod = new BlockPos(0, level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0);
        level.setBlockAndUpdate(rod, Blocks.LIGHTNING_ROD.defaultBlockState());
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        ItemStack stack = new ItemStack(ModItems.PROTEIN.get());
        stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(rod), Direction.UP, rod, false)));
        var found = level.getEntitiesOfClass(GigaBoss.class, new AABB(rod).inflate(8.0D));
        check("protein summons the boss", found.size() == 1);
        boss = found.get(0);
        check("boss health " + boss.getHealth(), boss.getHealth() == Config.HEALTH.get().floatValue());
        dummy = EntityType.IRON_GOLEM.create(level);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        dummy.setHealth(1024.0F);
        dummy.setNoAi(true);
        dummy.moveTo(9.5D, rod.getY(), 0.5D);
        level.addFreshEntity(dummy);
        // трофейный меч в руках игрока
        player.setPos(-20.0D, rod.getY(), -20.0D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SWORD.get()));
        player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DYNAMITE.get(), 2));
        player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND);
    }

    /** Каждый вид мелких криперов хотя бы раз взрывается и умирает. */
    private static void kinds(ServerLevel level) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        for (int k = 0; k < 8; k++) {
            for (int copy = 0; copy < 2; copy++) {
                MiniCreeper m = ModEntities.MINI.get().create(level);
                m.setKind(k);
                m.moveTo(dummy.getX() + 1.5D, dummy.getY(), dummy.getZ() + (k - 4) * 0.4D);
                level.addFreshEntity(m);
                if (copy == 1) m.hurt(level.damageSources().playerAttack(player), 100.0F);
            }
        }
    }

    private static void deflect(ServerLevel level) {
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        Dynamite d = new Dynamite(level, (LivingEntity) boss);
        d.setPos(boss.getX() + 12.0D, boss.getY() + 1.0D, boss.getZ() + 12.0D);
        level.addFreshEntity(d);
        check("dynamite can be hit back", d.hurt(level.damageSources().playerAttack(player), 1.0F) && d.isRemoved());
    }
}
