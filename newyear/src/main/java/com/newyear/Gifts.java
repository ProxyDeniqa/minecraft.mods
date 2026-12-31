package com.newyear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class Gifts {
    public static final ResourceKey<LootTable> TABLE = ResourceKey.create(Registries.LOOT_TABLE, NewYear.id("gift"));

    public static List<ItemStack> roll(ServerLevel level, Entity who) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, who.position())
                .withParameter(LootContextParams.THIS_ENTITY, who).create(LootContextParamSets.GIFT);
        return new ArrayList<>(level.getServer().reloadableRegistries().getLootTable(TABLE).getRandomItems(params));
    }

    /** Открыть подарок: конфетти, бубенцы и содержимое в инвентарь. */
    public static void open(ServerPlayer player, Vec3 at) {
        ServerLevel level = player.serverLevel();
        List<ItemStack> loot = roll(level, player);
        if (Outfit.wears(player, ModItems.SANTA_HAT.get()) && level.random.nextInt(4) == 0) loot.addAll(roll(level, player));
        loot.forEach(s -> Midnight.give(player, s));
        fanfare(level, at);
    }

    public static void fanfare(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 30, 0.2D, 0.2D, 0.2D, 0.12D);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 12, 0.4D, 0.4D, 0.4D, 0.0D);
        level.playSound(null, at.x, at.y, at.z, NewYear.BELLS.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    private Gifts() {}
}
