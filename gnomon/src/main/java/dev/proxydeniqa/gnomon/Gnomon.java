package dev.proxydeniqa.gnomon;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(Gnomon.ID)
public final class Gnomon {
    public static final String ID = "gnomon";
    public static final Logger LOG = LogUtils.getLogger();

    public Gnomon(IEventBus modBus) {
        ModEntities.register(modBus);
        if (Boolean.getBoolean("gnomon.selftest")) {
            NeoForge.EVENT_BUS.register(new SelfTest());
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
