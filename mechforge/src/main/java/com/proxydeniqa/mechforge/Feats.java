package com.proxydeniqa.mechforge;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Достижения. Сами они лежат в data/mechforge/advancement, здесь только выдача. */
public final class Feats {
    /** Сколько разных титанов нужно для «Собран из пяти титанов». */
    static final int TITANS = 5;

    static void give(@Nullable Entity who, String name) {
        if (who instanceof ServerPlayer player) {
            AdvancementHolder feat = player.server.getAdvancements().get(MechForgeMod.id("robots/" + name));
            if (feat != null) { // датапак мог его убрать
                player.getAdvancements().award(feat, "done");
            }
        }
    }

    /** Со скольких разных титанов снято то, что сейчас стоит на роботе. */
    static int titans(Build[] grafts) {
        Set<Build> all = new HashSet<>();
        for (Build from : grafts) {
            if (from != null && from.wild()) {
                all.add(from);
            }
        }
        return all.size();
    }

    private Feats() {}
}
