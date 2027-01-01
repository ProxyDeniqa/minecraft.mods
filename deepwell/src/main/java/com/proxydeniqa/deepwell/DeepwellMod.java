package com.proxydeniqa.deepwell;

import com.mojang.serialization.MapCodec;
import com.proxydeniqa.deepwell.land.EdgeBlocks;
import com.proxydeniqa.deepwell.land.EdgeGenerator;
import com.proxydeniqa.deepwell.land.TollGenerator;
import com.proxydeniqa.deepwell.life.Nature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Бездна, аддон к Mech Forge. Живые звери, воздух, слои 1 и 2, см. ABYSS_PLAN.md. */
@Mod(DeepwellMod.MODID)
public class DeepwellMod {
    public static final String MODID = "deepwell";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);

    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, MODID);
    /** Слои бездны, отдельные измерения. */
    public static final ResourceKey<Level> LAYER_1 = ResourceKey.create(Registries.DIMENSION, id("layer_1")), LAYER_2 = ResourceKey.create(Registries.DIMENSION, id("layer_2"));

    static {
        GENERATORS.register("edge", () -> EdgeGenerator.CODEC);
        GENERATORS.register("toll", () -> TollGenerator.CODEC);
    }

    /** Два пробных зверя: на них проверяется движок. */
    public static final DeferredHolder<EntityType<?>, EntityType<Beast>> GNAWER = ENTITIES.register("gnawer",
            () -> EntityType.Builder.<Beast>of((type, level) -> new Beast(type, level, Nature.GNAWER), MobCategory.CREATURE).sized(1.35F, 1.3F).clientTrackingRange(8).build("gnawer"));
    public static final DeferredHolder<EntityType<?>, EntityType<Beast>> LISTENER = ENTITIES.register("listener",
            () -> EntityType.Builder.<Beast>of((type, level) -> new Beast(type, level, Nature.LISTENER), MobCategory.MONSTER).sized(1.15F, 2.1F).clientTrackingRange(8).build("listener"));
    private static final DeferredItem<Item> GNAWER_EGG = ITEMS.register("gnawer_spawn_egg", () -> new DeferredSpawnEggItem(GNAWER, 0x6E6A62, 0xE0A03A, new Item.Properties()));
    private static final DeferredItem<Item> LISTENER_EGG = ITEMS.register("listener_spawn_egg", () -> new DeferredSpawnEggItem(LISTENER, 0x2B2F42, 0x7FE8E0, new Item.Properties()));

    public static final DeferredHolder<SoundEvent, SoundEvent> PAW = sound("paw"), CRUNCH = sound("crunch"), GRUNT = sound("grunt"), HISS = sound("hiss"), CRY = sound("cry"),
            CLICK = sound("click"), SNAP = sound("snap"), HURT = sound("hurt"), DEATH = sound("death"),
            HUM = sound("hum"), BREEZE = sound("breeze"), DRIP = sound("drip"), FAR_CALL = sound("far_call");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public DeepwellMod(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        GENERATORS.register(modBus);
        EdgeBlocks.register(modBus);
        modBus.addListener(DeepNetwork::register);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GNAWER.get(), Beast.attributes(40, 10, 0.17, 6).build());
            event.put(LISTENER.get(), Beast.attributes(36, 2, 0.24, 8).build());
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                event.accept(GNAWER_EGG);
                event.accept(LISTENER_EGG);
            }
        });
        NeoForge.EVENT_BUS.addListener(DeepCommand::register);
        Noises.listen();
        Climb.listen();
        Passage.listen();
        Neck.listen();
        PitDigger.listen();
    }
}
