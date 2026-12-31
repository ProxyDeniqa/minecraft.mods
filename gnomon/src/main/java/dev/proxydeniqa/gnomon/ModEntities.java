package dev.proxydeniqa.gnomon;

import dev.proxydeniqa.gnomon.boss.BossEntity;
import dev.proxydeniqa.gnomon.boss.BossKind;
import dev.proxydeniqa.gnomon.boss.FxEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Gnomon.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Gnomon.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Gnomon.ID);

    public static final Map<BossKind, DeferredHolder<EntityType<?>, EntityType<BossEntity>>> BOSSES = new EnumMap<>(BossKind.class);
    public static final Map<BossKind, DeferredItem<DeferredSpawnEggItem>> EGGS = new EnumMap<>(BossKind.class);
    public static final DeferredHolder<EntityType<?>, EntityType<FxEntity>> FX = TYPES.register("fx", () -> EntityType.Builder.<FxEntity>of(FxEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).noSummon().fireImmune().build("fx"));

    static {
        for (BossKind kind : BossKind.values()) {
            var type = TYPES.register(kind.id, () -> EntityType.Builder.<BossEntity>of((t, level) -> new BossEntity(t, level, kind), MobCategory.MONSTER)
                    .sized(kind.width, kind.height).clientTrackingRange(10).updateInterval(2).fireImmune().build(kind.id));
            BOSSES.put(kind, type);
            EGGS.put(kind, ITEMS.register(kind.id + "_spawn_egg", () -> new DeferredSpawnEggItem(type, kind.eggBase, kind.eggSpots, new Item.Properties())));
        }
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.gnomon")).icon(ModEntities::invitation).displayItems((parameters, output) -> {
            output.accept(invitation());
            EGGS.values().forEach(output::accept);
        }).build());
    }

    private ModEntities() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> BOSSES.forEach((kind, type) -> event.put(type.get(), BossEntity.attributes(kind).build())));
    }

    /** The same stack the recipe gives. */
    private static ItemStack invitation() {
        ItemStack stack = new ItemStack(Items.CARROT_ON_A_STICK);
        CompoundTag tag = new CompoundTag();
        tag.putString("gnomon", "invite");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(7310001));
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("gnomon.item.invite").withStyle(s -> s.withItalic(false)));
        return stack;
    }
}
