package com.xxsx.earth.theology;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TheologyStage8LoopTest {

    @Test
    void abyssalTideArmorCounterplayMathWorks() {
        var mundane = AbyssalBossLoop.evaluateSovereignDamage(10.0F, false, false);
        assertTrue(mundane.resistedByArmor());
        assertFalse(mundane.armorShattered());
        assertEquals(5.5F, mundane.damage(), 0.01F);

        var sacred = AbyssalBossLoop.evaluateSovereignDamage(10.0F, false, true);
        assertTrue(sacred.armorShattered());
        assertEquals(13.0F, sacred.damage(), 0.01F);

        var vuln = AbyssalBossLoop.evaluateSovereignDamage(10.0F, true, false);
        assertEquals(15.5F, vuln.damage(), 0.01F);
    }

    @Test
    void abyssalSovereignGuaranteesCrownShardDropsAndConsecrationPietyGatesWork() {
        assertEquals(0, AbyssalBossLoop.computeCrownShardDrops(false, 3));
        assertTrue(AbyssalBossLoop.computeCrownShardDrops(true, 0) >= 1);
        assertTrue(AbyssalBossLoop.computeCrownShardDrops(true, 1) >= 2);
        assertFalse(AbyssalBossLoop.canConsecrateRelic(30, 40));
        assertTrue(AbyssalBossLoop.canConsecrateRelic(40, 40));
    }

    @Test
    void coastalShrineExistsAndRelicsMovedOutOfWoodenCraftingTableIntoAltarRituals() throws Exception {
        Path res = Path.of("src/main/resources");
        assertTrue(Files.exists(res.resolve("data/earth_theology/worldgen/placed_feature/coastal_tide_shrine.json")));
        assertTrue(Files.exists(res.resolve("data/earth_theology/neoforge/biome_modifier/add_coastal_tide_shrines.json")));

        for (String removed : new String[]{
                "genesis_tablet.json", "fog_lantern.json", "rift_prism.json",
                "abyssal_trident_crest.json", "abyssal_trident_crest_from_crown.json",
                "crucible_brand.json", "end_poem_codex.json", "sanctified_sea_chalice.json"
        }) {
            assertFalse(Files.exists(res.resolve("data/earth_theology/recipe/" + removed)),
                    "Wooden table relic bypass must be removed: " + removed);
        }

        String altarSrc = Files.readString(Path.of("src/main/java/com/xxsx/earth/theology/TheologyPantheonBlocks.java"));
        assertTrue(altarSrc.contains("EarthTheology.SANCTIFIED_SEA_CHALICE.get()"));
        assertTrue(altarSrc.contains("EarthTheology.ABYSSAL_TRIDENT_CREST.get()"));
        assertTrue(altarSrc.contains("EarthTheology.GENESIS_TABLET.get()"));
        assertTrue(altarSrc.contains("EarthTheology.RIFT_PRISM.get()"));
    }
}
