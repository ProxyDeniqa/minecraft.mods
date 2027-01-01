package com.proxydeniqa.mechforge;

import com.mojang.brigadier.Command;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Где живут титаны. Мир уже мог быть открыт целиком, поэтому логова не часть генерации:
 * они появляются в нетронутых местах, пока игрок ещё далеко. Построек не трогает.
 */
public final class Wilds extends SavedData {
    private static final String FILE = "mechforge_wilds";
    /** Клетка ещё не проверена, строится, стоит, места не нашлось. */
    private static final int NEW = 0;
    private static final int BUILDING = 1;
    private static final int READY = 2;
    private static final int NONE = 3;
    private static final int TRIES = 10;
    private static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, MechForgeMod.id("finds/wreck"));

    private static final class Lair {
        private int state;
        private int tried;
        private BlockPos at = BlockPos.ZERO;
        private long seed;
        /** Сколько блоков уже поставлено: выход из игры на середине не портит логово. */
        private int done;
        /** Когда придёт следующий титан, -1 = титан на месте. */
        private long next = -1;
    }

    private final Map<Long, Lair> lairs = new HashMap<>();
    /** Клетки со старыми обломками: свои, мельче. */
    private final Map<Long, Lair> wrecks = new HashMap<>();
    /** План логова, которое строится сейчас. */
    @Nullable
    private List<LairPlan.Cell> plan;
    private long planned;

    static Wilds of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Wilds::new, Wilds::load), FILE);
    }

    private static Wilds load(CompoundTag tag, HolderLookup.Provider lookup) {
        Wilds wilds = new Wilds();
        read(tag.getList("Lairs", Tag.TAG_COMPOUND), wilds.lairs);
        read(tag.getList("Wrecks", Tag.TAG_COMPOUND), wilds.wrecks);
        return wilds;
    }

    private static void read(ListTag list, Map<Long, Lair> to) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            Lair lair = new Lair();
            lair.state = one.getInt("State");
            lair.tried = one.getInt("Tried");
            lair.at = BlockPos.of(one.getLong("At"));
            lair.seed = one.getLong("Seed");
            lair.done = one.getInt("Done");
            lair.next = one.getLong("Next");
            to.put(one.getLong("Cell"), lair);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("Lairs", write(lairs));
        tag.put("Wrecks", write(wrecks));
        return tag;
    }

    private static ListTag write(Map<Long, Lair> from) {
        ListTag list = new ListTag();
        from.forEach((cell, lair) -> {
            CompoundTag one = new CompoundTag();
            one.putLong("Cell", cell);
            one.putInt("State", lair.state);
            one.putInt("Tried", lair.tried);
            one.putLong("At", lair.at.asLong());
            one.putLong("Seed", lair.seed);
            one.putInt("Done", lair.done);
            one.putLong("Next", lair.next);
            list.add(one);
        });
        return list;
    }

    // ---------- Где можно ----------

    /** Внутри границы мира и не дальше world_range от точки появления. */
    static boolean allowed(ServerLevel level, double x, double z) {
        BlockPos spawn = level.getSharedSpawnPos();
        return Math.abs(x - spawn.getX()) < Rules.WORLD_RANGE.get() && Math.abs(z - spawn.getZ()) < Rules.WORLD_RANGE.get()
                && level.getWorldBorder().isWithinBounds(BlockPos.containing(x, 64, z));
    }

    /** Рядом чей-то дом: ангар, кровать или точка появления мира. */
    private static boolean settled(ServerLevel level, double x, double z) {
        BlockPos spawn = level.getSharedSpawnPos();
        if (near(spawn, x, z) || Garage.home(level, x, z, MechTuning.HOME_SAFE)) {
            return true;
        }
        for (ServerPlayer player : level.players()) {
            if (player.getRespawnPosition() != null && player.getRespawnDimension() == level.dimension() && near(player.getRespawnPosition(), x, z)) {
                return true;
            }
        }
        return false;
    }

    private static boolean near(BlockPos pos, double x, double z) {
        double dx = pos.getX() - x;
        double dz = pos.getZ() - z;
        return dx * dx + dz * dz < MechTuning.HOME_SAFE * MechTuning.HOME_SAFE;
    }

    private static boolean loaded(ServerLevel level, int x, int z, int r) {
        for (int cx = x - r >> 4; cx <= x + r >> 4; cx++) {
            for (int cz = z - r >> 4; cz <= z + r >> 4; cz++) {
                if (level.getChunkSource().getChunkNow(cx, cz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Блок, который встречается сам по себе. Всё остальное считается чьей-то постройкой. */
    static boolean natural(BlockState state) {
        return ground(state) || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS) || state.is(Tags.Blocks.ORES)
                || state.canBeReplaced() && state.getFluidState().isEmpty() || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM)
                || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BAMBOO) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.BEE_NEST);
    }

    private static boolean ground(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.SNOW)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE) || state.is(Blocks.CALCITE) || state.is(Blocks.PACKED_ICE);
    }

    /** Годится ли место: ровно, сухо и ничего не построено ни сверху, ни под землёй. Возвращает высоту земли или null. */
    @Nullable
    private static Integer survey(ServerLevel level, int x, int z, int r, int below, int steep) {
        List<Integer> heights = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - 1;
                int y = top;
                for (; y > top - 40; y--) {
                    BlockState state = level.getBlockState(pos.set(x + dx, y, z + dz));
                    if (ground(state)) {
                        break;
                    }
                    if (!state.isAir() && !natural(state)) {
                        return null; // вода, крыша, забор
                    }
                }
                if (y <= top - 40) {
                    return null;
                }
                heights.add(y);
                for (int deep = 1; deep <= below + 4; deep++) {
                    BlockState state = level.getBlockState(pos.set(x + dx, y - deep, z + dz));
                    if (!state.isAir() && !natural(state)) {
                        return null; // чей-то подвал
                    }
                }
            }
        }
        heights.sort(null);
        int low = heights.get(heights.size() / 20);
        int high = heights.get(heights.size() * 19 / 20);
        return high - low > steep ? null : heights.get(heights.size() / 2);
    }

    // ---------- Каждый тик ----------

    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.players().isEmpty()) {
            return;
        }
        Wilds wilds = of(level);
        long time = level.getGameTime();
        wilds.build(level);
        if (time % 40 == 7) {
            wilds.look(level);
        }
        if (time % 40 == 27) {
            wilds.wrecks(level);
        }
        if (time % 1200 == 11 && level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            for (ServerPlayer player : List.copyOf(level.players())) {
                if (!player.isSpectator() && level.random.nextFloat() < MechTuning.ROAMER_CHANCE * (level.isNight() ? 2 : 1)) {
                    roamer(level, player);
                }
            }
        }
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | cz & 0xFFFFFFFFL;
    }

    /** Место попытки в клетке: не у самого края, чтобы соседние логова не сошлись. */
    private static BlockPos spot(ServerLevel level, int cx, int cz, int tried) {
        Random random = new Random(level.getSeed() * 31 + cx * 341873128712L + cz * 132897987541L + tried * 7919L);
        int free = MechTuning.LAIR_CELL - 160;
        return new BlockPos(cx * MechTuning.LAIR_CELL + 80 + random.nextInt(free), 0, cz * MechTuning.LAIR_CELL + 80 + random.nextInt(free));
    }

    private static double flat(ServerPlayer player, BlockPos pos) {
        double dx = player.getX() - pos.getX();
        double dz = player.getZ() - pos.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Ближайший игрок к точке, в блоках. */
    private static double closest(ServerLevel level, BlockPos pos) {
        double least = 1.0E9;
        for (ServerPlayer player : level.players()) {
            least = Math.min(least, flat(player, pos));
        }
        return least;
    }

    /** Проверяет клетки вокруг игроков: выбрать место, вернуть титана. */
    private void look(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            int px = Math.floorDiv(player.blockPosition().getX(), MechTuning.LAIR_CELL);
            int pz = Math.floorDiv(player.blockPosition().getZ(), MechTuning.LAIR_CELL);
            for (int cx = px - 1; cx <= px + 1; cx++) {
                for (int cz = pz - 1; cz <= pz + 1; cz++) {
                    Lair lair = lairs.computeIfAbsent(key(cx, cz), id -> new Lair());
                    if (lair.state == NEW) {
                        choose(level, lair, cx, cz);
                    } else if (lair.state == READY && lair.next >= 0 && level.getGameTime() >= lair.next) {
                        double far = closest(level, lair.at);
                        if (far > 40 && far < MechTuning.LAIR_FAR && loaded(level, lair.at.getX(), lair.at.getZ(), 8)) {
                            lord(level, lair);
                        }
                    }
                }
            }
        }
    }

    private void choose(ServerLevel level, Lair lair, int cx, int cz) {
        BlockPos at = spot(level, cx, cz, lair.tried);
        if (allowed(level, at.getX(), at.getZ()) && !settled(level, at.getX(), at.getZ())) {
            double far = closest(level, at);
            if (far < MechTuning.LAIR_NEAR || far > MechTuning.LAIR_FAR || !loaded(level, at.getX(), at.getZ(), LairPlan.EDGE + 1)) {
                return; // подойдут - проверим
            }
            Integer y = survey(level, at.getX(), at.getZ(), LairPlan.EDGE, LairPlan.BELOW, 6);
            if (y != null && y - LairPlan.BELOW > level.getMinBuildHeight() + 4 && y + LairPlan.SKY < level.getMaxBuildHeight()) {
                found(lair, at.atY(y), level.random.nextLong());
                return;
            }
        }
        if (++lair.tried >= TRIES) {
            lair.state = NONE;
        }
        setDirty();
    }

    private void found(Lair lair, BlockPos at, long seed) {
        lair.at = at;
        lair.seed = seed;
        lair.done = 0;
        lair.state = BUILDING;
        setDirty();
    }

    // ---------- Стройка ----------

    /** Ставит понемногу, чтобы сервер не дёрнулся. */
    private void build(ServerLevel level) {
        for (Lair lair : lairs.values()) {
            if (lair.state != BUILDING || !loaded(level, lair.at.getX(), lair.at.getZ(), LairPlan.EDGE + 1)) {
                continue;
            }
            if (plan == null || planned != lair.seed) {
                plan = LairPlan.of(lair.seed);
                planned = lair.seed;
            }
            int till = Math.min(plan.size(), lair.done + 500);
            for (; lair.done < till; lair.done++) {
                LairPlan.Cell cell = plan.get(lair.done);
                place(level, lair.at.offset(cell.x(), cell.y(), cell.z()), cell.kind());
            }
            if (lair.done >= plan.size()) {
                lair.state = READY;
                plan = null;
                junk(level, lair.seed, Vec3.atBottomCenterOf(lair.at).add(0, LairPlan.floor(7.5) + 1.2, 0), 7.5, 3);
                lord(level, lair);
            }
            setDirty();
            return; // по одному за раз
        }
    }

    private static void place(ServerLevel level, BlockPos pos, byte kind) {
        BlockState now = level.getBlockState(pos);
        if (now.hasBlockEntity() && !now.is(Blocks.BEE_NEST) || kind == LairPlan.AIR && now.isAir() || kind == LairPlan.FILL && !now.getCollisionShape(level, pos).isEmpty()) {
            return;
        }
        BlockState next = switch (kind) {
            case LairPlan.AIR -> Blocks.AIR.defaultBlockState();
            case LairPlan.GRAVEL -> Blocks.TUFF.defaultBlockState();
            case LairPlan.SLAG -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            case LairPlan.RUST -> Blocks.WAXED_EXPOSED_COPPER.defaultBlockState();
            case LairPlan.OLD -> Blocks.WAXED_WEATHERED_COPPER.defaultBlockState();
            case LairPlan.GREEN -> Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
            case LairPlan.PLATES -> Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState();
            case LairPlan.GRATE -> Blocks.WAXED_WEATHERED_COPPER_GRATE.defaultBlockState();
            case LairPlan.BARS -> Blocks.IRON_BARS.defaultBlockState();
            case LairPlan.BONE -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case LairPlan.HAY -> Blocks.HAY_BLOCK.defaultBlockState();
            case LairPlan.CHEST -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
            case LairPlan.SMOKE -> Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true);
            default -> Blocks.COARSE_DIRT.defaultBlockState();
        };
        // Соседей не будим: недостроенное не должно сыпаться и растекаться.
        level.setBlock(pos, next, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (kind == LairPlan.CHEST) {
            RandomizableContainer.setBlockEntityLootTable(level, level.random, pos, FINDS);
        }
    }

    /** Пара обычных деталей валяется в логове: их можно унести и не будя хозяина. */
    private static void junk(ServerLevel level, long seed, Vec3 at, double far, int count) {
        Random random = new Random(seed ^ 77);
        for (int i = 0; i < count; i++) {
            LooseLimb limb = MechForgeMod.LOOSE_LIMB.get().create(level);
            if (limb == null) {
                return;
            }
            double a = random.nextDouble() * Math.PI * 2;
            Build build = Titans.roll(random, false, RobotFiles.clan(level, BlockPos.containing(at), level.random)).leveled(0);
            int which = Limbs.exists(build, Limbs.TAIL) && random.nextInt(4) == 0 ? Limbs.TAIL : random.nextInt(3);
            limb.lie(build, which, at.add(Math.cos(a) * far, 0, Math.sin(a) * far), random.nextFloat() * 360);
            level.addFreshEntity(limb);
        }
    }

    // ---------- Старые обломки ----------

    /** Как логова, только мельче и без хозяина: ставятся сразу целиком, пока игрок ещё не видит. */
    private void wrecks(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            int px = Math.floorDiv(player.blockPosition().getX(), MechTuning.WRECK_CELL);
            int pz = Math.floorDiv(player.blockPosition().getZ(), MechTuning.WRECK_CELL);
            for (int cx = px - 1; cx <= px + 1; cx++) {
                for (int cz = pz - 1; cz <= pz + 1; cz++) {
                    Lair wreck = wrecks.computeIfAbsent(key(cx, cz), id -> new Lair());
                    if (wreck.state == NEW && wreck(level, wreck, cx, cz)) {
                        return; // по одному за раз
                    }
                }
            }
        }
    }

    private boolean wreck(ServerLevel level, Lair wreck, int cx, int cz) {
        Random random = new Random(level.getSeed() * 37 + cx * 132897987541L + cz * 341873128712L + wreck.tried * 6151L);
        if (wreck.tried == 0 && random.nextFloat() < MechTuning.WRECK_NONE) {
            wreck.state = NONE;
            setDirty();
            return false;
        }
        int free = MechTuning.WRECK_CELL - 40;
        BlockPos at = new BlockPos(cx * MechTuning.WRECK_CELL + 20 + random.nextInt(free), 0, cz * MechTuning.WRECK_CELL + 20 + random.nextInt(free));
        boolean fits = allowed(level, at.getX(), at.getZ()) && !settled(level, at.getX(), at.getZ());
        for (Lair lair : lairs.values()) {
            double dx = lair.at.getX() - at.getX();
            double dz = lair.at.getZ() - at.getZ();
            fits &= lair.state != READY && lair.state != BUILDING || dx * dx + dz * dz > MechTuning.WRECK_APART * MechTuning.WRECK_APART;
        }
        if (fits) {
            double far = closest(level, at);
            if (far < MechTuning.LAIR_NEAR || far > MechTuning.LAIR_FAR || !loaded(level, at.getX(), at.getZ(), WreckPlan.EDGE + 1)) {
                return false; // подойдут - проверим
            }
            Integer y = survey(level, at.getX(), at.getZ(), WreckPlan.EDGE, WreckPlan.BELOW, 3);
            if (y != null) {
                ruin(level, wreck, at.atY(y));
                return true;
            }
        }
        if (++wreck.tried >= TRIES) {
            wreck.state = NONE;
        }
        setDirty();
        return false;
    }

    private void ruin(ServerLevel level, Lair wreck, BlockPos at) {
        wreck.at = at;
        wreck.seed = level.random.nextLong();
        wreck.state = READY;
        for (LairPlan.Cell cell : WreckPlan.of(wreck.seed)) {
            place(level, at.offset(cell.x(), cell.y(), cell.z()), cell.kind());
        }
        junk(level, wreck.seed, Vec3.atBottomCenterOf(at).add(0, 2.2, 0), 8, 1 + (int) (wreck.seed & 1));
        setDirty();
    }

    private void lord(ServerLevel level, Lair lair) {
        BlockPos middle = lair.at.above(LairPlan.floor(0) + 1);
        lair.next = -1;
        setDirty();
        spawn(level, Vec3.atBottomCenterOf(middle), true, middle);
    }

    /** Титан логова погиб: место займёт следующий. */
    void fell(ServerLevel level, BlockPos home) {
        for (Lair lair : lairs.values()) {
            if (lair.state == READY && lair.at.closerThan(home, 12)) {
                lair.next = level.getGameTime() + MechTuning.LAIR_REST;
                setDirty();
            }
        }
    }

    // ---------- Появление ----------

    @Nullable
    private static Titan spawn(ServerLevel level, Vec3 at, boolean lord, @Nullable BlockPos home) {
        return spawn(level, at, lord, home, RobotFiles.clan(level, BlockPos.containing(at), level.random));
    }

    /** См. MechApi. */
    @Nullable
    static Titan summon(ServerLevel level, Vec3 at, boolean lord, @Nullable String name) {
        Titans.Clan clan = name == null ? null : RobotFiles.clan(name);
        return spawn(level, at, lord, null, clan != null ? clan : RobotFiles.clan(level, BlockPos.containing(at), level.random));
    }

    @Nullable
    private static Titan spawn(ServerLevel level, Vec3 at, boolean lord, @Nullable BlockPos home, Titans.Clan clan) {
        Titan titan = MechForgeMod.TITAN.get().create(level);
        if (titan == null) {
            return null;
        }
        Random random = new Random(level.random.nextLong());
        titan.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        Build build = Titans.roll(random, lord, clan);
        for (int tries = 0; tries < 12 && !titan.fits(build, at); tries++) {
            build = Titans.roll(random, lord, clan);
        }
        if (home == null && !titan.fits(build, at)) {
            return null;
        }
        titan.wake(build, lord, home);
        level.addFreshEntity(titan);
        return titan;
    }

    private static void roamer(ServerLevel level, ServerPlayer player) {
        if (!level.getEntitiesOfClass(Titan.class, new AABB(player.position(), player.position()).inflate(170)).isEmpty()) {
            return;
        }
        for (int tries = 0; tries < 12; tries++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double far = MechTuning.ROAMER_NEAR + level.random.nextDouble() * (MechTuning.ROAMER_FAR - MechTuning.ROAMER_NEAR);
            int x = (int) Math.floor(player.getX() + Math.cos(a) * far);
            int z = (int) Math.floor(player.getZ() + Math.sin(a) * far);
            if (!allowed(level, x, z) || !loaded(level, x, z, 4) || settled(level, x, z)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (ground(level.getBlockState(new BlockPos(x, y - 1, z))) && spawn(level, new Vec3(x + 0.5, y, z + 0.5), false, null) != null) {
                return;
            }
        }
    }

    // ---------- Команды для проверки: только с правами оператора ----------

    /** /titan spawn lord abyss: зовёт туда, где стоит сама команда, поэтому годится для командных блоков, датапаков и порталов. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> kind(String name, boolean lord) {
        return Commands.literal(name).executes(context -> summon(context.getSource(), lord, null))
                .then(Commands.argument("clan", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(RobotFiles.names(), builder))
                        .executes(context -> summon(context.getSource(), lord, com.mojang.brigadier.arguments.StringArgumentType.getString(context, "clan"))));
    }

    private static int summon(CommandSourceStack source, boolean lord, @Nullable String clan) {
        if (clan != null && RobotFiles.clan(clan) == null) {
            source.sendFailure(Component.translatable("message.mechforge.no_clan", clan));
            return 0;
        }
        Titan titan = summon(source.getLevel(), source.getPosition(), lord, clan);
        source.sendSuccess(() -> Component.translatable(titan == null ? "message.mechforge.titan_room" : "message.mechforge.titan_here"), false);
        return titan == null ? 0 : Command.SINGLE_SUCCESS;
    }

    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("titan").requires(source -> source.hasPermission(2))
                .then(Commands.literal("here").executes(context -> call(context.getSource(), false)))
                .then(Commands.literal("lord").executes(context -> call(context.getSource(), true)))
                .then(Commands.literal("spawn").then(kind("roamer", false)).then(kind("lord", true)))
                .then(Commands.literal("lair").executes(context -> lair(context.getSource())))
                .then(Commands.literal("wreck").executes(context -> wreck(context.getSource())))
                .then(Commands.literal("where").executes(context -> where(context.getSource()))));
    }

    /** Точка в blocks блоках перед игроком. */
    private static Vec3 ahead(ServerPlayer player, int blocks) {
        Vec3 at = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(blocks));
        return new Vec3(at.x, player.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z)), at.z);
    }

    private static int call(CommandSourceStack source, boolean lord) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Titan titan = spawn(player.serverLevel(), ahead(player, 14), lord, null);
        source.sendSuccess(() -> Component.translatable(titan == null ? "message.mechforge.titan_room" : "message.mechforge.titan_here"), false);
        return titan == null ? 0 : Command.SINGLE_SUCCESS;
    }

    /** Строит логово в 45 блоках впереди, если место подходит. */
    private static int lair(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos at = BlockPos.containing(ahead(player, 45));
        Integer y = level.dimension() == Level.OVERWORLD && loaded(level, at.getX(), at.getZ(), LairPlan.EDGE + 1) ? survey(level, at.getX(), at.getZ(), LairPlan.EDGE, LairPlan.BELOW, 6) : null;
        if (y == null) {
            source.sendSuccess(() -> Component.translatable("message.mechforge.lair_bad"), false);
            return 0;
        }
        Wilds wilds = of(level);
        Lair lair = new Lair();
        // Ключ вне сетки клеток: такое логово лишнее, обычные оно не заменяет.
        wilds.lairs.put(Long.MIN_VALUE + wilds.lairs.size(), lair);
        wilds.found(lair, at.atY(y), level.random.nextLong());
        source.sendSuccess(() -> Component.translatable("message.mechforge.lair_here", at.getX(), y, at.getZ()), false);
        return Command.SINGLE_SUCCESS;
    }

    /** Ставит обломки в 22 блоках впереди, если место подходит. */
    private static int wreck(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos at = BlockPos.containing(ahead(player, 22));
        Integer y = level.dimension() == Level.OVERWORLD && loaded(level, at.getX(), at.getZ(), WreckPlan.EDGE + 1) ? survey(level, at.getX(), at.getZ(), WreckPlan.EDGE, WreckPlan.BELOW, 3) : null;
        if (y == null) {
            source.sendSuccess(() -> Component.translatable("message.mechforge.lair_bad"), false);
            return 0;
        }
        Wilds wilds = of(level);
        Lair one = new Lair();
        wilds.wrecks.put(Long.MIN_VALUE + wilds.wrecks.size(), one);
        wilds.ruin(level, one, at.atY(y));
        source.sendSuccess(() -> Component.translatable("message.mechforge.wreck_here"), false);
        return Command.SINGLE_SUCCESS;
    }

    /** Ближайшее готовое логово, а если такого нет, ближайшее место, где оно может появиться. */
    private static int where(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        Wilds wilds = of(level);
        BlockPos ready = nearest(player, wilds.lairs.values().stream().filter(lair -> lair.state == READY).map(lair -> lair.at).toList());
        if (ready != null) {
            source.sendSuccess(() -> Component.translatable("message.mechforge.lair_at", ready.getX(), ready.getY(), ready.getZ(), Math.round(flat(player, ready))), false);
            return Command.SINGLE_SUCCESS;
        }
        List<BlockPos> maybe = new ArrayList<>();
        int px = Math.floorDiv(player.blockPosition().getX(), MechTuning.LAIR_CELL);
        int pz = Math.floorDiv(player.blockPosition().getZ(), MechTuning.LAIR_CELL);
        for (int cx = px - 2; cx <= px + 2; cx++) {
            for (int cz = pz - 2; cz <= pz + 2; cz++) {
                Lair lair = wilds.lairs.get(key(cx, cz));
                BlockPos at = spot(level, cx, cz, lair == null ? 0 : lair.tried);
                if ((lair == null || lair.state == NEW) && allowed(level, at.getX(), at.getZ()) && !settled(level, at.getX(), at.getZ())) {
                    maybe.add(at);
                }
            }
        }
        BlockPos best = nearest(player, maybe);
        source.sendSuccess(() -> best == null ? Component.translatable("message.mechforge.lair_none")
                : Component.translatable("message.mechforge.lair_maybe", best.getX(), best.getZ(), Math.round(flat(player, best))), false);
        return best == null ? 0 : Command.SINGLE_SUCCESS;
    }

    @Nullable
    private static BlockPos nearest(ServerPlayer player, Collection<BlockPos> all) {
        BlockPos best = null;
        for (BlockPos pos : all) {
            best = best == null || flat(player, pos) < flat(player, best) ? pos : best;
        }
        return best;
    }
}
