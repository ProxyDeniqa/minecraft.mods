package com.gigacreeper.item;

import com.gigacreeper.ModEntities;
import com.gigacreeper.entity.GigaBoss;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** Призыв: использовать на громоотводе под открытым местом высотой 5 блоков. */
public class ProteinItem extends Item {
    public ProteinItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (!ctx.getLevel().getBlockState(pos).is(Blocks.LIGHTNING_ROD)) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        GigaBoss boss = ModEntities.BOSS.get().create(level);
        if (boss == null) return InteractionResult.FAIL;
        boss.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, ctx.getHorizontalDirection().toYRot() + 180.0F, 0.0F);
        level.destroyBlock(pos, false);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(boss.getX(), boss.getY(), boss.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
        level.addFreshEntity(boss);
        ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gigacreeper.gunpowder_protein.tip").withStyle(ChatFormatting.GRAY));
    }
}
