package com.proxydeniqa.mechforge;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * Файлы data/ИМЯ/robots: parts/СЛОТ/ДЕТАЛЬ.json, skills/ПРИЁМ.json, titans/КЛАН.json, fuel/ТОПЛИВО.json. Читаются при входе в мир и по /reload.
 * Любой датапак и другой мод могут положить свои: числа перекроют наши, новые кланы добавятся.
 */
public final class RobotFiles extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static Map<String, Titans.Clan> clans = Map.of();

    private RobotFiles() {
        super(new Gson(), "robots");
    }

    static void listen(AddReloadListenerEvent event) {
        event.addListener(new RobotFiles());
    }

    /** Клиенту нужны те же числа: ходит и летает робот у него. */
    static void sync(OnDatapackSyncEvent event) {
        MechNetwork.Tuned tuned = new MechNetwork.Tuned(Numbers.pack());
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), tuned);
            return;
        }
        for (ServerPlayer player : event.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, tuned);
        }
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, String> values = new TreeMap<>();
        Map<String, Titans.Clan> found = new TreeMap<>();
        Map<String, Fuels.Fuel> fuels = new TreeMap<>();
        // Свои файлы первыми, чужие поверх.
        for (boolean ours : new boolean[] {true, false}) {
            files.forEach((id, json) -> {
                if (id.getNamespace().equals(MechForgeMod.MODID) != ours) {
                    return;
                }
                String[] path = id.getPath().split("/");
                try {
                    JsonObject body = json.getAsJsonObject();
                    if (path[0].equals("parts") && path.length == 3) {
                        numbers(path[1] + "." + path[2] + ".", body, values);
                    } else if (path[0].equals("skills") && path.length == 2) {
                        numbers("skill." + path[1] + ".", body, values);
                    } else if (path[0].equals("titans") && path.length == 2) {
                        found.put(path[1], clan(path[1], body));
                    } else if (path[0].equals("fuel") && path.length == 2) {
                        fuels.put(path[1], Fuels.read(body));
                    } else {
                        LOGGER.warn("[mechforge] непонятный файл {}", id);
                    }
                } catch (RuntimeException e) {
                    LOGGER.error("[mechforge] ошибка в файле {}: {}", id, e.toString());
                }
            });
        }
        List<String> bad = Numbers.apply(values);
        if (!bad.isEmpty()) {
            LOGGER.warn("[mechforge] не подошли строки: {}", bad);
        }
        clans = found;
        Fuels.set(List.copyOf(fuels.values()));
    }

    private static void numbers(String name, JsonObject body, Map<String, String> to) {
        for (Map.Entry<String, JsonElement> one : body.entrySet()) {
            if (!one.getKey().equals("price")) {
                to.put(name + one.getKey(), one.getValue().getAsString());
                continue;
            }
            StringBuilder price = new StringBuilder();
            for (Map.Entry<String, JsonElement> kind : one.getValue().getAsJsonObject().entrySet()) {
                price.append(price.isEmpty() ? "" : "+").append(kind.getKey()).append('*').append(kind.getValue().getAsInt());
            }
            to.put(name + "price", price.toString());
        }
    }

    private static Titans.Clan clan(String name, JsonObject body) {
        List<String> biomes = new ArrayList<>();
        if (body.has("biomes")) {
            for (JsonElement one : body.getAsJsonArray("biomes")) {
                biomes.add(one.getAsString());
            }
        }
        int[][] parts = new int[Build.SLOTS][];
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            if (!body.has(Numbers.SLOTS[slot])) {
                continue;
            }
            parts[slot] = new int[Build.options(slot)];
            for (Map.Entry<String, JsonElement> one : body.getAsJsonObject(Numbers.SLOTS[slot]).entrySet()) {
                int option = 0;
                while (!Build.part(slot, option).equals(one.getKey())) {
                    if (++option >= Build.options(slot)) {
                        throw new IllegalArgumentException("нет детали " + one.getKey());
                    }
                }
                parts[slot][option] = one.getValue().getAsInt();
            }
        }
        return new Titans.Clan(name, Build.Look.valueOf(body.get("look").getAsString().toUpperCase(Locale.ROOT)), biomes, parts);
    }

    /** Клан по имени, null = такого нет. */
    static Titans.Clan clan(String name) {
        return clans.get(name);
    }

    static Iterable<String> names() {
        return clans.keySet();
    }

    /** Чей это край. Подошло несколько кланов - случайный из них, ни одного - обычные ржавые. */
    static Titans.Clan clan(ServerLevel level, BlockPos pos, RandomSource random) {
        Holder<Biome> biome = level.getBiome(pos);
        List<Titans.Clan> fit = new ArrayList<>();
        for (Titans.Clan clan : clans.values()) {
            for (String one : clan.biomes()) {
                if (one.startsWith("#") ? biome.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(one.substring(1)))) : biome.is(ResourceLocation.parse(one))) {
                    fit.add(clan);
                    break;
                }
            }
        }
        return fit.isEmpty() ? Titans.PLAIN : fit.get(random.nextInt(fit.size()));
    }
}
