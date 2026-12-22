package com.itmecasey.heirloomfields.neoforge;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What other mods and scripts can hear about: harvests, bred seeds and processed goods. */
public final class FieldsEvents {
    /** {@code what} is the crop, the seed item or the station's recipe kind. */
    public record Event(Level level, BlockPos pos, String what, ItemStack stack) {
    }

    private record Listener(Object owner, String name, Consumer<Event> consumer) {
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private FieldsEvents() {
    }

    /** Listens to "harvest", "bred" or "processed"; returns whether there is such an event. */
    public static boolean on(Object owner, String name, Consumer<Event> listener) {
        boolean known = name.equals("harvest") || name.equals("bred") || name.equals("processed");
        if (known) {
            LISTENERS.add(new Listener(owner, name, listener));
        }
        return known;
    }

    /** Drops one script type's listeners before it reloads. */
    public static void clear(Object owner) {
        LISTENERS.removeIf(l -> l.owner().equals(owner));
    }

    /** The listeners an owner had before its first server scripts load: startup scripts do not run again with them. */
    private static List<Listener> startup;

    /** An owner's startup scripts are about to run: everything it registered goes. */
    public static synchronized void startupScriptsLoading(Object owner) {
        clear(owner);
        startup = null;
    }

    /** An owner's server scripts are about to run: what the last load of them registered goes. */
    public static synchronized void serverScriptsLoading(Object owner) {
        if (startup == null) {
            startup = LISTENERS.stream().filter(l -> l.owner().equals(owner)).toList();
        } else {
            LISTENERS.removeIf(l -> l.owner().equals(owner) && !startup.contains(l));
        }
    }

    private static void fire(String name, Event event) {
        for (Listener listener : LISTENERS) {
            if (listener.name().equals(name)) {
                try {
                    listener.consumer().accept(event);
                } catch (RuntimeException | LinkageError e) {
                    System.out.println("Heirloom Fields: a " + name + " listener failed: " + e);
                }
            }
        }
    }

    static void harvest(Level level, BlockPos pos, String crop, ItemStack stack) {
        fire("harvest", new Event(level, pos, crop, stack));
    }

    static void bred(Level level, BlockPos pos, ItemStack stack) {
        fire("bred", new Event(level, pos, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack));
    }

    static void processed(Level level, BlockPos pos, String kind, ItemStack stack) {
        fire("processed", new Event(level, pos, kind, stack));
    }
}
