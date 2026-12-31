package com.newyear;

import com.mojang.logging.LogUtils;
import com.newyear.block.ChristmasTreeBlock;
import com.newyear.block.SaluteBlock;
import com.newyear.entity.DedMoroz;
import com.newyear.entity.IceBall;
import com.newyear.entity.Sled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;

/** Проверяет мод на настоящем сервере. Запускается только задачей runSelfTest. */
public final class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static int tick, problems, y;
    private static FakePlayer player;
    private static LivingEntity cow;
    private static float cowBefore;
    private static BlockPos salute;
    private static int rockets;
    private static Sled sled;

    static void register() {
        NeoForge.EVENT_BUS.addListener(SelfTest::onTick);
    }

    private static void check(String name, boolean ok) {
        if (!ok) problems++;
        LOG.info("SELFTEST {} {}", ok ? "ok" : "FAIL", name);
    }

    private static void onTick(ServerTickEvent.Post event) {
        tick++;
        try {
            step(event.getServer().overworld());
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

    private static int count(Item item) {
        return player.getInventory().countItem(item);
    }

    private static int gifts() {
        return count(ModItems.GIFT_RED.get()) + count(ModItems.GIFT_GREEN.get()) + count(ModItems.GIFT_BLUE.get());
    }

    private static void hold(ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static ItemStack use() {
        ItemStack r = player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND).getObject();
        player.setItemInHand(InteractionHand.MAIN_HAND, r);
        return r;
    }

    private static void step(ServerLevel level) throws Exception {
        if (tick == 20) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced(x, z, true);
        }
        if (tick == 60) {
            y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            player = FakePlayerFactory.getMinecraft(level);
            player.setPos(0.5D, y, 0.5D);
            winter(level);
            data(level);
            outfit(level);
            sack(level);
            gifts(level);
            blocks(level);
            moroz(level);
            weapons(level);
            sled = ModEntities.SLED.get().create(level);
            sled.moveTo(-20.5D, y + 0.3D, -20.5D, 0.0F, 0.0F);
            level.addFreshEntity(sled);
        }
        if (tick > 60 && tick < 420) rockets = Math.max(rockets, level.getEntitiesOfClass(FireworkRocketEntity.class, new AABB(salute).inflate(40.0D)).size());
        if (tick == 90) check("ice ball hurts " + cowBefore + " > " + cow.getHealth(), cow.getHealth() < cowBefore);
        if (tick == 100) {
            check("sled stands on the ground " + sled.getY(), sled.isAlive() && sled.onGround());
            for (int i = 0; i < 4; i++) level.setBlockAndUpdate(new BlockPos(-21, y, -21 + i), Blocks.SNOW.defaultBlockState());
            check("sled slides on snow " + sled.getGroundFriction(), sled.getGroundFriction() > 0.95F);
        }
        if (tick == 420) {
            check("salute fired, rockets at once " + rockets, rockets > 0);
            check("salute is used up", level.getBlockState(salute).isAir());
            Winter.get(level.getServer()).blizzard(level.getServer(), 600);
            Midnight.rehearse();
        }
        if (tick > 420 && tick < 1000 && Midnight.showRunning()) {
            LOG.info("SELFTEST ok midnight came at tick {}", tick);
            check("blizzard stops for the show", !SnowState.blizzard);
            check("night for the show " + level.getDayTime() % 24000L, level.getDayTime() % 24000L > 13000L);
            tick = 100000;
        }
        if (tick == 999) check("midnight never came", false);
        if (tick == 1000) tick = 100000;
    }

    private static void winter(ServerLevel level) {
        Winter w = Winter.get(level.getServer());
        check("winter is on by default", w.on && SnowState.winter);
        check("snow falls instead of rain", level.getBiome(player.blockPosition()).value().getPrecipitationAt(player.blockPosition()) == Biome.Precipitation.SNOW);
        check("it is snowing", level.getLevelData().isRaining());
        BlockPos p = new BlockPos(10, y, 10);
        for (int i = 0; i < 12; i++) for (int x = 6; x < 15; x++) for (int z = 6; z < 15; z++) Winter.column(level, x, z, true);
        BlockState s = level.getBlockState(p);
        check("snow lies and stops growing " + s, s.is(Blocks.SNOW) && s.getValue(SnowLayerBlock.LAYERS).equals(Config.LAYERS.get()));
        check("grass turns snowy", level.getBlockState(p.below()).toString().contains("snowy=true") || !level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK));
        // у стены наметает выше
        level.setBlockAndUpdate(p.east(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < 6; i++) Winter.column(level, 10, 10, true);
        check("drift at a wall", level.getBlockState(p).getValue(SnowLayerBlock.LAYERS) > Config.LAYERS.get());
        BlockPos tuft = new BlockPos(24, y, 24);
        level.setBlockAndUpdate(tuft, Blocks.SHORT_GRASS.defaultBlockState());
        Winter.column(level, 24, 24, true);
        check("snow covers short grass", level.getBlockState(tuft).is(Blocks.SNOW));
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        player.setPos(24.5D, y, 22.5D);
        net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, tuft, new BlockHitResult(Vec3.atCenterOf(tuft), Direction.UP, tuft, false));
        check("snowballs from snow " + count(Items.SNOWBALL), count(Items.SNOWBALL) == 2 && level.getBlockState(tuft).isAir());
        player.setShiftKeyDown(false);
        player.setPos(0.5D, y, 0.5D);
        player.getInventory().clearContent();
        // дорожка не засыпает рельсы
        level.setBlockAndUpdate(new BlockPos(20, y, 20), Blocks.RAIL.defaultBlockState());
        Winter.column(level, 20, 20, true);
        check("rails stay", level.getBlockState(new BlockPos(20, y, 20)).is(Blocks.RAIL));
        w.blizzard(level.getServer(), 30);
        check("blizzard starts", SnowState.blizzard);
        w.setOn(level.getServer(), false);
        check("winter off", !SnowState.winter && !SnowState.blizzard);
        for (int i = 0; i < 12; i++) for (int x = 6; x < 15; x++) for (int z = 6; z < 15; z++) Winter.column(level, x, z, false);
        check("snow melts in a warm biome", level.getBlockState(p).isAir());
        w.setOn(level.getServer(), true);
    }

    private static void data(ServerLevel level) {
        Set<String> made = new HashSet<>();
        level.getRecipeManager().getRecipes().forEach(r -> {
            if (r.id().getNamespace().equals(NewYear.ID)) made.add(r.id().getPath());
        });
        Set<String> noRecipe = Set.of("wrapped_gift", "gift_red", "gift_green", "gift_blue", "ded_moroz_spawn_egg");
        ModItems.ITEMS.getEntries().forEach(e -> {
            String n = e.getId().getPath();
            if (made.contains(n) == noRecipe.contains(n)) check("recipe of " + n, false);
        });
        check("recipes loaded " + made.size(), made.size() >= 24);
        Set<Item> seen = new HashSet<>();
        for (int i = 0; i < 400; i++) Gifts.roll(level, player).forEach(s -> seen.add(s.getItem()));
        check("gift loot variety " + seen.size(), seen.size() > 22 && !seen.contains(Items.AIR));
        ModBlocks.BLOCKS.getEntries().forEach(b -> check("loot table of " + b.getId().getPath(),
                level.getServer().reloadableRegistries().getLootTable(b.get().getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY));
    }

    private static void outfit(ServerLevel level) {
        Outfit.Inv inv = Outfit.of(player);
        for (Item item : new Item[]{ModItems.ANTLERS.get(), ModItems.RED_SCARF.get(), ModItems.MITTENS.get(), ModItems.SKATES.get()}) {
            hold(new ItemStack(item));
            use();
            check("wear " + BuiltInRegistries.ITEM.getKey(item).getPath(), Outfit.wears(player, item) && player.getMainHandItem().isEmpty());
        }
        hold(new ItemStack(ModItems.ELF_HAT.get()));
        use();
        check("old hat returns to the hand", player.getMainHandItem().is(ModItems.ANTLERS.get()) && Outfit.wears(player, ModItems.ELF_HAT.get()));
        hold(ItemStack.EMPTY);
        check("slots reject other things", !inv.isItemValid(0, new ItemStack(Items.DIRT)) && !inv.isItemValid(0, new ItemStack(ModItems.SKATES.get())));
        double before = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        level.setBlockAndUpdate(player.blockPosition(), Blocks.SNOW.defaultBlockState());
        player.tickCount = 80;
        player.setTicksFrozen(100);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        double after = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        check("skates and elf hat speed " + before + " -> " + after, after > before * 1.4D);
        check("scarf thaws", player.getTicksFrozen() == 0);
        level.setBlockAndUpdate(player.blockPosition(), Blocks.AIR.defaultBlockState());
        var tag = inv.serializeNBT(level.registryAccess());
        Outfit.Inv copy = new Outfit.Inv();
        copy.deserializeNBT(level.registryAccess(), tag);
        check("outfit saves and loads", copy.getStackInSlot(Outfit.FEET).is(ModItems.SKATES.get()));
        OutfitMenu menu = new OutfitMenu(1, player.getInventory());
        player.getInventory().setItem(9, new ItemStack(ModItems.TINSEL.get()));
        inv.setStackInSlot(Outfit.NECK, ItemStack.EMPTY);
        menu.clicked(Outfit.SIZE, 0, ClickType.QUICK_MOVE, player);
        check("shift-click wears tinsel", inv.getStackInSlot(Outfit.NECK).is(ModItems.TINSEL.get()) && player.getInventory().getItem(9).isEmpty());
        menu.clicked(Outfit.NECK, 0, ClickType.QUICK_MOVE, player);
        check("shift-click takes it off", inv.getStackInSlot(Outfit.NECK).isEmpty() && count(ModItems.TINSEL.get()) == 1);
    }

    private static int inSack(ItemStack sack) {
        return sack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().mapToInt(ItemStack::getCount).sum();
    }

    private static void sack(ServerLevel level) {
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        ItemStack sack = new ItemStack(ModItems.SACK.get());
        hold(sack);
        player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 10));
        player.getInventory().setItem(10, new ItemStack(ModItems.SACK.get()));
        SackMenu menu = new SackMenu(2, player.getInventory(), sack, () -> player.getMainHandItem() == sack);
        menu.clicked(27, 0, ClickType.QUICK_MOVE, player);
        check("sack stores items", inSack(sack) == 10 && count(Items.DIAMOND) == 0);
        menu.clicked(28, 0, ClickType.QUICK_MOVE, player);
        check("no sack in a sack", inSack(sack) == 10);
        // попытки взять сам мешок, пока он открыт
        menu.clicked(54, 0, ClickType.PICKUP, player);
        menu.clicked(54, 0, ClickType.THROW, player);
        menu.clicked(0, 0, ClickType.SWAP, player);
        check("open sack cannot be moved", player.getMainHandItem() == sack && menu.getCarried().isEmpty() && inSack(sack) == 10);
        hold(ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        check("no items from a sack that is gone", count(Items.DIAMOND) == 0 && !menu.stillValid(player));
        hold(sack);
        SackMenu again = new SackMenu(3, player.getInventory(), sack, () -> player.getMainHandItem() == sack);
        again.clicked(0, 0, ClickType.QUICK_MOVE, player);
        check("sack gives items back", count(Items.DIAMOND) == 10 && inSack(sack) == 0);
        player.getInventory().clearContent();
    }

    private static void gifts(ServerLevel level) {
        hold(new ItemStack(ModItems.GIFT_RED.get(), 2));
        use();
        int stacks = 0;
        for (ItemStack s : player.getInventory().items) if (!s.isEmpty()) stacks++;
        check("gift opens, stacks " + stacks, count(ModItems.GIFT_RED.get()) == 1 && stacks >= 3);
        player.getInventory().clearContent();
        hold(new ItemStack(ModItems.GIFT_WRAP.get(), 2));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD, 7));
        use();
        check("friend gift is wrapped", count(ModItems.WRAPPED.get()) == 1 && player.getOffhandItem().isEmpty() && count(ModItems.GIFT_WRAP.get()) == 1);
        ItemStack wrapped = player.getInventory().items.stream().filter(s -> s.is(ModItems.WRAPPED.get())).findFirst().orElse(ItemStack.EMPTY).copy();
        player.getInventory().clearContent();
        hold(wrapped);
        use();
        check("friend gift opens", count(Items.EMERALD) == 7 && count(ModItems.WRAPPED.get()) == 0);
        player.getInventory().clearContent();
    }

    private static void place(ServerLevel level, Item item, BlockPos on, Direction face) {
        ItemStack stack = new ItemStack(item);
        hold(stack);
        stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(on).relative(face, 0.5D), face, on, false)));
    }

    private static void blocks(ServerLevel level) {
        BlockPos ground = new BlockPos(5, y - 1, -6), at = ground.above();
        place(level, ModItems.TREE.get(), ground, Direction.UP);
        check("tree has two halves", level.getBlockState(at).is(ModBlocks.TREE.get()) && level.getBlockState(at.above()).is(ModBlocks.TREE.get()));
        player.getInventory().clearContent();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        level.getBlockState(at).useWithoutItem(level, player, hit);
        level.getBlockState(at).useWithoutItem(level, player, hit);
        check("tree gives one gift a day " + gifts(), gifts() == 1);
        level.destroyBlock(at.above(), true);
        check("tree breaks as a whole", level.getBlockState(at).isAir() && !(level.getBlockState(at).getBlock() instanceof ChristmasTreeBlock));
        BlockPos wall = new BlockPos(8, y, -6);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        player.setPos(8.5D, y, -3.5D);
        player.setYRot(180.0F);
        place(level, ModItems.WREATH.get(), wall, Direction.SOUTH);
        check("wreath hangs", level.getBlockState(wall.south()).is(ModBlocks.WREATH.get()));
        place(level, ModItems.GARLAND.get(), wall, Direction.EAST);
        check("garland hangs", level.getBlockState(wall.east()).is(ModBlocks.GARLAND.get()));
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        check("both fall without the wall", level.getBlockState(wall.south()).isAir() && level.getBlockState(wall.east()).isAir());
        BlockPos gift = new BlockPos(5, y, -9);
        level.setBlockAndUpdate(gift, ModBlocks.GIFT_BLUE.get().defaultBlockState());
        level.getBlockState(gift).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(gift), Direction.UP, gift, false));
        check("placed gift opens", level.getBlockState(gift).isAir());
        salute = new BlockPos(-12, y, 12);
        level.setBlockAndUpdate(salute, ModBlocks.SALUTE.get().defaultBlockState());
        level.setBlockAndUpdate(salute.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        check("redstone lights the salute", level.getBlockState(salute).getValue(SaluteBlock.SHOT) == 1);
        player.setPos(0.5D, y, 0.5D);
    }

    private static void moroz(ServerLevel level) {
        player.getInventory().clearContent();
        level.setBlockAndUpdate(new BlockPos(4, y, 4), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 4));
        check("ded moroz arrives", DedMoroz.arrive(level, player, 4.5D, 4.5D));
        var found = level.getEntitiesOfClass(DedMoroz.class, player.getBoundingBox().inflate(20.0D));
        check("one ded moroz", found.size() == 1);
        DedMoroz m = found.get(0);
        check("not inside the player " + m.distanceTo(player), m.distanceTo(player) > 2.5F);
        m.interact(player, InteractionHand.MAIN_HAND);
        m.interact(player, InteractionHand.MAIN_HAND);
        check("one gift per player " + gifts(), gifts() == 1);
        float hp = m.getHealth();
        m.hurt(level.damageSources().playerAttack(player), 50.0F);
        check("coal for a fighter", m.getHealth() == hp && count(Items.COAL) == 1);
        m.kill();
        check("/kill works", m.isDeadOrDying());
    }

    private static void weapons(ServerLevel level) {
        player.getInventory().clearContent();
        player.setPos(0.5D, y, 0.5D);
        player.setYRot(0.0F);
        player.setXRot(10.0F);
        cow = EntityType.IRON_GOLEM.create(level);
        cow.moveTo(0.5D, y, 5.5D);
        ((net.minecraft.world.entity.Mob) cow).setNoAi(true);
        level.addFreshEntity(cow);
        hold(new ItemStack(ModItems.STAFF.get()));
        float hp = cow.getHealth();
        use();
        check("staff hits " + hp + " -> " + cow.getHealth(), cow.getHealth() < hp && cow.getTicksFrozen() > 0);
        check("staff wears out", player.getMainHandItem().getDamageValue() == 1);
        cow.invulnerableTime = 0;
        hold(new ItemStack(ModItems.CANDY_SWORD.get()));
        cow.setTicksFrozen(0);
        player.getMainHandItem().getItem().hurtEnemy(player.getMainHandItem(), cow, player);
        check("candy sword freezes", cow.getTicksFrozen() > 0);
        cow.setTicksFrozen(0);
        cowBefore = cow.getHealth();
        IceBall ball = new IceBall(level, player);
        ball.setPos(0.5D, y + 1.5D, 2.0D);
        ball.shoot(0.0D, 0.0D, 1.0D, 1.5F, 0.0F);
        level.addFreshEntity(ball);
    }

    private SelfTest() {}
}
