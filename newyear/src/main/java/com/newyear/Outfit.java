package com.newyear;

import com.newyear.item.AccessoryItem;
import com.newyear.item.GiftSackItem;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Новогодний наряд: пять отдельных слотов, которые не занимают броню. */
public final class Outfit {
    public static final int HEAD = 0, NECK = 1, BACK = 2, HANDS = 3, FEET = 4, SIZE = 5;
    public static final String[] SLOT_NAMES = {"head", "neck", "back", "hands", "feet"};

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NewYear.ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, NewYear.ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Inv>> INV = ATTACHMENTS.register("outfit",
            () -> AttachmentType.serializable(() -> new Inv()).copyOnDeath().build());
    public static final DeferredHolder<MenuType<?>, MenuType<OutfitMenu>> MENU = MENUS.register("outfit",
            () -> new MenuType<>(OutfitMenu::new, FeatureFlags.VANILLA_SET));

    public static class Inv extends ItemStackHandler {
        public boolean dirty = true;

        public Inv() {
            super(SIZE);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof AccessoryItem a && a.slot() == slot;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            this.dirty = true;
        }
    }

    public static Inv of(Player player) {
        return player.getData(INV);
    }

    public static boolean wears(LivingEntity entity, Item item) {
        if (!(entity instanceof Player p)) return false;
        Inv inv = of(p);
        for (int i = 0; i < SIZE; i++) if (inv.getStackInSlot(i).is(item)) return true;
        return false;
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(Outfit::tick);
        NeoForge.EVENT_BUS.addListener(Outfit::snowball);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof Player target && e.getEntity() instanceof ServerPlayer viewer)
                PacketDistributor.sendToPlayer(viewer, Net.outfitOf(target));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> of(e.getEntity()).dirty = true);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> of(e.getEntity()).dirty = true);
    }

    public static void openMenu(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new OutfitMenu(id, inv), Component.translatable("screen.newyear.outfit")));
    }

    public static void openWornSack(ServerPlayer player) {
        ItemStack sack = of(player).getStackInSlot(BACK);
        if (sack.getItem() instanceof GiftSackItem) GiftSackItem.open(player, sack, () -> of(player).getStackInSlot(BACK) == sack);
        else player.displayClientMessage(Component.translatable("msg.newyear.no_sack"), true);
    }

    public static boolean onSnowOrIce(net.minecraft.world.entity.Entity e) {
        BlockState at = e.level().getBlockState(e.blockPosition());
        BlockState below = e.level().getBlockState(net.minecraft.core.BlockPos.containing(e.getX(), e.getY() - 0.2D, e.getZ()));
        return at.is(BlockTags.SNOW) || below.is(BlockTags.SNOW) || below.is(BlockTags.ICE);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Inv inv = of(player);
        if (inv.dirty) {
            inv.dirty = false;
            Net.sendOutfit(player);
        }
        if (player.tickCount % 4 != 0) return;
        Item head = inv.getStackInSlot(HEAD).getItem(), neck = inv.getStackInSlot(NECK).getItem();
        boolean antlers = head == ModItems.ANTLERS.get();
        boolean skating = inv.getStackInSlot(FEET).is(ModItems.SKATES.get()) && onSnowOrIce(player);
        AttributeModifier.Operation mul = AttributeModifier.Operation.ADD_MULTIPLIED_BASE, add = AttributeModifier.Operation.ADD_VALUE;
        modify(player, Attributes.MOVEMENT_SPEED, "elf_speed", 0.08D, mul, head == ModItems.ELF_HAT.get());
        modify(player, Attributes.MOVEMENT_SPEED, "skates", 0.45D, mul, skating);
        modify(player, Attributes.JUMP_STRENGTH, "antlers_jump", 0.12D, add, antlers);
        modify(player, Attributes.SAFE_FALL_DISTANCE, "antlers_fall", 3.0D, add, antlers);
        modify(player, Attributes.LUCK, "tinsel_luck", 1.0D, add, neck == ModItems.TINSEL.get());
        if ((neck == ModItems.RED_SCARF.get() || neck == ModItems.BLUE_SCARF.get()) && player.getTicksFrozen() > 0) player.setTicksFrozen(0);
        if (head == ModItems.SNOW_MAIDEN.get() && player.tickCount % 80 == 0 && SnowState.winter && player.level().isRaining()
                && player.level().canSeeSky(player.blockPosition())) player.heal(1.0F);
    }

    private static void modify(Player player, Holder<Attribute> attribute, String id, double amount, AttributeModifier.Operation op, boolean on) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst == null) return;
        var key = NewYear.id(id);
        if (on && !inst.hasModifier(key)) inst.addTransientModifier(new AttributeModifier(key, amount, op));
        else if (!on && inst.hasModifier(key)) inst.removeModifier(key);
    }

    private static void snowball(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof Snowball ball && !ball.level().isClientSide && ball.getOwner() instanceof Player owner
                && event.getRayTraceResult() instanceof EntityHitResult hit && wears(owner, ModItems.MITTENS.get()))
            hit.getEntity().hurt(ball.damageSources().thrown(ball, owner), 2.0F);
    }

    private Outfit() {}
}
