package dev.proxydeniqa.gnomon;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import dev.proxydeniqa.gnomon.boss.BossEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.ScoreHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runs only with -Dgnomon.selftest=true. Builds the tower on a real server, sends a mock player through
 * every trial and reports what is broken.
 */
final class SelfTest {
    private static final int FLOORS = 12;
    private static final int FLOOR_TIMEOUT = 5000;
    private static final String NAME = "Tester";
    private static final ResourceKey<Level> TOWER = ResourceKey.create(Registries.DIMENSION, Gnomon.id("tower"));
    /** Checkpoint lamps of floor 2: x, height above the floor, z. */
    private static final double[][] LAMPS = {{-5, 10, -11}, {8, 21, 9}, {-10, 32, -6}};

    private final List<String> problems = new ArrayList<>();
    private int ticks;
    private int floor;
    private int floorTicks;
    private boolean finished;
    private BossEntity guardian;
    private int move;
    private int moveTicks;

    @SubscribeEvent
    public void onTick(ServerTickEvent.Post event) {
        if (finished) return;
        MinecraftServer server = event.getServer();
        ticks++;
        try {
            step(server);
        } catch (RuntimeException e) {
            Gnomon.LOG.error("Self-test crashed", e);
            problems.add("self-test crashed: " + e);
            finish(server);
        }
    }

    private void step(MinecraftServer server) {
        if (ticks == 20) {
            server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            checkData(server);
            join(server);
            run(server, "gamemode survival " + NAME);
            asPlayer(server, "function gnomon:player/request");
        } else if (ticks == 200) {
            checkTower(server);
            ServerPlayer player = server.getPlayerList().getPlayerByName(NAME);
            if (player == null || !player.level().dimension().equals(TOWER)) {
                problems.add("player did not arrive in the tower");
                finish(server);
                return;
            }
            server.tickRateManager().requestGameToSprint(200_000);
            nextFloor(server);
        } else if (ticks > 200 && floor <= 10) {
            floorTicks++;
            // 70 ticks of countdown, then help the mock player along
            if (floorTicks > 80) help(server);
            if (score(server, NAME, "gn.best") >= floor && score(server, "#s" + floor, "gn.v") == 0) {
                System.out.println("SELFTEST INFO floor " + floor + " passed after " + floorTicks + " ticks");
                nextFloor(server);
            } else if (floorTicks > FLOOR_TIMEOUT || (floorTicks > 90 && score(server, "#s" + floor, "gn.v") == 0)) {
                problems.add("floor " + floor + " was not passed: ticks=" + floorTicks + " state=" + score(server, "#s" + floor, "gn.v")
                        + " play=" + score(server, NAME, "gn.play"));
                asPlayer(server, "function gnomon:f" + floor + "/end");
                run(server, "scoreboard players set " + NAME + " gn.best " + floor);
                nextFloor(server);
            }
        } else if (floor == 11) {
            floorTicks++;
            if (floorTicks == 5) {
                asPlayer(server, "function gnomon:btn/up");
                asPlayer(server, "function gnomon:btn/heir");
            } else if (floorTicks == 10) {
                if (score(server, NAME, "gn.floor") != 11) problems.add("summit was not reached");
                if (score(server, NAME, "gn.fate") != 1) problems.add("final choice did not register");
                asPlayer(server, "function gnomon:btn/exit");
            } else if (floorTicks == 20) {
                ServerPlayer player = server.getPlayerList().getPlayerByName(NAME);
                if (player == null || !player.level().dimension().equals(Level.OVERWORLD)) problems.add("player did not return home");
                if (player != null && !player.gameMode.isSurvival()) problems.add("game mode was not restored");
                finish(server);
            }
        }
    }

    private void nextFloor(MinecraftServer server) {
        floor++;
        floorTicks = 0;
        if (floor > 10) return;
        asPlayer(server, "function gnomon:btn/up");
        if (score(server, NAME, "gn.floor") != floor) problems.add("lift did not bring the player to floor " + floor);
        run(server, "effect give " + NAME + " minecraft:resistance infinite 9 true");
        asPlayer(server, "function gnomon:btn/start");
        if (score(server, "#s" + floor, "gn.v") != 1) problems.add("trial " + floor + " did not start");
    }

    private void help(MinecraftServer server) {
        double y = 16 + 48 * floor;
        if (score(server, "#s" + floor, "gn.v") == 3) {
            duel(server, y);
            return;
        }
        switch (floor) {
            case 1 -> { if (floorTicks % 40 == 0) run(server, "kill @e[tag=gn.mob1]"); }
            case 2 -> {
                double[] lamp = LAMPS[Math.min(2, score(server, NAME, "gn.cp"))];
                move(server, lamp[0] + 0.5, y + lamp[1] + 1, lamp[2] + 0.5);
            }
            case 3 -> {
                double angle = Math.toRadians(score(server, "#h", "gn.v") * 30);
                move(server, Math.round(11 * Math.sin(angle)) + 0.5, y, Math.round(-11 * Math.cos(angle)) + 0.5);
            }
            case 5 -> { if (floorTicks % 40 == 0) run(server, "kill @e[tag=gn.moth]"); }
            case 6 -> { if (floorTicks > 400) run(server, "scoreboard players set #got6 gn.v 99"); }
            case 8 -> { if (floorTicks > 230) move(server, 0.5, y + 6, -17.5); }
            default -> {
                move(server, 0.5, y, 9.5);
                // let the boss use its whole move set before it falls
                if (floorTicks == 300) for (String a : attacks()) run(server, "execute as @e[tag=gn.boss" + floor + "] at @s run function gnomon:f" + floor + "/" + a);
                if (floorTicks == 900) run(server, "kill @e[tag=gn.boss" + floor + "]");
            }
        }
    }

    /** Makes the guardian of the floor use every move it has, then defeats it. */
    private void duel(MinecraftServer server, double y) {
        ServerLevel tower = server.getLevel(TOWER);
        var found = tower == null ? List.<BossEntity>of() : tower.getEntitiesOfClass(BossEntity.class, new AABB(-30, y - 4, -30, 30, y + 44, 30), BossEntity::isAlive);
        int t = score(server, "#t" + floor, "gn.v");
        if (t < 40) return;
        if (found.isEmpty()) {
            if (guardian != null && score(server, "#g" + floor, "gn.v") == 0) problems.add(guardian.kind.id + " vanished before it was defeated");
            guardian = null;
            return;
        }
        BossEntity boss = found.getFirst();
        if (guardian == null || guardian.kind != boss.kind) {
            guardian = boss;
            move = 0;
            moveTicks = -70;
            System.out.println("SELFTEST INFO guardian " + boss.kind.id + " health=" + boss.getMaxHealth());
        }
        move(server, 0.5, y, 6.5);
        moveTicks++;
        int count = boss.kind.attacks().size();
        if (moveTicks == 0 && move < count) boss.begin(move);
        if (moveTicks == 75) {
            moveTicks = -1;
            if (++move == count && boss.phase() == 1) boss.setHealth(boss.getMaxHealth() * 0.4F);
            if (move > count + 1) run(server, "kill @e[tag=gn.guard" + floor + "]");
        }
    }

    private List<String> attacks() {
        return switch (floor) {
            case 4 -> List.of("circles", "shades", "dash");
            case 7 -> List.of("wavefx", "vanish", "circles");
            case 9 -> List.of("beams", "starfall", "wavefx");
            default -> List.of("circles", "wavefx", "shades", "beams", "starfall", "vanish");
        };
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
        ServerLevel tower = server.getLevel(TOWER);
        if (tower == null) {
            problems.add("dimension gnomon:tower is missing");
            return;
        }
        for (int k = 0; k < FLOORS; k++) {
            if (tower.getBlockState(new BlockPos(0, 16 + 48 * k - 2, 10)).isAir()) problems.add("floor " + k + " was not built");
        }
        // the walls, the glass of the lobby and the vault of every trial floor
        for (int k = 1; k <= 10; k++) {
            int y = 16 + 48 * k;
            if (tower.getBlockState(new BlockPos(27, y + 5, 0)).isAir()) problems.add("floor " + k + " has no wall");
            if (tower.getBlockState(new BlockPos(1, y + 2, 17)).isAir()) problems.add("floor " + k + " has no lobby glass");
            if (tower.getBlockState(new BlockPos(0, y + 39, 0)).isAir()) problems.add("floor " + k + " has no ceiling");
            if (!tower.getBlockState(new BlockPos(0, y, 23)).isAir()) problems.add("arrival point of floor " + k + " is blocked");
        }
        int entities = 0;
        for (var ignored : tower.getAllEntities()) entities++;
        System.out.println("SELFTEST INFO tower entities=" + entities);
        if (entities < 100) problems.add("too few tower entities: " + entities);
    }

    private static void join(MinecraftServer server) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes(NAME.getBytes()), NAME), false);
        ServerPlayer player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
    }

    private void finish(MinecraftServer server) {
        finished = true;
        problems.forEach(p -> System.out.println("SELFTEST PROBLEM " + p));
        System.out.println("SELFTEST DONE problems=" + problems.size());
        server.halt(false);
    }

    private static void move(MinecraftServer server, double x, double y, double z) {
        run(server, "execute in gnomon:tower run tp " + NAME + " " + x + " " + y + " " + z);
    }

    private static int score(MinecraftServer server, String holder, String objective) {
        var board = server.getScoreboard();
        var target = board.getObjective(objective);
        var info = target == null ? null : board.getPlayerScoreInfo(ScoreHolder.forNameOnly(holder), target);
        return info == null ? 0 : info.value();
    }

    private static void asPlayer(MinecraftServer server, String command) {
        run(server, "execute as " + NAME + " at @s run " + command);
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
