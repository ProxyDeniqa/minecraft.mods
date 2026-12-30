package dev.proxydeniqa.gnomon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Runs only with -Dgnomon.selftest=true: builds the tower on a real server and reports what is broken. */
final class SelfTest {
    private static final int FLOORS = 12;
    private final List<String> problems = new ArrayList<>();
    private int ticks;

    @SubscribeEvent
    public void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ticks++;
        if (ticks == 20) {
            checkData(server);
            run(server, "function gnomon:build/begin");
        } else if (ticks < 700 && ticks % 100 == 0) {
            debug(server);
        } else if (ticks == 700) {
            checkTower(server);
            problems.forEach(p -> System.out.println("SELFTEST PROBLEM " + p));
            System.out.println("SELFTEST DONE problems=" + problems.size());
            server.halt(false);
        }
    }

    private static void debug(MinecraftServer server) {
        var board = server.getScoreboard();
        var objective = board.getObjective("gn.v");
        StringBuilder out = new StringBuilder("SELFTEST INFO t=" + server.getTickCount() + " objective=" + (objective != null));
        if (objective != null) {
            for (String name : List.of("#clock", "#b", "#ld", "#m20", "#s1")) {
                var info = board.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(name), objective);
                out.append(' ').append(name).append('=').append(info == null ? "-" : info.value());
            }
        }
        ServerLevel tower = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("gnomon:tower")));
        if (tower != null) {
            out.append(" forced=").append(tower.getForcedChunks().size());
            for (int x = -2; x < 2; x++) {
                for (int z = -2; z < 2; z++) {
                    var chunk = tower.getChunkSource().getChunkNow(x, z);
                    out.append(' ').append(chunk == null ? "null" : chunk.getFullStatus().name()).append(tower.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x, z)) ? "+" : "-");
                }
            }
        }
        System.out.println(out);
    }

    private void checkData(MinecraftServer server) {
        for (String f : List.of("load", "tick", "build/begin", "build/f0", "build/f11", "tower_tick", "f1/run", "f4/spawn", "f10/boss", "player/enter", "item/use")) {
            if (server.getFunctions().get(Gnomon.id(f)).isEmpty()) problems.add("function did not load: " + f);
        }
        if (server.getRecipeManager().byKey(Gnomon.id("invite")).isEmpty()) problems.add("recipe did not load: invite");
        for (String a : List.of("root", "floor1", "floor10", "summit", "heir", "free")) {
            if (server.getAdvancements().get(Gnomon.id(a)) == null) problems.add("advancement did not load: " + a);
        }
    }

    private void checkTower(MinecraftServer server) {
        ServerLevel tower = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("gnomon:tower")));
        if (tower == null) {
            problems.add("dimension gnomon:tower is missing");
            return;
        }
        for (int k = 0; k < FLOORS; k++) {
            int y = 16 + 48 * k;
            if (tower.getBlockState(new BlockPos(0, y - 2, 10)).isAir()) problems.add("floor " + k + " was not built");
        }
        int entities = 0;
        for (var ignored : tower.getAllEntities()) entities++;
        System.out.println("SELFTEST INFO tower entities=" + entities);
        if (entities < 100) problems.add("too few tower entities: " + entities);
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }
}
