package com.proxydeniqa.deepwell;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.proxydeniqa.deepwell.land.Edge;
import com.proxydeniqa.deepwell.land.Toll;
import com.proxydeniqa.deepwell.life.Mind;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** /deepwell go 0..2 - перейти на слой (0 - обычный мир). /deepwell air 0..2 [радиус] [высота] - примерить воздух слоя там, где стоишь. /deepwell posts - поставить зарядные столбы там, где мир открыт раньше них. /deepwell pit - вход в бездну на острове. /deepwell mind - о чём думает ближайший зверь. */
final class DeepCommand {
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("deepwell").requires(source -> source.hasPermission(2))
                .then(Commands.literal("air").then(Commands.argument("layer", IntegerArgumentType.integer(0, 2)).executes(context -> air(context.getSource(), IntegerArgumentType.getInteger(context, "layer"), 40, 90))
                        .then(Commands.argument("radius", FloatArgumentType.floatArg(4, 200)).then(Commands.argument("above", FloatArgumentType.floatArg(4, 800))
                                .executes(context -> air(context.getSource(), IntegerArgumentType.getInteger(context, "layer"), FloatArgumentType.getFloat(context, "radius"), FloatArgumentType.getFloat(context, "above")))))))
                .then(Commands.literal("go").then(Commands.argument("layer", IntegerArgumentType.integer(0, 2)).executes(context -> go(context.getSource(), IntegerArgumentType.getInteger(context, "layer")))))
                .then(Commands.literal("pit").executes(context -> PitDigger.command(context.getSource(), false)).then(Commands.literal("dig").executes(context -> PitDigger.command(context.getSource(), true))))
                .then(Commands.literal("posts").executes(context -> posts(context.getSource())))
                .then(Commands.literal("mind").executes(context -> mind(context.getSource()))));
    }

    private static int air(CommandSourceStack source, int layer, float radius, float above) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var at = source.getPosition();
        PacketDistributor.sendToPlayer(source.getPlayerOrException(), new DeepNetwork.Air(layer, (float) at.x, (float) at.z, radius, (float) at.y + above, (float) at.y));
        source.sendSuccess(() -> Component.translatable(layer == 0 ? "message.deepwell.air_off" : "message.deepwell.air", layer), false);
        return 1;
    }

    /** Временная дорога до этапа 2Б. Ставит на смотровую точку: видно расщелину и дорогу наверх. */
    private static int go(CommandSourceStack source, int layer) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel to = source.getServer().getLevel(layer == 0 ? Level.OVERWORLD : layer == 1 ? DeepwellMod.LAYER_1 : DeepwellMod.LAYER_2);
        if (to == null) {
            source.sendFailure(Component.translatable("message.deepwell.no_layer"));
            return 0;
        }
        if (layer == 0) {
            BlockPos home = to.getSharedSpawnPos();
            player.teleportTo(to, home.getX() + 0.5, to.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, home.getX(), home.getZ()), home.getZ() + 0.5, player.getYRot(), 0);
        } else {
            int viewX = layer == 1 ? Edge.VIEW_X : Toll.MID_X + Toll.VIEW_X, viewZ = layer == 1 ? Edge.VIEW_Z : Toll.MID_Z + Toll.VIEW_Z;
            double px = layer == 1 ? Edge.POST_X : Toll.MID_X + Toll.POST_X, pz = layer == 1 ? Edge.POST_Z : Toll.MID_Z + Toll.POST_Z;
            to.getChunk(viewX >> 4, viewZ >> 4);
            player.teleportTo(to, viewX + 0.5, to.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, viewX, viewZ), viewZ + 0.5,
                    (float) Math.toDegrees(Math.atan2(-(px - viewX), pz - viewZ)), -12);
        }
        source.sendSuccess(() -> Component.translatable("message.deepwell.go", layer), false);
        return 1;
    }

    private static int posts(CommandSourceStack source) {
        int count = 0;
        for (int layer = 1; layer <= 2; layer++) {
            ServerLevel level = source.getServer().getLevel(layer == 1 ? DeepwellMod.LAYER_1 : DeepwellMod.LAYER_2);
            count += level == null ? 0 : com.proxydeniqa.deepwell.land.PostWorks.missing(level, layer);
        }
        int all = count;
        source.sendSuccess(() -> Component.translatable("message.deepwell.posts", all), true);
        return count;
    }

    private static int mind(CommandSourceStack source) {
        Beast beast = source.getLevel().getEntitiesOfClass(Beast.class, new net.minecraft.world.phys.AABB(source.getPosition(), source.getPosition()).inflate(48)).stream()
                .min(Comparator.comparingDouble(one -> one.distanceToSqr(source.getPosition()))).orElse(null);
        if (beast == null) {
            source.sendFailure(Component.translatable("message.deepwell.nobody"));
            return 0;
        }
        Mind m = beast.mind;
        source.sendSuccess(() -> Component.empty().append(beast.getDisplayName()).append(String.format(Locale.ROOT, ": %s, alarm %.2f, fear %.2f, anger %.2f, hunger %.2f, fatigue %.2f", m.act, m.alarm(), m.fear, m.anger, m.hunger, m.fatigue)), false);
        return 1;
    }

    private DeepCommand() {}
}
