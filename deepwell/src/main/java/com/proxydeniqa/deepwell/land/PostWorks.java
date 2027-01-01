package com.proxydeniqa.deepwell.land;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;

/** Строит зарядные столбы: круглая площадка, четыре малых столба по краю и высокий посередине. На каждом слое из своих блоков. */
public final class PostWorks extends Works {
    private PostWorks(WorldGenLevel level, int x0, int z0, int x1, int z1) {
        super(level, x0, z0, x1, z1);
    }

    /** Столбы, которые задевают этот чанк. */
    static void chunk(WorldGenLevel level, int layer, int bx, int bz) {
        for (int[] post : Posts.of(layer)) {
            if (post[0] + Posts.YARD >= bx && post[0] - Posts.YARD <= bx + 15 && post[1] + Posts.YARD >= bz && post[1] - Posts.YARD <= bz + 15) {
                new PostWorks(level, bx, bz, bx + 15, bz + 15).build(layer, post);
            }
        }
    }

    /** Ставит столбы в уже открытом мире, где их ещё нет. Возвращает, сколько поставил. */
    public static int missing(ServerLevel level, int layer) {
        int count = 0;
        for (int[] post : Posts.of(layer)) {
            BlockPos heart = new BlockPos(post[0], Posts.top(layer, post) + Posts.HEART, post[1]);
            if (!level.getBlockState(heart).is(ChargePost.BLOCK.get())) {
                new PostWorks(level, post[0] - Posts.YARD, post[1] - Posts.YARD, post[0] + Posts.YARD, post[1] + Posts.YARD).build(layer, post);
                count++;
            }
        }
        return count;
    }

    private void build(int layer, int[] post) {
        boolean first = layer == 1;
        Supplier<? extends Block> tile = first ? EdgeBlocks.PLATE : TollBlocks.TILE, brick = first ? EdgeBlocks.BRICKS : TollBlocks.BRICKS, smooth = first ? EdgeBlocks.SMOOTH : TollBlocks.SMOOTH, column = first ? EdgeBlocks.COLUMN : TollBlocks.PIPE;
        int cx = post[0], cz = post[1], y = Posts.top(layer, post);
        for (int a = -Posts.YARD; a <= Posts.YARD; a++) {
            for (int b = -Posts.YARD; b <= Posts.YARD; b++) {
                int x = cx + a, z = cz + b, ring = (int) Math.round(Math.hypot(a, b));
                if (ring > Posts.YARD || !in(x, y, z)) {
                    continue;
                }
                base(x, y, z, ring == Posts.YARD ? brick : ring == 5 || ring == 2 ? smooth : (a == 0 || b == 0) && ring > 2 ? brick : tile);
                for (int d = 1; d < 18; d++) {
                    air(x, y + d, z);
                }
            }
        }
        for (int i = 0; i < 4; i++) { // малые столбы по диагонали: робот проходит между ними
            int x = cx + (i % 2 == 0 ? 5 : -5), z = cz + (i / 2 == 0 ? 5 : -5);
            base(x, y, z, brick);
            set(x, y + 1, z, smooth);
            set(x, y + 2, z, column);
            set(x, y + 3, z, tile);
        }
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                set(cx + a, y + 1, cz + b, smooth);
                if (a == 0 || b == 0) {
                    set(cx + a, y + 2, cz + b, a == 0 && b == 0 ? brick : tile);
                }
            }
        }
        for (int d = 3; d <= 12; d++) {
            set(cx, y + d, cz, d == Posts.HEART ? ChargePost.BLOCK : d == Posts.HEART - 1 || d == Posts.HEART + 1 || d == 12 ? tile : column);
        }
    }
}
