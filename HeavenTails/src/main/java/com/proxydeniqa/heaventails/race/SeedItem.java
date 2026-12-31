package com.proxydeniqa.heaventails.race;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Семя, которое меняет расу съевшего. */
public class SeedItem extends Item {
    private final Race race;

    public SeedItem(Race race, Item.Properties properties) {
        super(properties.stacksTo(16).rarity(race == Race.HUMAN ? Rarity.UNCOMMON : Rarity.EPIC)
                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().build()));
        this.race = race;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // Человеку семя смертного ни к чему, а во время превращения есть нельзя.
        boolean useless = race == Race.HUMAN && Races.of(player) == Race.HUMAN;
        if (useless || Races.isTransforming(player)) {
            player.displayClientMessage(Component.translatable("message.heaventails.already"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack rest = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            Races.eatSeed(player, race);
        }
        return rest;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = "tooltip.heaventails.seed_" + race.name().toLowerCase(Locale.ROOT);
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.AQUA));
        if (race != Race.HUMAN) {
            tooltip.add(Component.translatable(key + "_weak").withStyle(ChatFormatting.GRAY));
        }
    }
}
