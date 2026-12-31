package com.proxydeniqa.heaventails.race;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Кто игрок такой. Порядок важен: номер хранится в сохранении. */
public enum Race {
    HUMAN, ANGEL, DEVIL;

    static Race byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : HUMAN;
    }

    public Component displayName() {
        return Component.translatable("race.heaventails." + name().toLowerCase(Locale.ROOT));
    }
}
