package com.proxydeniqa.mechforge;

import com.proxydeniqa.mechforge.client.HeadFx;
import com.proxydeniqa.mechforge.client.MechClient;
import com.proxydeniqa.mechforge.client.SkillFx;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.joml.Vector3f;

/** Меню ангара, команды пилота и разовые эффекты. Всё проверяет сервер. */
public final class MechNetwork {
    public static final int ATTACK_ON = 0;
    public static final int ATTACK_OFF = 1;
    public static final int JUMP = 2;
    public static final int VOICE = 3;
    /** Главное оружие головы. */
    public static final int FIRE_ON = 4;
    public static final int FIRE_OFF = 5;
    public static final int TAIL = 6;
    public static final int WINGS_ON = 7;
    public static final int WINGS_OFF = 8;
    /** Приёмы: клавиши 1-4, номера подряд. */
    public static final int SKILL_1 = 11;
    public static final int SKILL_2 = 12;
    public static final int SKILL_3 = 13;
    public static final int SKILL_4 = 14;

    /** Притянуть и приварить свою деталь из кабины. */
    public static final int WELD = 15;

    /** Гарпун, сонар и пластинка: работают из кабины. */
    public static final int SPEAR = 16;
    public static final int SONAR = 17;
    public static final int MUSIC = 18;
    /** Рывок ранца в сторону. */
    public static final int DODGE = 19;
    /** Открыть сундук за спиной. */
    public static final int CHEST = 20;
    /** Рука-крюк: бросить или отцепить. */
    public static final int HOOK = 21;

    public static final int FX_HIT = 0;
    public static final int FX_CUT = 1;
    public static final int FX_LAND = 2;
    public static final int FX_DIG = 3;
    public static final int FX_BREAK = 4;
    public static final int FX_REPAIR = 5;
    public static final int FX_FIRE = 6;
    public static final int FX_LASER = 7;
    public static final int FX_SURGE = 8;
    public static final int FX_FUME = 9;
    public static final int FX_SHOCK = 10;
    public static final int FX_STING = 11;
    public static final int FX_ARC = 12;
    /** Деталь прокачана: power - слот. */
    public static final int FX_UPGRADE = 14;
    /** Ток ядра Грозы скакнул на соседа. */
    public static final int FX_JOLT = 15;
    /** Ноги врага вмёрзли в лёд: power - ширина. */
    public static final int FX_FREEZE = 16;
    /** Метеорный прыжок закончился ударом. */
    public static final int FX_SLAM = 17;
    public static final int FX_BOOM = 18;
    public static final int FX_METEOR = 19;
    public static final int FX_BOLT = 20;
    public static final int FX_COLLAPSE = 21;
    /** Щит принял удар: at - точка купола, power 1 = разбит. */
    public static final int FX_GUARD = 22;

    /** Деталь оторвало и приварило обратно: power - номер из Limbs. */
    public static final int FX_TEAR = 23;
    public static final int FX_WELD = 24;

    /** Удар клешнёй: power - разгон 0..0.6. */
    public static final int FX_CLAW = 25;
    /** Плазма попала: dir - наружу от того, во что. */
    public static final int FX_SPLASH = 26;
    /** Крик ворона: power - дальность. */
    public static final int FX_SCREAM = 27;
    /** Робота покрасили: power - цвет. */
    public static final int FX_PAINT = 28;
    /** Титан перешёл в новую фазу: power - её номер. */
    public static final int FX_PHASE = 29;

    private static final StreamCodec<RegistryFriendlyByteBuf, Build> BUILD = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Build::parts, ByteBufCodecs.VAR_INT, Build::levels, ByteBufCodecs.INT, Build::armor, ByteBufCodecs.INT, Build::trim, ByteBufCodecs.INT, Build::neon,
            ByteBufCodecs.VAR_INT, Build::left, Build::of);

    /** Сервер открывает меню: что игрок собрал раньше, где стоит его робот и какие детали уже его и какие из них трофеи (биты Price.bit). */
    public record Open(BlockPos hangar, Build build, String name, int state, BlockPos mech, long owned, long trophies) implements CustomPacketPayload {
        public static final int NONE = 0;
        public static final int HERE = 1;
        public static final int AWAY = 2;
        public static final CustomPacketPayload.Type<Open> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((buf, open) -> {
            BlockPos.STREAM_CODEC.encode(buf, open.hangar);
            BUILD.encode(buf, open.build);
            buf.writeUtf(open.name);
            buf.writeVarInt(open.state);
            BlockPos.STREAM_CODEC.encode(buf, open.mech);
            buf.writeLong(open.owned);
            buf.writeLong(open.trophies);
        }, buf -> new Open(BlockPos.STREAM_CODEC.decode(buf), BUILD.decode(buf), buf.readUtf(), buf.readVarInt(), BlockPos.STREAM_CODEC.decode(buf), buf.readLong(), buf.readLong()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Кнопка «Собрать». */
    public record Assemble(BlockPos hangar, Build build, String name) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Assemble> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("assemble"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Assemble> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Assemble::hangar, BUILD, Assemble::build, ByteBufCodecs.STRING_UTF8, Assemble::name, Assemble::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Кнопка «+» у детали: слот и какая деталь в нём выбрана. */
    public record Raise(BlockPos hangar, int slot, int option) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Raise> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("raise"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Raise> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Raise::hangar, ByteBufCodecs.VAR_INT, Raise::slot, ByteBufCodecs.VAR_INT, Raise::option, Raise::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Ответ на неё: какие уровни теперь. */
    public record Levels(int levels) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Levels> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("levels"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Levels> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Levels::levels, Levels::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Order(int order) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Order> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Order::order, Order::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Разовый эффект: где, куда направлен, сила. */
    public record Shown(int what, int mech, Vector3f at, Vector3f dir, float power) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shown> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shown::what, ByteBufCodecs.VAR_INT, Shown::mech,
                ByteBufCodecs.VECTOR3F, Shown::at, ByteBufCodecs.VECTOR3F, Shown::dir, ByteBufCodecs.FLOAT, Shown::power, Shown::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Приём что-то выпустил в мир: гарпун, ракету, метеор, дыру. prey - номер цели или -1. */
    public record Cast(int mech, int skill, Vector3f at, Vector3f dir, Vector3f to, int prey) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Cast> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("cast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cast::mech, ByteBufCodecs.VAR_INT, Cast::skill, ByteBufCodecs.VECTOR3F, Cast::at,
                ByteBufCodecs.VECTOR3F, Cast::dir, ByteBufCodecs.VECTOR3F, Cast::to, ByteBufCodecs.VAR_INT, Cast::prey, Cast::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Блоки, раскалённые лучом: где и насколько, 0..255. */
    public record Heated(List<Long> positions, List<Integer> values) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Heated> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("heated"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Heated> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Heated::positions,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Heated::values, Heated::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Блоки, расколотые лучом: клиент рисует обломки. */
    public record Broken(List<Long> positions, List<Integer> states, Vector3f push, float force) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Broken> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("broken"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Broken> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Broken::positions,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Broken::states,
                ByteBufCodecs.VECTOR3F, Broken::push, ByteBufCodecs.FLOAT, Broken::force, Broken::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Кого сейчас держит током купол. */
    public record Shocked(int mech, List<Integer> victims) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shocked> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("shocked"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shocked> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shocked::mech, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Shocked::victims, Shocked::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Робота толкнули ударом. Ходит он на клиенте пилота, поэтому и толчок считает клиент. */
    public record Shoved(Vector3f push) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shoved> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("shoved"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shoved> CODEC = StreamCodec.composite(ByteBufCodecs.VECTOR3F, Shoved::push, Shoved::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Числа из файлов сервера: только то, что отличается от обычных. */
    public record Tuned(String numbers) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Tuned> TYPE = new CustomPacketPayload.Type<>(MechForgeMod.id("tuned"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tuned> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Tuned::numbers, Tuned::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("13");
        registrar.playToServer(Assemble.TYPE, Assemble.CODEC, MechNetwork::handleAssemble);
        registrar.playToServer(Raise.TYPE, Raise.CODEC, MechNetwork::handleRaise);
        registrar.playToClient(Levels.TYPE, Levels.CODEC, MechNetwork::handleLevels);
        registrar.playToServer(Order.TYPE, Order.CODEC, MechNetwork::handleOrder);
        registrar.playToClient(Open.TYPE, Open.CODEC, MechNetwork::handleOpen);
        registrar.playToClient(Shown.TYPE, Shown.CODEC, MechNetwork::handleShown);
        registrar.playToClient(Cast.TYPE, Cast.CODEC, MechNetwork::handleCast);
        registrar.playToClient(Heated.TYPE, Heated.CODEC, MechNetwork::handleHeated);
        registrar.playToClient(Broken.TYPE, Broken.CODEC, MechNetwork::handleBroken);
        registrar.playToClient(Shocked.TYPE, Shocked.CODEC, MechNetwork::handleShocked);
        registrar.playToClient(Tuned.TYPE, Tuned.CODEC, (payload, context) -> {
            if (!Numbers.pack().equals(payload.numbers())) { // в одиночной игре числа у сервера и клиента общие
                Numbers.unpack(payload.numbers());
            }
        });
        registrar.playToClient(Shoved.TYPE, Shoved.CODEC, MechNetwork::handleShoved);
    }

    private static void handleAssemble(Assemble payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Garage.assemble(player, payload.hangar(), payload.build(), payload.name());
        }
    }

    private static void handleRaise(Raise payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Garage.upgrade(player, payload.hangar(), payload.slot(), payload.option());
        }
    }

    private static void handleLevels(Levels payload, IPayloadContext context) {
        MechClient.levels(payload.levels());
    }

    private static void handleOrder(Order payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof Mech mech && mech.getControllingPassenger() == player) {
            mech.order(player, payload.order());
        }
    }

    private static void handleOpen(Open payload, IPayloadContext context) {
        MechClient.open(payload);
    }

    private static void handleShown(Shown payload, IPayloadContext context) {
        MechClient.show(payload.what(), payload.mech(), new Vec3(payload.at()), new Vec3(payload.dir()), payload.power());
    }

    private static void handleCast(Cast payload, IPayloadContext context) {
        if (payload.skill() >= 0 && payload.skill() < Skill.values().length) {
            SkillFx.cast(payload.mech(), Skill.values()[payload.skill()], new Vec3(payload.at()), new Vec3(payload.dir()), new Vec3(payload.to()), payload.prey());
        }
    }

    private static void handleHeated(Heated payload, IPayloadContext context) {
        HeadFx.heated(payload.positions(), payload.values());
    }

    private static void handleBroken(Broken payload, IPayloadContext context) {
        HeadFx.broken(payload.positions(), payload.states(), new Vec3(payload.push()), payload.force());
    }

    private static void handleShocked(Shocked payload, IPayloadContext context) {
        HeadFx.shocked(payload.mech(), payload.victims());
    }

    private static void handleShoved(Shoved payload, IPayloadContext context) {
        MechClient.shoved(new Vec3(payload.push()));
    }

    private MechNetwork() {}
}
