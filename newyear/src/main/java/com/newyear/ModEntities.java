package com.newyear;

import com.newyear.entity.DedMoroz;
import com.newyear.entity.IceBall;
import com.newyear.entity.Sled;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, NewYear.ID);
    public static final DeferredHolder<EntityType<?>, EntityType<DedMoroz>> MOROZ = TYPES.register("ded_moroz",
            () -> EntityType.Builder.<DedMoroz>of(DedMoroz::new, MobCategory.MISC).sized(0.7F, 2.1F).eyeHeight(1.8F).fireImmune().clientTrackingRange(10).build("ded_moroz"));
    public static final DeferredHolder<EntityType<?>, EntityType<Sled>> SLED = TYPES.register("sled",
            () -> EntityType.Builder.<Sled>of(Sled::new, MobCategory.MISC).sized(1.2F, 0.6F).eyeHeight(0.6F).clientTrackingRange(10).build("sled"));
    public static final DeferredHolder<EntityType<?>, EntityType<IceBall>> ICE_BALL = TYPES.register("ice_ball",
            () -> EntityType.Builder.<IceBall>of(IceBall::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("ice_ball"));

    private ModEntities() {}
}
