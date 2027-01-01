package com.proxydeniqa.mechforge;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Чем заправляют робота. Файлы data/ИМЯ/robots/fuel/ЧТО.json, свои может положить любой мод. Знает только сервер. */
public final class Fuels {
    /**
     * item - предмет или #метка, energy - сколько запаса. motor - какому мотору подходит полностью (null = любому), others - доля для остальных.
     * time - за сколько тиков вливается (0 = сразу), sound и volume - звук, пока вливается: звери бездны его слышат.
     */
    record Fuel(String item, float energy, @Nullable Build.Motor motor, float others, int time, @Nullable SoundEvent sound, float volume, float pitch) {
        boolean fits(ItemStack stack) {
            return item.startsWith("#") ? stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(item.substring(1)))) : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(item);
        }

        float gives(Build build) {
            return motor == null || build.motorPart() == motor ? energy : energy * others;
        }
    }

    private static List<Fuel> all = List.of();

    static void set(List<Fuel> found) {
        all = List.copyOf(found);
    }

    static Fuel read(JsonObject body) {
        SoundEvent sound = body.has("sound") ? SoundEvent.createVariableRangeEvent(ResourceLocation.parse(body.get("sound").getAsString())) : null;
        return new Fuel(body.get("item").getAsString(), body.get("energy").getAsFloat(), body.has("motor") ? Build.Motor.valueOf(body.get("motor").getAsString().toUpperCase(Locale.ROOT)) : null,
                body.has("others") ? body.get("others").getAsFloat() : 0, body.has("time") ? body.get("time").getAsInt() : 0, sound, body.has("volume") ? body.get("volume").getAsFloat() : 1, body.has("pitch") ? body.get("pitch").getAsFloat() : 1);
    }

    @Nullable
    static Fuel of(ItemStack stack) {
        for (Fuel one : all) {
            if (one.fits(stack)) {
                return one;
            }
        }
        return null;
    }

    private Fuels() {}
}
