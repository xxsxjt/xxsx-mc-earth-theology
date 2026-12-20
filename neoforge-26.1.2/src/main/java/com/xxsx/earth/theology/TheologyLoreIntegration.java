package com.xxsx.earth.theology;

import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * Optional Earth: Lore facade for Earth: Theology (Plan A v0.9.6).
 * Zero direct com.xxsx.earth.lore.* imports; degrades safely when earth_lore is absent.
 */
public final class TheologyLoreIntegration {
    public static final Identifier DISCIPLINE_THE = Identifier.fromNamespaceAndPath("earth_lore", "the");
    public static final Identifier NODE_PRAYER = Identifier.fromNamespaceAndPath("earth_theology", "the/prayer");
    public static final Identifier NODE_SANCTUM = Identifier.fromNamespaceAndPath("earth_theology", "the/sanctum");
    public static final Identifier NODE_SCRIPTURES = Identifier.fromNamespaceAndPath("earth_theology", "the/scriptures");
    public static final Identifier NODE_OFFERINGS = Identifier.fromNamespaceAndPath("earth_theology", "the/offerings");
    public static final Identifier NODE_BLESSINGS = Identifier.fromNamespaceAndPath("earth_theology", "the/blessings");
    public static final Identifier NODE_HOLY_WATER = Identifier.fromNamespaceAndPath("earth_theology", "the/holy_water");
    public static final Identifier NODE_EXORCISM = Identifier.fromNamespaceAndPath("earth_theology", "the/exorcism");
    public static final Identifier NODE_HEALING_PRAYER = Identifier.fromNamespaceAndPath("earth_theology", "the/healing_prayer");
    public static final Identifier NODE_CALENDAR = Identifier.fromNamespaceAndPath("earth_theology", "the/liturgical_calendar");
    public static final Identifier NODE_RELICS = Identifier.fromNamespaceAndPath("earth_theology", "the/relics");
    public static final Identifier NODE_TEMPLE = Identifier.fromNamespaceAndPath("earth_theology", "the/temple");
    public static final Identifier NODE_ORDINATION = Identifier.fromNamespaceAndPath("earth_theology", "the/ordination");
    public static final Identifier NODE_REVELATION = Identifier.fromNamespaceAndPath("earth_theology", "the/revelation");
    public static final Identifier NODE_SANCTUARY_WARD = Identifier.fromNamespaceAndPath("earth_theology", "the/sanctuary_ward");
    public static final Identifier NODE_PILGRIMAGE = Identifier.fromNamespaceAndPath("earth_theology", "the/pilgrimage");
    public static final Identifier NODE_MIRACLES = Identifier.fromNamespaceAndPath("earth_theology", "the/miracles");
    public static final Identifier NODE_MASTERY = Identifier.fromNamespaceAndPath("earth_theology", "the/theology_mastery");

    public interface LoreHooks {
        void register(IEventBus modBus);
        boolean knows(ServerPlayer player, Identifier nodeId);
        boolean knows(UUID playerId, Identifier nodeId);
        boolean beginStudy(ServerPlayer player, ItemStack scroll);
        void attachLoreText(ItemStack stack, Identifier node, String authorName);
    }

    private static final String COMPAT_CLASS = "com.xxsx.earth.theology.compat.TheologyLoreCompat";
    private static final String CLIENT_COMPAT_CLASS = "com.xxsx.earth.theology.compat.TheologyLoreClientCompat";

    private static volatile Boolean testOverrideLoreLoaded;
    private static volatile boolean initialized;
    private static volatile LoreHooks hooks;

    private TheologyLoreIntegration() {}

    static void setTestLoreLoadedOverride(Boolean override) {
        testOverrideLoreLoaded = override;
        initialized = false;
        hooks = null;
    }

    public static boolean isLoreLoaded() {
        Boolean ov = testOverrideLoreLoaded;
        if (ov != null) return ov;
        try {
            ModList list = ModList.get();
            if (list != null) {
                return list.isLoaded("earth_lore");
            }
        } catch (Throwable ignored) {
        }
        try {
            Class.forName("com.xxsx.earth.lore.api.LoreApi", false, TheologyLoreIntegration.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static LoreHooks resolveHooks() {
        if (!isLoreLoaded()) {
            return null;
        }
        if (!initialized) {
            synchronized (TheologyLoreIntegration.class) {
                if (!initialized) {
                    try {
                        Class<?> cls = Class.forName(COMPAT_CLASS, true, TheologyLoreIntegration.class.getClassLoader());
                        hooks = (LoreHooks) cls.getDeclaredConstructor().newInstance();
                    } catch (Throwable ignored) {
                        hooks = null;
                    }
                    initialized = true;
                }
            }
        }
        return hooks;
    }

    public static void register(IEventBus modBus) {
        LoreHooks h = resolveHooks();
        if (h != null) {
            h.register(modBus);
        }
    }

    /** Standalone fallback: all theology nodes are unlocked when earth_lore is absent. */
    public static boolean knows(ServerPlayer player, Identifier nodeId) {
        LoreHooks h = resolveHooks();
        if (h == null) return true;
        return player != null && h.knows(player, nodeId);
    }

    /** Standalone fallback: all theology nodes are unlocked when earth_lore is absent. */
    public static boolean knows(UUID playerId, Identifier nodeId) {
        LoreHooks h = resolveHooks();
        if (h == null) return true;
        return playerId != null && h.knows(playerId, nodeId);
    }

    /** When earth_lore is loaded, begins Lore study; when absent, performs standalone meditation (+1 Piety). */
    public static boolean beginStudy(ServerPlayer player, ItemStack scroll) {
        if (player == null) return false;
        LoreHooks h = resolveHooks();
        if (h != null) {
            return h.beginStudy(player, scroll);
        }
        PietyAttachment piety = player.getData(EarthTheology.PIETY.get());
        piety.addPiety(1);
        player.setData(EarthTheology.PIETY.get(), piety);
        return true;
    }

    /** Attaches LoreText when earth_lore is loaded, or lightweight CustomData metadata standalone. */
    public static void attachLoreText(ItemStack stack, Identifier node, String authorName) {
        if (stack == null || stack.isEmpty()) return;
        LoreHooks h = resolveHooks();
        if (h != null) {
            h.attachLoreText(stack, node, authorName);
            return;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("theology_node", node != null ? node.toString() : NODE_PRAYER.toString());
        tag.putString("theology_author", authorName == null ? "" : authorName);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Opens LoreTreeScreen via isolated client compat ONLY when earth_lore is installed. */
    public static boolean openLoreTreeScreen() {
        if (!isLoreLoaded()) {
            return false;
        }
        try {
            Class<?> cls = Class.forName(CLIENT_COMPAT_CLASS, true, TheologyLoreIntegration.class.getClassLoader());
            return (Boolean) cls.getMethod("openLoreTreeScreen").invoke(null);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
