package com.xxsx.earth.theology;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive v0.9.5 playability verification suite for Earth: Theology:
 * 1) Zero sendSystemMessage chat spam & zero gameplay failMsg/raw lore error overlay dumps
 * 2) Distinct mechanics across all 12 functional blocks & all 6 BlockEntities
 * 3) Strict WorldlyContainer hopper filtering across all 6 BlockEntity containers
 * 4) [?] 16x16 visual guide default-closed + covers 100% of all 30 packaged items & all 7 consecration rituals
 * 5) Preserves earth_lore required dependency, gated recipes, JEI localization, and CI workflow
 */
class TheologyV095PlayabilityTest {

    @Test
    void zeroChatSpamAndZeroGameplayFailOverlayDumps() throws IOException {
        Path srcDir = Path.of("src/main/java/com/xxsx/earth/theology");
        try (Stream<Path> walk = Files.walk(srcDir)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                assertFalse(content.contains("sendSystemMessage("),
                        "Gameplay sendSystemMessage chat spam must be removed in " + file.getFileName());
                assertFalse(content.contains("sendOverlayMessage(failMsg("),
                        "Gameplay failMsg overlay spam must be removed in " + file.getFileName());
                assertFalse(content.contains("sendOverlayMessage(TheologyBlocks.failMsg("),
                        "Gameplay TheologyBlocks.failMsg overlay spam must be removed in " + file.getFileName());
                assertFalse(content.contains("lore.earth_lore.fail."),
                        "Raw earth_lore failCode overlay dump must be removed in " + file.getFileName());
            }
        }
    }

    @Test
    void all12DevicesAnd6BlockEntitiesDifferentiatedWithStrictHopperFilters() throws IOException {
        assertEquals(12, TheologyDeviceMechanics.allDevices().size());
        assertEquals(6, TheologyDeviceMechanics.blockEntityDevices().size());
        Set<String> blockIds = new HashSet<>();
        for (TheologyDeviceMechanics.DeviceProfile p : TheologyDeviceMechanics.allDevices()) {
            assertTrue(blockIds.add(p.blockId()), "Duplicate device blockId: " + p.blockId());
            if (p.hasBlockEntity()) {
                assertTrue(p.hasWorldlyContainer(), "BE device must implement WorldlyContainer: " + p.blockId());
                assertTrue(p.containerSlots() >= 1);
            }
        }

        // Strict WorldlyContainer input & extraction matrix
        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 0, "minecraft:potion"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 0, "minecraft:cobblestone"));
        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 1, "earth_theology:incense"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 2, "earth_theology:holy_water"));
        assertTrue(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 2, "earth_theology:holy_water"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_SHRINE_ALTAR, 0, "minecraft:potion"));

        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SCRIPTURE_LECTERN, 0, "earth_theology:scripture_scroll"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_SCRIPTURE_LECTERN, 0, "earth_theology:blank_scroll"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_SCRIPTURE_LECTERN, 0, "earth_theology:scripture_scroll"));

        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_OFFERING_TRAY, 0, "minecraft:bread"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_OFFERING_TRAY, 0, "minecraft:dirt"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_OFFERING_TRAY, 0, "minecraft:bread"));

        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_CENSER, 0, "earth_theology:incense"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_CENSER, 0, "minecraft:coal"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_CENSER, 0, "earth_theology:incense"));

        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_RELIQUARY, 0, "earth_theology:relic"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_RELIQUARY, 0, "minecraft:diamond"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_RELIQUARY, 0, "earth_theology:relic"));

        assertTrue(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_WARD_STONE, 0, "earth_theology:holy_water"));
        assertFalse(TheologyDeviceMechanics.isValidInputForDevice(TheologyDeviceMechanics.DEVICE_WARD_STONE, 0, "minecraft:potion"));
        assertTrue(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_WARD_STONE, 0, "minecraft:glass_bottle"));
        assertFalse(TheologyDeviceMechanics.canExtractFromDevice(TheologyDeviceMechanics.DEVICE_WARD_STONE, 0, "earth_theology:holy_water"));

        // Verify all 6 BlockEntity classes actually implement WorldlyContainer in source
        String beSrc = Files.readString(Path.of("src/main/java/com/xxsx/earth/theology/TheologyBlockEntities.java"), StandardCharsets.UTF_8);
        int wcCount = beSrc.split("implements WorldlyContainer", -1).length - 1;
        assertEquals(6, wcCount, "All 6 BlockEntities must implement WorldlyContainer");
    }

    @Test
    void visualGuideDefaultClosedAndCoversAll30PackagedItemsAnd7Consecrations() throws IOException {
        assertEquals(7, TheologyDeviceMechanics.consecrationGuideEntries().size());
        Set<String> covered = new HashSet<>();
        for (TheologyDeviceMechanics.GuideEntry e : TheologyDeviceMechanics.guideEntries()) {
            covered.add(e.inputItemId());
            covered.add(e.stationItemId());
            covered.add(e.outputItemId());
        }
        List<String> packaged;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/assets/earth_theology/items"))) {
            packaged = s.filter(f -> f.toString().endsWith(".json"))
                    .map(p -> "earth_theology:" + p.getFileName().toString().replace(".json", ""))
                    .sorted().toList();
        }
        assertEquals(30, packaged.size());
        for (String itemId : packaged) {
            assertTrue(covered.contains(itemId), "Item missing from [?] visual guide: " + itemId);
        }

        // Verify TheologyAltarScreen defaults guideOpen = false and renders real 16x16 items
        String clientSrc = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/theology/client/EarthTheologyClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(clientSrc.contains("private boolean guideOpen = false;"));
        assertTrue(clientSrc.contains("g.item(iconFor("));
        assertTrue(clientSrc.contains("RegisterMenuScreensEvent"));
    }

    @Test
    void altarStatusComputationAndJeiLocalizationAndLoreCompatibilityPreserved() throws IOException {
        assertEquals(TheologyDeviceMechanics.STATUS_ALTAR_CONFLICT,
                TheologyDeviceMechanics.computeAltarStatus(false, 0, 0.0D, false, false, false, false, 0));
        assertEquals(TheologyDeviceMechanics.STATUS_CONSECRATING,
                TheologyDeviceMechanics.computeAltarStatus(true, 25, 0.0D, false, false, true, false, 20));
        assertEquals(TheologyDeviceMechanics.STATUS_SANCTUM_LOW,
                TheologyDeviceMechanics.computeAltarStatus(true, 10, 0.0D, false, false, true, false, 0));
        assertEquals(TheologyDeviceMechanics.STATUS_TEMPLE_FORMED,
                TheologyDeviceMechanics.computeAltarStatus(true, 60, 0.0D, true, false, false, false, 0));

        // JEI category must use localized Component.translatable instead of hardcoded English "Piety"
        String jeiSrc = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/theology/integration/jei/TheologyConsecrationJeiCategory.java"),
                StandardCharsets.UTF_8);
        assertFalse(jeiSrc.contains("\" Piety\""), "JEI consecration category must not hardcode English Piety label");
        assertTrue(jeiSrc.contains("jei.earth_theology.cost.sneak"));

        // Bilingual lang symmetry
        JsonObject zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/earth_theology/lang/zh_cn.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/earth_theology/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(zh.keySet(), en.keySet(), "zh_cn.json and en_us.json must have symmetric keys");

        // earth_lore required dependency preserved untouched
        String toml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(toml.contains("modId=\"earth_lore\"\ntype=\"required\""));

        // Gated recipes preserved
        long gatedCount;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_theology/recipe"))) {
            gatedCount = s.filter(p -> p.toString().endsWith(".json")).filter(p -> {
                try {
                    return Files.readString(p, StandardCharsets.UTF_8).contains("earth_lore:gated");
                } catch (IOException ex) {
                    return false;
                }
            }).count();
        }
        assertTrue(gatedCount >= 3, "Existing earth_lore:gated recipes must be preserved");

        // CI workflow present and verifies dependencies
        String ci = Files.readString(Path.of("../.github/workflows/build.yml"), StandardCharsets.UTF_8);
        assertTrue(ci.contains("sha256sum -c"));
        assertTrue(ci.contains("./gradlew check build"));
    }
}
