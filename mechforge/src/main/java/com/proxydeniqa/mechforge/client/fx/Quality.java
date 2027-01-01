package com.proxydeniqa.mechforge.client.fx;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/**
 * Качество эффектов: настройки мода в меню «Моды» или config/mechforge-client.toml.
 * AUTO начинает с полной графики и сам переходит на лёгкую, если с эффектами кадров мало.
 */
public final class Quality {
    public enum Mode implements TranslatableEnum {
        AUTO, FULL, LIGHT;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("mechforge.graphics." + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.EnumValue<Mode> MODE = BUILDER
            .comment("Robot effects. FULL: glow, bent air, light on blocks. LIGHT: no glow and no bent air, fewer sparks and less smoke. AUTO: FULL, but switches to LIGHT when the game runs slowly.")
            .defineEnum("graphics", Mode.AUTO);
    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Меньше стольких кадров в секунду при эффектах - мало. */
    private static final int FEW = 35;
    /** Сколько таких секунд терпит AUTO. */
    private static final int PATIENCE = 4;

    private static int clock;
    private static int slow;
    /** AUTO решил, что видеокарта не тянет. Действует до выхода из игры. */
    private static boolean weak;

    /** Раз в тик. busy - эффекты сейчас рисуются. */
    static void tick(Minecraft minecraft, boolean busy) {
        Mode mode = MODE.get();
        if (mode == Mode.AUTO && !weak && ++clock % 20 == 0) {
            // У кого стоит ограничение кадров, того с ним и сравниваем.
            double few = Math.min(FEW, minecraft.options.framerateLimit().get() * 0.8);
            boolean counts = busy && minecraft.isWindowActive() && minecraft.screen == null;
            slow = counts && minecraft.getFps() < few ? slow + 1 : counts ? 0 : slow;
            if (slow >= PATIENCE) {
                weak = true;
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(Component.translatable("message.mechforge.light"), false);
                }
            }
        }
        Chips.light = mode == Mode.LIGHT || mode == Mode.AUTO && weak;
    }

    private Quality() {}
}
