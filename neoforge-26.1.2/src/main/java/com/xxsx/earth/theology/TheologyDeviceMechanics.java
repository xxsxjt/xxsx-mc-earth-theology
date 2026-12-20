package com.xxsx.earth.theology;

import java.util.List;
import java.util.Set;

/**
 * Pure-Java specification for Earth: Theology v0.9.5 device differentiation,
 * strict hopper slot filtering, Altar GUI status telemetry, and the [?] 16x16
 * visual icon guide covering all 30 packaged items and 7 consecration rituals.
 */
public final class TheologyDeviceMechanics {

    // 6 BlockEntity-backed containers/devices (all strict WorldlyContainer)
    public static final int DEVICE_SHRINE_ALTAR = 0;
    public static final int DEVICE_SCRIPTURE_LECTERN = 1;
    public static final int DEVICE_OFFERING_TRAY = 2;
    public static final int DEVICE_CENSER = 3;
    public static final int DEVICE_RELIQUARY = 4;
    public static final int DEVICE_WARD_STONE = 5;

    // 6 Special Temple & Pantheon functional blocks
    public static final int DEVICE_PRAYER_CANDLE = 6;
    public static final int DEVICE_PEW = 7;
    public static final int DEVICE_TEMPLE_KEYSTONE = 8;
    public static final int DEVICE_COVENANT_OBELISK = 9;
    public static final int DEVICE_ABYSSAL_BRAZIER = 10;
    public static final int DEVICE_RIFT_ANCHOR = 11;

    // Altar GUI synced status codes (ContainerData slot 4)
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_CONSECRATING = 1;
    public static final int STATUS_SANCTUM_LOW = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_ALTAR_CONFLICT = 4;
    public static final int STATUS_TEMPLE_FORMED = 5;
    public static final int STATUS_BLESSED = 6;
    public static final int STATUS_DESECRATED = 7;
    public static final int STATUS_READY = 8;

    public static final int ALTAR_CONSECRATE_TICKS = 100;
    public static final int ALTAR_CONSECRATE_CATALYZED_TICKS = 50;
    public static final int ALTAR_MIN_SANCTUM = 15;

    public record DeviceProfile(
            int deviceId,
            String blockId,
            boolean hasBlockEntity,
            boolean hasWorldlyContainer,
            int containerSlots,
            String roleKey,
            String sneakActionKey
    ) {}

    public record GuideEntry(
            String id,
            boolean isConsecration,
            String inputItemId,
            String stationItemId,
            String outputItemId,
            String titleKey,
            String detailKey
    ) {}

    private static final List<DeviceProfile> DEVICES = List.of(
            new DeviceProfile(DEVICE_SHRINE_ALTAR, "earth_theology:shrine_altar", true, true, 3,
                    "guide.earth_theology.role.shrine_altar", "guide.earth_theology.sneak.shrine_altar"),
            new DeviceProfile(DEVICE_SCRIPTURE_LECTERN, "earth_theology:scripture_lectern", true, true, 1,
                    "guide.earth_theology.role.scripture_lectern", "guide.earth_theology.sneak.scripture_lectern"),
            new DeviceProfile(DEVICE_OFFERING_TRAY, "earth_theology:offering_tray", true, true, 4,
                    "guide.earth_theology.role.offering_tray", "guide.earth_theology.sneak.offering_tray"),
            new DeviceProfile(DEVICE_CENSER, "earth_theology:censer", true, true, 1,
                    "guide.earth_theology.role.censer", "guide.earth_theology.sneak.censer"),
            new DeviceProfile(DEVICE_RELIQUARY, "earth_theology:reliquary", true, true, 1,
                    "guide.earth_theology.role.reliquary", "guide.earth_theology.sneak.reliquary"),
            new DeviceProfile(DEVICE_WARD_STONE, "earth_theology:ward_stone", true, true, 1,
                    "guide.earth_theology.role.ward_stone", "guide.earth_theology.sneak.ward_stone"),
            new DeviceProfile(DEVICE_PRAYER_CANDLE, "earth_theology:prayer_candle", false, false, 0,
                    "guide.earth_theology.role.prayer_candle", "guide.earth_theology.sneak.prayer_candle"),
            new DeviceProfile(DEVICE_PEW, "earth_theology:pew", false, false, 0,
                    "guide.earth_theology.role.pew", "guide.earth_theology.sneak.pew"),
            new DeviceProfile(DEVICE_TEMPLE_KEYSTONE, "earth_theology:temple_keystone", false, false, 0,
                    "guide.earth_theology.role.temple_keystone", "guide.earth_theology.sneak.temple_keystone"),
            new DeviceProfile(DEVICE_COVENANT_OBELISK, "earth_theology:covenant_obelisk", false, false, 0,
                    "guide.earth_theology.role.covenant_obelisk", "guide.earth_theology.sneak.covenant_obelisk"),
            new DeviceProfile(DEVICE_ABYSSAL_BRAZIER, "earth_theology:abyssal_tide_brazier", false, false, 0,
                    "guide.earth_theology.role.abyssal_tide_brazier", "guide.earth_theology.sneak.abyssal_tide_brazier"),
            new DeviceProfile(DEVICE_RIFT_ANCHOR, "earth_theology:heresy_rift_anchor", false, false, 0,
                    "guide.earth_theology.role.heresy_rift_anchor", "guide.earth_theology.sneak.heresy_rift_anchor")
    );

    private static final Set<String> OFFERING_ITEM_IDS = Set.of(
            "minecraft:bread", "minecraft:apple", "minecraft:wheat", "minecraft:honey_bottle",
            "minecraft:golden_apple", "minecraft:golden_carrot", "minecraft:cake", "minecraft:pumpkin_pie",
            "minecraft:sweet_berries", "minecraft:melon_slice", "minecraft:cooked_beef", "minecraft:cooked_porkchop",
            "earth_theology:incense", "earth_theology:holy_water"
    );

    private static final List<GuideEntry> GUIDE_ENTRIES = List.of(
            // --- 7 Pantheon Consecration Rituals (1:1 mirror of TheologyConsecrationCatalog) ---
            new GuideEntry("consecrate_genesis_tablet", true,
                    "minecraft:book", "earth_theology:covenant_obelisk", "earth_theology:genesis_tablet",
                    "guide.earth_theology.entry.genesis_tablet", "guide.earth_theology.detail.genesis_tablet"),
            new GuideEntry("consecrate_fog_lantern", true,
                    "minecraft:soul_lantern", "earth_theology:covenant_obelisk", "earth_theology:fog_lantern",
                    "guide.earth_theology.entry.fog_lantern", "guide.earth_theology.detail.fog_lantern"),
            new GuideEntry("consecrate_crucible_brand", true,
                    "minecraft:blaze_rod", "earth_theology:covenant_obelisk", "earth_theology:crucible_brand",
                    "guide.earth_theology.entry.crucible_brand", "guide.earth_theology.detail.crucible_brand"),
            new GuideEntry("consecrate_end_poem_codex", true,
                    "minecraft:ender_pearl", "earth_theology:covenant_obelisk", "earth_theology:end_poem_codex",
                    "guide.earth_theology.entry.end_poem_codex", "guide.earth_theology.detail.end_poem_codex"),
            new GuideEntry("consecrate_sea_chalice", true,
                    "earth_theology:abyssal_crown_shard", "earth_theology:abyssal_tide_brazier", "earth_theology:sanctified_sea_chalice",
                    "guide.earth_theology.entry.sea_chalice", "guide.earth_theology.detail.sea_chalice"),
            new GuideEntry("consecrate_trident_crest", true,
                    "earth_theology:abyssal_crown_shard", "earth_theology:abyssal_tide_brazier", "earth_theology:abyssal_trident_crest",
                    "guide.earth_theology.entry.trident_crest", "guide.earth_theology.detail.trident_crest"),
            new GuideEntry("consecrate_rift_prism", true,
                    "minecraft:amethyst_shard", "earth_theology:heresy_rift_anchor", "earth_theology:rift_prism",
                    "guide.earth_theology.entry.rift_prism", "guide.earth_theology.detail.rift_prism"),
            // --- Core Shrine & Sanctum Workflows (covers remaining 20 packaged items -> 30/30 total) ---
            new GuideEntry("altar_holy_water", false,
                    "minecraft:potion", "earth_theology:shrine_altar", "earth_theology:holy_water",
                    "guide.earth_theology.entry.altar_holy_water", "guide.earth_theology.detail.altar_holy_water"),
            new GuideEntry("censer_incense", false,
                    "earth_theology:incense", "earth_theology:censer", "earth_theology:prayer_candle",
                    "guide.earth_theology.entry.censer_incense", "guide.earth_theology.detail.censer_incense"),
            new GuideEntry("lectern_scroll", false,
                    "earth_theology:blank_scroll", "earth_theology:scripture_lectern", "earth_theology:scripture_scroll",
                    "guide.earth_theology.entry.lectern_scroll", "guide.earth_theology.detail.lectern_scroll"),
            new GuideEntry("offering_calendar", false,
                    "earth_theology:feast_calendar", "earth_theology:offering_tray", "earth_theology:pew",
                    "guide.earth_theology.entry.offering_calendar", "guide.earth_theology.detail.offering_calendar"),
            new GuideEntry("pilgrim_reliquary", false,
                    "earth_theology:pilgrim_staff", "earth_theology:reliquary", "earth_theology:relic",
                    "guide.earth_theology.entry.pilgrim_reliquary", "guide.earth_theology.detail.pilgrim_reliquary"),
            new GuideEntry("ward_defense", false,
                    "earth_theology:holy_water", "earth_theology:ward_stone", "earth_theology:ward_charm",
                    "guide.earth_theology.entry.ward_defense", "guide.earth_theology.detail.ward_defense"),
            new GuideEntry("temple_prayer", false,
                    "earth_theology:prayer_beads", "earth_theology:temple_keystone", "earth_theology:vestment",
                    "guide.earth_theology.entry.temple_prayer", "guide.earth_theology.detail.temple_prayer")
    );

    private TheologyDeviceMechanics() {}

    public static List<DeviceProfile> allDevices() {
        return DEVICES;
    }

    public static List<DeviceProfile> blockEntityDevices() {
        return DEVICES.stream().filter(DeviceProfile::hasBlockEntity).toList();
    }

    public static List<GuideEntry> guideEntries() {
        return GUIDE_ENTRIES;
    }

    public static List<GuideEntry> consecrationGuideEntries() {
        return GUIDE_ENTRIES.stream().filter(GuideEntry::isConsecration).toList();
    }

    /**
     * Strict WorldlyContainer input filter shared across all 6 BlockEntity containers.
     */
    public static boolean isValidInputForDevice(int deviceId, int slotIndex, String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        return switch (deviceId) {
            case DEVICE_SHRINE_ALTAR -> switch (slotIndex) {
                case 0 -> "minecraft:potion".equals(itemId);
                case 1 -> "earth_theology:incense".equals(itemId);
                default -> false; // slot 2 is output-only
            };
            case DEVICE_SCRIPTURE_LECTERN -> slotIndex == 0 && "earth_theology:scripture_scroll".equals(itemId);
            case DEVICE_OFFERING_TRAY -> slotIndex >= 0 && slotIndex < 4 && OFFERING_ITEM_IDS.contains(itemId);
            case DEVICE_CENSER -> slotIndex == 0 && "earth_theology:incense".equals(itemId);
            case DEVICE_RELIQUARY -> slotIndex == 0 && "earth_theology:relic".equals(itemId);
            case DEVICE_WARD_STONE -> slotIndex == 0 && "earth_theology:holy_water".equals(itemId);
            default -> false;
        };
    }

    /**
     * Strict WorldlyContainer bottom-face extraction filter.
     */
    public static boolean canExtractFromDevice(int deviceId, int slotIndex, String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        return switch (deviceId) {
            case DEVICE_SHRINE_ALTAR -> slotIndex == 2 && "earth_theology:holy_water".equals(itemId);
            case DEVICE_WARD_STONE -> slotIndex == 0 && "minecraft:glass_bottle".equals(itemId);
            default -> false; // Lectern, Offering Tray, Censer, Reliquary protect active ritual items
        };
    }

    public static int computeAltarStatus(
            boolean registered,
            int sanctum,
            double desecration,
            boolean templeFormed,
            boolean blessed,
            boolean hasWaterInput,
            boolean outputFull,
            int progress
    ) {
        if (!registered) return STATUS_ALTAR_CONFLICT;
        if (outputFull && hasWaterInput) return STATUS_OUTPUT_FULL;
        if (progress > 0) return STATUS_CONSECRATING;
        if (desecration >= 5.0D) return STATUS_DESECRATED;
        if (hasWaterInput && sanctum < ALTAR_MIN_SANCTUM) return STATUS_SANCTUM_LOW;
        if (hasWaterInput) return STATUS_READY;
        if (templeFormed) return STATUS_TEMPLE_FORMED;
        if (blessed) return STATUS_BLESSED;
        return STATUS_IDLE;
    }

    public static String statusLangKey(int statusCode) {
        return switch (statusCode) {
            case STATUS_CONSECRATING -> "gui.earth_theology.status.consecrating";
            case STATUS_SANCTUM_LOW -> "gui.earth_theology.status.sanctum_low";
            case STATUS_OUTPUT_FULL -> "gui.earth_theology.status.output_full";
            case STATUS_ALTAR_CONFLICT -> "gui.earth_theology.status.altar_conflict";
            case STATUS_TEMPLE_FORMED -> "gui.earth_theology.status.temple_formed";
            case STATUS_BLESSED -> "gui.earth_theology.status.blessed";
            case STATUS_DESECRATED -> "gui.earth_theology.status.desecrated";
            case STATUS_READY -> "gui.earth_theology.status.ready";
            default -> "gui.earth_theology.status.idle";
        };
    }
}
