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
    void abyssalSovereignGuaranteesCrownShardDrops() {
        assertEquals(0, AbyssalBossLoop.computeCrownShardDrops(false, 3));
        assertTrue(AbyssalBossLoop.computeCrownShardDrops(true, 0) >= 1);
        assertTrue(AbyssalBossLoop.computeCrownShardDrops(true, 1) >= 2);
    }

    @Test
    void coastalShrineAndBossDropRecipesExist() throws Exception {
        Path res = Path.of("src/main/resources");
        assertTrue(Files.exists(res.resolve("data/earth_theology/worldgen/placed_feature/coastal_tide_shrine.json")));
        assertTrue(Files.exists(res.resolve("data/earth_theology/neoforge/biome_modifier/add_coastal_tide_shrines.json")));
        String chalice = Files.readString(res.resolve("data/earth_theology/recipe/sanctified_sea_chalice.json"));
        assertTrue(chalice.contains("earth_theology:abyssal_crown_shard"));
        String crest = Files.readString(res.resolve("data/earth_theology/recipe/abyssal_trident_crest_from_crown.json"));
        assertTrue(crest.contains("earth_theology:abyssal_crown_shard"));
    }
}
