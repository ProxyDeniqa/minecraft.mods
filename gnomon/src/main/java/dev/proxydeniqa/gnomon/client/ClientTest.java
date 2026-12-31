package dev.proxydeniqa.gnomon.client;

import dev.proxydeniqa.gnomon.ModEntities;
import dev.proxydeniqa.gnomon.boss.BossEntity;
import dev.proxydeniqa.gnomon.boss.BossKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Runs only with -Dgnomon.clienttest=true: draws every boss and every move in a real client and leaves screenshots. */
final class ClientTest {
    private static final int PER_MOVE = 70;
    private int ticks;
    private int inWorld;
    private int kind;
    private int move = -1;
    private int problems;
    private volatile BossEntity boss;

    @SubscribeEvent
    public void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) {
            if (ticks % 100 == 0 && mc.screen != null) {
                System.out.println("SELFTEST INFO screen " + mc.screen.getClass().getSimpleName());
                // the "experimental settings" question
                mc.screen.children().stream().filter(c -> c instanceof Button b && b.active).findFirst().ifPresent(c -> ((Button) c).onPress());
            }
            return;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        inWorld++;
        if (inWorld == 40) {
            if (GnomonClient.meshCount() < 20) fail("only " + GnomonClient.meshCount() + " meshes were loaded");
            command(server, "gamemode creative @a");
            command(server, "time set noon");
            command(server, "weather clear");
        }
        if (inWorld < 60) return;
        int t = (inWorld - 60) % PER_MOVE;
        if (t == 0) {
            BossKind k = BossKind.values()[kind];
            if (boss == null || ++move >= k.attacks().size()) {
                if (boss != null) {
                    BossEntity old = boss;
                    server.execute(old::discard);
                    kind++;
                    boss = null;
                    if (kind >= BossKind.values().length) {
                        System.out.println("SELFTEST DONE problems=" + problems);
                        mc.stop();
                        return;
                    }
                }
                move = -1;
                BossKind next = BossKind.values()[kind];
                server.execute(() -> spawn(server, next));
            } else {
                BossEntity b = boss;
                int m = move;
                server.execute(() -> b.begin(m));
            }
        }
        if (t == 24) {
            BossKind k = BossKind.values()[kind];
            String shot = k.id + "_" + (move < 0 ? "intro" : k.attacks().get(move).anim() + move) + ".png";
            Screenshot.grab(mc.gameDirectory, shot, mc.getMainRenderTarget(), c -> {});
            long drawn = mc.level.getEntitiesOfClass(BossEntity.class, mc.player.getBoundingBox().inflate(40)).size();
            if (drawn == 0) fail(k.id + " is not visible to the client");
        }
        if (t == 30 && move < 0) System.out.println("SELFTEST INFO drew " + BossKind.values()[kind].id + " fps=" + mc.getFps());
    }

    private void spawn(IntegratedServer server, BossKind k) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        ServerLevel level = player.serverLevel();
        double distance = k.giant ? 15 : 5;
        player.teleportTo(level, player.getX(), player.getY(), player.getZ(), 180, k.giant ? -8 : 4);
        BossEntity b = ModEntities.BOSSES.get(k).get().create(level);
        if (b == null) return;
        b.moveTo(player.getX(), player.getY(), player.getZ() - distance, 0, 0);
        level.addFreshEntity(b);
        boss = b;
    }

    private void fail(String what) {
        problems++;
        System.out.println("SELFTEST PROBLEM " + what);
    }

    private static void command(IntegratedServer server, String text) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), text));
    }
}
