package com.newyear;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.newyear.entity.DedMoroz;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Снегопад, сугробы, таяние, метели и приход Деда Мороза. */
public final class Winter extends SavedData {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    public boolean on = true;
    private long blizzardEnd, nextBlizzard, morozDay = -1;

    private Winter() {}

    private static Winter load(CompoundTag tag, HolderLookup.Provider lookup) {
        Winter w = new Winter();
        w.on = tag.getBoolean("on");
        w.blizzardEnd = tag.getLong("blizzardEnd");
        w.nextBlizzard = tag.getLong("nextBlizzard");
        w.morozDay = tag.getLong("morozDay");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putBoolean("on", this.on);
        tag.putLong("blizzardEnd", this.blizzardEnd);
        tag.putLong("nextBlizzard", this.nextBlizzard);
        tag.putLong("morozDay", this.morozDay);
        return tag;
    }

    public static Winter get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Winter::new, Winter::load, null), "newyear_winter");
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> get(e.getServer()).push(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, new Net.WinterPayload(SnowState.winter, SnowState.blizzard));
        });
        NeoForge.EVENT_BUS.addListener(Winter::tick);
        NeoForge.EVENT_BUS.addListener(Winter::commands);
        NeoForge.EVENT_BUS.addListener(Winter::scoop);
    }

    /** Обновить общее состояние и разослать игрокам. */
    private void push(MinecraftServer server) {
        SnowState.winter = this.on;
        SnowState.blizzard = this.on && this.blizzardEnd > server.overworld().getGameTime();
        PacketDistributor.sendToAllPlayers(new Net.WinterPayload(SnowState.winter, SnowState.blizzard));
        this.setDirty();
    }

    public void setOn(MinecraftServer server, boolean value) {
        this.on = value;
        if (!value) {
            this.blizzardEnd = 0;
            server.overworld().setWeatherParameters(12000, 0, false, false);
        } else {
            server.overworld().setWeatherParameters(0, 12000, true, false);
        }
        this.push(server);
    }

    public void blizzard(MinecraftServer server, int seconds) {
        long now = server.overworld().getGameTime();
        this.on = true;
        this.blizzardEnd = now + seconds * 20L;
        server.overworld().setWeatherParameters(0, Math.max(12000, seconds * 20 + 1200), true, false);
        this.push(server);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("msg.newyear.blizzard"), true);
    }

    public void calm(MinecraftServer server) {
        if (!SnowState.blizzard) return;
        this.blizzardEnd = 0;
        this.push(server);
    }

    private static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        Winter w = get(server);
        long now = level.getGameTime();
        if (now % 20 == 0) {
            if (SnowState.blizzard && now >= w.blizzardEnd) {
                w.push(server);
                server.getPlayerList().broadcastSystemMessage(Component.translatable("msg.newyear.blizzard_end"), true);
            }
            if (w.on && Config.ALWAYS_SNOW.get() && !level.isRaining() && level.getLevelData() instanceof ServerLevelData data
                    && data.getClearWeatherTime() <= 0 && !data.isRaining()) level.setWeatherParameters(0, 24000, true, false);
            if (w.on && Config.BLIZZARDS.get() && !SnowState.blizzard && !Midnight.needsClearView()) {
                if (w.nextBlizzard <= w.blizzardEnd || w.nextBlizzard == 0) {
                    int pause = Config.BLIZZARD_PAUSE.get() * 1200;
                    w.nextBlizzard = now + pause / 2 + level.random.nextInt(pause);
                    w.setDirty();
                } else if (now >= w.nextBlizzard && level.isRaining() && !level.players().isEmpty()) {
                    w.blizzard(server, Config.BLIZZARD_LENGTH.get());
                    w.nextBlizzard = 0;
                }
            }
            if (now % 200 == 0) w.moroz(level);
        }
        if (Config.ACCUMULATE.get() && (level.isRaining() || !w.on)) {
            int n = Config.SPEED.get() * (SnowState.blizzard ? 2 : 1), r = Config.RADIUS.get();
            RandomSource random = level.random;
            for (ServerPlayer p : level.players()) {
                for (int i = 0; i < n; i++) {
                    // ближе к игроку чаще, чтобы снег рос на глазах
                    double k = Math.sqrt(random.nextDouble()) * r, a = random.nextDouble() * Math.PI * 2.0D;
                    column(level, p.getBlockX() + (int) (Math.cos(a) * k), p.getBlockZ() + (int) (Math.sin(a) * k), w.on);
                }
            }
        }
    }

    /** Один столбец: добавить слой снега или растопить. */
    public static void column(ServerLevel level, int x, int z, boolean winter) {
        BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
        if (!level.isLoaded(probe)) return;
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, probe);
        BlockState state = level.getBlockState(top);
        if (!winter) {
            // тает только там, где снега быть не должно
            if (state.is(Blocks.SNOW) && level.getBiome(top).value().warmEnoughToRain(top)) {
                int n = state.getValue(SnowLayerBlock.LAYERS);
                level.setBlockAndUpdate(top, n > 1 ? state.setValue(SnowLayerBlock.LAYERS, n - 1) : Blocks.AIR.defaultBlockState());
            }
            return;
        }
        BlockPos below = top.below();
        if (Config.FREEZE_WATER.get() && level.getBlockState(below).is(Blocks.WATER) && level.getFluidState(below).isSource()
                && level.getBrightness(LightLayer.BLOCK, below) < 10) {
            level.setBlockAndUpdate(below, Blocks.ICE.defaultBlockState());
            return;
        }
        if (top.getY() >= level.getMaxBuildHeight() || level.getBrightness(LightLayer.BLOCK, top) >= 10) return;
        // низкая трава прячется под снегом
        if (state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH)) {
            BlockState snow = Blocks.SNOW.defaultBlockState();
            if (snow.canSurvive(level, top)) level.setBlockAndUpdate(top, snow);
        } else if (state.is(Blocks.SNOW)) {
            int n = state.getValue(SnowLayerBlock.LAYERS), walls = 0, lower = 0;
            for (Direction d : SIDES) {
                BlockPos side = top.relative(d);
                BlockState s = level.getBlockState(side);
                if (s.isFaceSturdy(level, side, d.getOpposite())) walls++;
                else if (!s.is(Blocks.SNOW) || s.getValue(SnowLayerBlock.LAYERS) < n) lower++;
            }
            int cap = Math.min(7, (SnowState.blizzard ? Config.BLIZZARD_LAYERS : Config.LAYERS).get() + walls);
            if (n < cap && lower < 2) {
                BlockState more = state.setValue(SnowLayerBlock.LAYERS, n + 1);
                Block.pushEntitiesUp(state, more, level, top);
                level.setBlockAndUpdate(top, more);
            }
        }
    }

    /** Пустая рука + Shift + ПКМ по снегу: слепить снежок, слой снега уменьшится. */
    private static void scoop(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || !state.is(Blocks.SNOW) || !player.mayBuild() || !event.getLevel().mayInteract(player, event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(player instanceof ServerPlayer sp)) return;
        int n = state.getValue(SnowLayerBlock.LAYERS);
        event.getLevel().setBlockAndUpdate(event.getPos(), n > 1 ? state.setValue(SnowLayerBlock.LAYERS, n - 1) : Blocks.AIR.defaultBlockState());
        event.getLevel().playSound(null, event.getPos(), SoundEvents.SNOW_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
        Midnight.give(sp, new ItemStack(Items.SNOWBALL, 2));
    }

    private void moroz(ServerLevel level) {
        long day = level.getDayTime() / 24000L, time = level.getDayTime() % 24000L;
        if (!this.on || Midnight.showRunning() || !Config.MOROZ.get() || day == this.morozDay || time < 13000L || time > 21000L || level.random.nextInt(4) != 0) return;
        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator() && level.canSeeSky(p.blockPosition())).toList();
        if (players.isEmpty()) return;
        ServerPlayer p = players.get(level.random.nextInt(players.size()));
        double a = level.random.nextDouble() * Math.PI * 2.0D;
        if (DedMoroz.arrive(level, p, p.getX() + Math.cos(a) * 9.0D, p.getZ() + Math.sin(a) * 9.0D)) {
            this.morozDay = day;
            this.setDirty();
        }
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("newyear").requires(s -> s.hasPermission(2))
                .then(Commands.literal("winter").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                    boolean on = BoolArgumentType.getBool(c, "on");
                    get(c.getSource().getServer()).setOn(c.getSource().getServer(), on);
                    c.getSource().sendSuccess(() -> Component.translatable(on ? "msg.newyear.cmd_winter_on" : "msg.newyear.cmd_winter_off"), true);
                    return 1;
                })))
                .then(Commands.literal("blizzard").executes(c -> {
                    get(c.getSource().getServer()).blizzard(c.getSource().getServer(), Config.BLIZZARD_LENGTH.get());
                    return 1;
                }))
                .then(Commands.literal("moroz").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var look = p.getLookAngle();
                    return DedMoroz.arrive(p.serverLevel(), p, p.getX() + look.x * 5.0D, p.getZ() + look.z * 5.0D) ? 1 : 0;
                }))
                .then(Commands.literal("midnight").executes(c -> {
                    Midnight.rehearse();
                    return 1;
                })));
    }
}
