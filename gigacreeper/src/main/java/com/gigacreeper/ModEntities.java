package com.gigacreeper;

import com.gigacreeper.entity.Dynamite;
import com.gigacreeper.entity.GigaBoss;
import com.gigacreeper.entity.GuardCreeper;
import com.gigacreeper.entity.MiniCreeper;
import com.gigacreeper.entity.ThrownSword;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, GigaCreeper.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<GigaBoss>> BOSS = TYPES.register("giga_boss",
            () -> EntityType.Builder.<GigaBoss>of(GigaBoss::new, MobCategory.MONSTER)
                    .sized(1.8F, 4.4F).eyeHeight(4.0F).fireImmune().clientTrackingRange(10).build("giga_boss"));
    public static final DeferredHolder<EntityType<?>, EntityType<GuardCreeper>> GUARD = TYPES.register("guard_creeper",
            () -> EntityType.Builder.<GuardCreeper>of(GuardCreeper::new, MobCategory.MONSTER)
                    .sized(0.95F, 2.4F).fireImmune().clientTrackingRange(8).build("guard_creeper"));
    public static final DeferredHolder<EntityType<?>, EntityType<MiniCreeper>> MINI = TYPES.register("mini_creeper",
            () -> EntityType.Builder.<MiniCreeper>of(MiniCreeper::new, MobCategory.MONSTER)
                    .sized(0.45F, 1.1F).fireImmune().clientTrackingRange(8).build("mini_creeper"));
    public static final DeferredHolder<EntityType<?>, EntityType<Dynamite>> DYNAMITE = TYPES.register("dynamite",
            () -> EntityType.Builder.<Dynamite>of(Dynamite::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(2).build("dynamite"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownSword>> SWORD = TYPES.register("thrown_sword",
            () -> EntityType.Builder.<ThrownSword>of(ThrownSword::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).fireImmune().clientTrackingRange(8).updateInterval(1).build("thrown_sword"));

    private ModEntities() {}
}
