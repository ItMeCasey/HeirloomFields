package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomfields.ModInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** This mod's sound events. Each is one of Minecraft's own sounds, pitched in sounds.json, which scripts/gen_assets.py writes. */
public final class Sounds {
    public static final List<Supplier<SoundEvent>> ALL = new ArrayList<>();
    public static final Supplier<SoundEvent> HAND_MILL = sound("hand_mill");
    public static final Supplier<SoundEvent> MORTAR = sound("mortar");
    public static final Supplier<SoundEvent> FLAIL = sound("threshing_flail");
    public static final Supplier<SoundEvent> SCYTHE = sound("scythe");
    public static final Supplier<SoundEvent> CAN_FILL = sound("watering_can_fill");
    public static final Supplier<SoundEvent> CAN_POUR = sound("watering_can_pour");
    public static final Supplier<SoundEvent> SOIL_PROBE = sound("soil_probe");
    public static final Supplier<SoundEvent> SPREAD_COMPOST = sound("spread_compost");

    private Sounds() {
    }

    /** Loading the class registers the events; called while the mod is constructed. */
    static void register() {
    }

    private static Supplier<SoundEvent> sound(String id) {
        Supplier<SoundEvent> sound = BarelyCoreRegistrations.register(ModInfo.ID, Registries.SOUND_EVENT, id,
                SoundEvent::createVariableRangeEvent);
        ALL.add(sound);
        return sound;
    }
}
