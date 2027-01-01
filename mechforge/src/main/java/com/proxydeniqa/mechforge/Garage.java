package com.proxydeniqa.mechforge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Кто что собрал. Хранится в файле мира: у каждого игрока своя сборка и один робот. */
public final class Garage extends SavedData {
    private static final String FILE = "mechforge_garage";

    /** Запись игрока. serial растёт с каждым новым роботом: старый по нему узнаёт, что его разобрали. */
    static final class Entry {
        Build build = Build.START;
        String name = "";
        int serial;
        @Nullable
        UUID mech;
        String world = "";
        BlockPos at = BlockPos.ZERO;
        BlockPos hangar = BlockPos.ZERO;
        String hangarWorld = "";
        float health = 1;
        boolean broken;
        /** Детали, за которые уже заплачено: биты Price.bit. */
        long owned;
        /** Добытые с титанов: те же биты. Трофей работает на уровень выше. */
        long trophies;
        /** Материалы за детали, которых больше нет: отдаём один раз, у ангара. null = возвращать нечего. */
        @Nullable
        int[] refund;
        /** Топливо в моторе, -1 = робота ещё не было. */
        float fuel = -1;
        /** Медь: сколько тиков темнела и натёрта ли воском. */
        int aged;
        boolean waxed;
        /** На роботе стоит подводный набор: на новом корпусе он снова будет. */
        boolean marine;
        /** Сундук за спиной: вещи хранит гараж, а не робот, поэтому они переживут поломку, пересборку и другой мир. */
        final Trunk trunk = new Trunk();
    }

    /** 27 мест. Крышка на роботе открыта, пока кто-то смотрит внутрь. */
    static final class Trunk extends SimpleContainer {
        @Nullable
        private Mech mech;
        private int eyes;

        Trunk() {
            super(27);
        }

        private void tell() {
            if (mech != null) {
                mech.trunk(eyes > 0, !isEmpty());
            }
        }

        @Override
        public void setChanged() {
            super.setChanged();
            tell();
        }

        @Override
        public boolean stillValid(Player player) {
            return mech != null && mech.isAlive() && mech.own().carries() && mech.isOwner(player) && (player.getVehicle() == mech || player.distanceToSqr(mech) < 64);
        }

        @Override
        public void startOpen(Player player) {
            eyes++;
            tell();
        }

        @Override
        public void stopOpen(Player player) {
            eyes = Math.max(0, eyes - 1);
            tell();
            if (eyes == 0 && mech != null) {
                mech.playSound(SoundEvents.CHEST_CLOSE, 0.6F, 0.85F);
            }
        }
    }

    /** Открывает владельцу сундук его робота. */
    static void trunk(ServerPlayer player, Mech mech) {
        Garage garage = of(player.server);
        Trunk trunk = garage.entry(player.getUUID()).trunk;
        trunk.mech = mech;
        mech.playSound(SoundEvents.CHEST_OPEN, 0.6F, 0.85F);
        player.openMenu(new SimpleMenuProvider((id, bag, who) -> ChestMenu.threeRows(id, bag, trunk), Component.translatable("container.mechforge.chest")));
        garage.setDirty();
    }


    private final Map<UUID, Entry> entries = new HashMap<>();

    static Garage of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Garage::new, Garage::load), FILE);
    }

    Entry entry(UUID player) {
        return entries.computeIfAbsent(player, id -> new Entry());
    }

    private static Garage load(CompoundTag tag, HolderLookup.Provider lookup) {
        Garage garage = new Garage();
        ListTag list = tag.getList("Players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            Entry entry = new Entry();
            entry.build = readBuild(one);
            entry.name = one.getString("Name");
            entry.serial = one.getInt("Serial");
            entry.mech = one.hasUUID("Mech") ? one.getUUID("Mech") : null;
            entry.world = one.getString("World");
            entry.at = BlockPos.of(one.getLong("At"));
            entry.hangar = BlockPos.of(one.getLong("Hangar"));
            entry.hangarWorld = one.getString("HangarWorld");
            entry.health = one.getFloat("Health");
            entry.broken = one.getBoolean("Broken");
            // Миры до 0.5.5: всё, что стоит на роботе, остаётся даром. Счёт дуэлей больше не читаем.
            entry.owned = one.contains("Owned") ? one.getLong("Owned") : entry.serial > 0 ? Price.own(entry.build) : 0;
            entry.trophies = one.getLong("Trophies");
            entry.refund = one.contains("Refund") ? Arrays.copyOf(one.getIntArray("Refund"), Price.KINDS) : null;
            int version = version(one);
            if (version < 2) {
                if (one.contains("Owned")) {
                    entry.refund = Legacy.refund(entry.owned);
                    entry.owned = Legacy.bits(entry.owned);
                }
                entry.trophies = Legacy.bits(entry.trophies);
            }
            if (version < 3) {
                if (one.contains("Owned")) {
                    int[] more = Legacy.refund2(entry.owned);
                    for (int kind = 0; entry.refund != null && kind < more.length; kind++) {
                        more[kind] += entry.refund[kind];
                    }
                    entry.refund = more;
                    entry.owned = Legacy.bits2(entry.owned);
                }
                entry.trophies = Legacy.bits2(entry.trophies);
                garage.setDirty();
            }
            entry.fuel = one.contains("Fuel") ? one.getFloat("Fuel") : -1;
            entry.aged = one.getInt("Aged");
            entry.waxed = one.getBoolean("Waxed");
            entry.marine = one.getBoolean("Marine");
            ContainerHelper.loadAllItems(one.getCompound("Trunk"), entry.trunk.getItems(), lookup);
            garage.entries.put(one.getUUID("Player"), entry);
        }
        return garage;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag list = new ListTag();
        entries.forEach((player, entry) -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Player", player);
            writeBuild(one, entry.build);
            one.putString("Name", entry.name);
            one.putInt("Serial", entry.serial);
            if (entry.mech != null) {
                one.putUUID("Mech", entry.mech);
            }
            one.putString("World", entry.world);
            one.putLong("At", entry.at.asLong());
            one.putLong("Hangar", entry.hangar.asLong());
            one.putString("HangarWorld", entry.hangarWorld);
            one.putFloat("Health", entry.health);
            one.putBoolean("Broken", entry.broken);
            one.putLong("Owned", entry.owned);
            one.putLong("Trophies", entry.trophies);
            if (entry.refund != null) {
                one.putIntArray("Refund", entry.refund);
            }
            one.putFloat("Fuel", entry.fuel);
            one.putInt("Aged", entry.aged);
            one.putBoolean("Waxed", entry.waxed);
            one.putBoolean("Marine", entry.marine);
            one.put("Trunk", ContainerHelper.saveAllItems(new CompoundTag(), entry.trunk.getItems(), lookup));
            list.add(one);
        });
        tag.put("Players", list);
        return tag;
    }

    static void writeBuild(CompoundTag tag, Build build) {
        tag.putInt("Version", Legacy.VERSION);
        tag.putInt("Parts", build.parts());
        tag.putInt("Levels", build.levels());
        tag.putInt("Armor", build.armor());
        tag.putInt("Trim", build.trim());
        tag.putInt("Neon", build.neon());
        tag.putInt("Left", build.left());
    }

    static Build readBuild(CompoundTag tag) {
        return readBuild(tag, -1);
    }

    /** limb - какая деталь этой сборки нужна, -1 = весь робот. Важно для старых: оторванный хвост должен остаться хвостом, даже если у робота были и крылья. */
    static Build readBuild(CompoundTag tag, int limb) {
        int parts = tag.getInt("Parts");
        int levels = tag.getInt("Levels");
        if (version(tag) < 2) {
            parts = Legacy.parts(parts);
        }
        if (version(tag) < 3) {
            levels = Legacy.levels2(parts, levels, limb == Limbs.TAIL);
            parts = Legacy.parts2(parts, limb == Limbs.TAIL);
        }
        return Build.of(parts, levels, tag.getInt("Armor"), tag.getInt("Trim"), tag.getInt("Neon"), tag.getInt("Left"));
    }

    /** Какими номерами записаны детали: 1 = до 2.0, см. Legacy. */
    private static int version(CompoundTag tag) {
        return tag.contains("Version") ? tag.getInt("Version") : 1;
    }

    /** Возвращает материалы за удалённые детали: один раз, сразу в сумку. */
    private static void repay(ServerPlayer player, Garage garage, Entry entry) {
        int[] back = entry.refund;
        if (back == null) {
            return;
        }
        entry.refund = null;
        garage.setDirty();
        if (Arrays.stream(back).sum() > 0) {
            Purse.give(player, back);
            player.displayClientMessage(Component.translatable("message.mechforge.refund"), false);
        }
    }

    // ---------- Меню ----------

    static void open(ServerPlayer player, BlockPos pos) {
        Garage garage = of(player.server);
        Entry entry = garage.entry(player.getUUID());
        repay(player, garage, entry);
        Mech near = nearby(player.serverLevel(), entry, pos);
        int state = entry.mech == null ? MechNetwork.Open.NONE : near != null ? MechNetwork.Open.HERE : MechNetwork.Open.AWAY;
        PacketDistributor.sendToPlayer(player, new MechNetwork.Open(pos, entry.build, entry.name, state, entry.at, entry.owned, entry.trophies));
    }

    /** Робот игрока, если стоит рядом с ангаром. */
    @Nullable
    private static Mech nearby(ServerLevel level, Entry entry, BlockPos pos) {
        return entry.mech != null && level.getEntity(entry.mech) instanceof Mech mech && mech.isAlive()
                && mech.distanceToSqr(Vec3.atCenterOf(pos)) < 28 * 28 ? mech : null;
    }

    /** Кнопка «Собрать». Сервер проверяет всё сам. */
    static void assemble(ServerPlayer player, BlockPos pos, Build asked, String wanted) {
        ServerLevel level = player.serverLevel();
        if (!canUse(player, pos)) {
            return;
        }
        Garage garage = of(player.server);
        Entry entry = garage.entry(player.getUUID());
        // Уровни берём из своей записи: присланным не верим.
        Build build = asked.leveled(entry.build.levels()).crowned(entry.trophies);
        String name = clean(wanted);
        // Новые детали платные, уже собранные - даром.
        int[] bill = player.isCreative() ? new int[Price.KINDS] : Price.bill(Price.cost(build, entry.owned), Purse.count(player));
        if (bill == null) {
            say(player, "no_items");
            return;
        }
        Mech mech = nearby(level, entry, pos);
        if (mech != null) {
            if (mech.isVehicle() || mech.isAssembling()) {
                say(player, "busy");
                return;
            }
            claim(mech, player.getUUID()); // добытое не пропадёт под новой сборкой
            build = asked.leveled(entry.build.levels()).crowned(entry.trophies);
            // Перебираем на месте: новой детали может не хватить места.
            if (!mech.fits(build, mech.position())) {
                Vec3 spot = spot(level, pos, mech, build);
                if (spot == null) {
                    say(player, "no_space");
                    return;
                }
                mech.moveTo(spot.x, spot.y, spot.z, mech.getYRot(), 0);
            }
            mech.assemble(build, name);
        } else {
            Mech fresh = MechForgeMod.MECH.get().create(level);
            if (fresh == null) {
                return;
            }
            Vec3 spot = spot(level, pos, fresh, build);
            if (spot == null) {
                say(player, "no_space");
                return;
            }
            boolean replaced = entry.mech != null;
            entry.serial++;
            entry.mech = fresh.getUUID();
            BlockState state = level.getBlockState(pos);
            fresh.moveTo(spot.x, spot.y, spot.z, state.getValue(HangarBlock.FACING).toYRot(), 0);
            fresh.setOwner(player, entry.serial);
            fresh.assemble(build, name);
            if (entry.build.trim() == build.trim()) {
                fresh.age(entry.aged, entry.waxed);
            }
            fresh.fitMarine(entry.marine);
            fresh.wear(entry.health <= 0 ? 1 : entry.health, entry.broken, entry.fuel);
            level.addFreshEntity(fresh);
            if (replaced) {
                say(player, "replaced"); // старый разберётся сам, когда его увидят
            }
        }
        Purse.take(player, bill);
        Feats.give(player, "assemble");
        entry.owned |= Price.own(build);
        entry.build = build;
        entry.name = name;
        entry.hangar = pos.immutable();
        entry.hangarWorld = level.dimension().location().toString();
        garage.setDirty();
    }

    private static boolean canUse(ServerPlayer player, BlockPos pos) {
        return !player.isSpectator() && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 100 && player.serverLevel().getBlockState(pos).getBlock() instanceof HangarBlock;
    }

    /**
     * Кнопка «+»: поднимает уровень детали за материалы. chosen - какая деталь стоит в меню, робот может быть ещё не собран с ней.
     * Уровень сразу получает и сам робот, если он рядом, а далёкий узнает о нём в keep().
     */
    static void upgrade(ServerPlayer player, BlockPos pos, int slot, int chosen) {
        if (slot < 0 || slot >= Build.SLOTS || !canUse(player, pos)) {
            return;
        }
        Garage garage = of(player.server);
        Entry entry = garage.entry(player.getUUID());
        if (!entry.build.with(slot, Math.floorMod(chosen, Build.options(slot))).upgradable(slot)) {
            return;
        }
        int next = entry.build.level(slot) + 1;
        if (!player.isCreative()) { // в творческом бесплатно
            int[] bill = Price.bill(Price.level(next), Purse.count(player));
            if (bill == null) {
                return;
            }
            Purse.take(player, bill);
        }
        entry.build = entry.build.raised(slot);
        Feats.give(player, next == Build.TOP ? "top" : "upgrade");
        garage.setDirty();
        Mech mech = nearby(player.serverLevel(), entry, pos);
        if (mech != null) {
            mech.tune(entry.build.levels(), slot);
        }
        player.serverLevel().playSound(null, pos, MechSounds.UPGRADE.get(), SoundSource.BLOCKS, 0.9F, 0.88F + 0.06F * next);
        PacketDistributor.sendToPlayer(player, new MechNetwork.Levels(entry.build.levels()));
    }

    static String clean(String name) {
        StringBuilder out = new StringBuilder();
        name.codePoints().filter(c -> c >= 32 && c != 127 && c != 167).limit(MechTuning.NAME_LENGTH).forEach(out::appendCodePoint);
        return out.toString().trim();
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.mechforge." + key), true);
    }

    /** Свободное место: за пультом, потом по сторонам. */
    @Nullable
    private static Vec3 spot(ServerLevel level, BlockPos pos, Mech mech, Build build) {
        Direction front = level.getBlockState(pos).getValue(HangarBlock.FACING);
        Direction[] ways = {front.getOpposite(), front.getClockWise(), front.getCounterClockWise(), front};
        for (int far = 4; far <= 7; far++) {
            for (Direction way : ways) {
                for (int up = 0; up <= 3; up++) {
                    for (int sign = -1; sign <= 1; sign += 2) {
                        Vec3 at = new Vec3(pos.getX() + 0.5 + way.getStepX() * far, pos.getY() + up * sign, pos.getZ() + 0.5 + way.getStepZ() * far);
                        AABB below = new AABB(at.x - 1, at.y - 0.6, at.z - 1, at.x + 1, at.y, at.z + 1);
                        if (mech.fits(build, at) && !level.noCollision(below)) {
                            return at;
                        }
                    }
                }
            }
        }
        return null;
    }

    // ---------- Что сообщает сам робот ----------

    /** false = этого робота уже разобрали, осталась только оболочка. */
    static boolean keep(Mech mech, UUID owner, int serial) {
        if (!(mech.level() instanceof ServerLevel level)) {
            return true;
        }
        Garage garage = of(level.getServer());
        Entry entry = garage.entry(owner);
        if (entry.serial != serial) {
            return false;
        }
        entry.mech = mech.getUUID();
        entry.world = level.dimension().location().toString();
        entry.at = mech.blockPosition();
        entry.fuel = mech.energy();
        entry.health = mech.getHealth() / mech.getMaxHealth();
        entry.broken = mech.isBroken();
        entry.aged = mech.aged();
        entry.waxed = mech.waxed();
        entry.marine = mech.marine();
        mech.trunk(entry.trunk.mech == mech && entry.trunk.eyes > 0, !entry.trunk.isEmpty());
        if (mech.own().levels() != entry.build.levels()) {
            mech.tune(entry.build.levels(), -1); // прокачали, пока был далеко
        }
        garage.setDirty();
        return true;
    }

    /** Робот вернулся к ангару с чужими деталями: они остаются здесь навсегда, даром. */
    static void claim(Mech mech, UUID owner) {
        if (!(mech.level() instanceof ServerLevel level)) {
            return;
        }
        Build[] all = mech.grafts();
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            if (all[limb] != null) {
                int slot = Limbs.slot(limb);
                add(level, owner, slot, all[limb].slot(slot), all[limb].trophy(slot));
                mech.hang(limb);
                Feats.give(level.getPlayerByUUID(owner), "claim");
            }
        }
    }

    /** Деталь теперь принадлежит игроку. trophy - ещё и работает на уровень выше. */
    static void add(ServerLevel level, UUID owner, int slot, int option, boolean trophy) {
        Garage garage = of(level.getServer());
        Entry entry = garage.entry(owner);
        long bit = Price.bit(slot, option);
        boolean fresh = (entry.owned & bit) == 0 || trophy && (entry.trophies & bit) == 0;
        entry.owned |= bit;
        entry.trophies |= trophy ? bit : 0;
        entry.build = entry.build.crowned(entry.trophies);
        garage.setDirty();
        if (level.getPlayerByUUID(owner) instanceof ServerPlayer player) {
            Component name = Component.translatable("part.mechforge." + slot + "." + Build.part(slot, option));
            player.displayClientMessage(Component.translatable("message.mechforge." + (!fresh ? "trophy_have" : trophy ? "trophy" : "trophy_plain"), name), false);
        }
    }

    /** Робота покрасили красителем: в меню ангара тот же цвет. */
    static void paint(ServerLevel level, UUID owner, int channel, int color) {
        Garage garage = of(level.getServer());
        Entry entry = garage.entry(owner);
        entry.build = entry.build.painted(channel, color);
        garage.setDirty();
    }

    /** Чертёж: случайная деталь, которой у игрока ещё нет. false - всё уже есть. */
    static boolean learn(ServerLevel level, Player player) {
        Garage garage = of(level.getServer());
        Entry entry = garage.entry(player.getUUID());
        List<int[]> free = new ArrayList<>();
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            for (int option = 0; option < Build.options(slot); option++) {
                boolean empty = Arrays.stream(Price.part(slot, option)).sum() == 0; // «нет крыльев» и «нет хвоста»
                if (!empty && (entry.owned & Price.bit(slot, option)) == 0) {
                    free.add(new int[] {slot, option});
                }
            }
        }
        if (free.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.mechforge.blueprint_all"), true);
            return false;
        }
        int[] pick = free.get(level.random.nextInt(free.size()));
        entry.owned |= Price.bit(pick[0], pick[1]);
        garage.setDirty();
        player.displayClientMessage(Component.translatable("message.mechforge.blueprint", Component.translatable("part.mechforge." + pick[0] + "." + Build.part(pick[0], pick[1]))), false);
        return true;
    }

    /** Есть ли чей-то дом ближе far: ангар любого игрока. Титаны туда не приходят сами. */
    static boolean home(ServerLevel level, double x, double z, double far) {
        String world = level.dimension().location().toString();
        for (Entry entry : of(level.getServer()).entries.values()) {
            double dx = entry.hangar.getX() - x;
            double dz = entry.hangar.getZ() - z;
            if (entry.hangarWorld.equals(world) && dx * dx + dz * dz < far * far) {
                return true;
            }
        }
        return false;
    }

    /** Робот игрока, если он есть в этом мире и загружен. */
    @Nullable
    static Mech mech(ServerLevel level, UUID owner) {
        Entry entry = of(level.getServer()).entry(owner);
        return entry.mech != null && level.getEntity(entry.mech) instanceof Mech mech && mech.isAlive() ? mech : null;
    }

    /** Тот ли это робот, что сейчас у игрока: деталь от разобранного никому не нужна. */
    static boolean current(ServerLevel level, UUID owner, int serial) {
        return of(level.getServer()).entry(owner).serial == serial;
    }

    /** Стоит ли робот рядом со своим ангаром. */
    static boolean atHome(Mech mech, UUID owner) {
        if (!(mech.level() instanceof ServerLevel level)) {
            return false;
        }
        Entry entry = of(level.getServer()).entry(owner);
        return entry.hangarWorld.equals(level.dimension().location().toString())
                && mech.distanceToSqr(Vec3.atCenterOf(entry.hangar)) < MechTuning.REPAIR_RANGE * MechTuning.REPAIR_RANGE
                && level.getBlockState(entry.hangar).getBlock() instanceof HangarBlock;
    }
}
