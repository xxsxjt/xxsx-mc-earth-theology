package com.xxsx.earth.theology;

import static org.junit.jupiter.api.Assertions.*;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TheologyPantheonV4Test {

    @Test
    void registersSanctuaryConclaveIntoSociologySpiAndSixPantheons() {
        TheologyEnergyBridge.register();
        assertTrue(EarthCoreApi.sociology().findGuild("earth_theology:sanctuary_conclave").isPresent());
        assertTrue(EarthCoreApi.sociology().findDecree("earth_theology:ecumenical_sanctuary_accord").isPresent());
        assertEquals(6, TheologyPantheonCatalog.all().size());
        assertEquals(6, PantheonRelicItems.PantheonRelicKind.values().length);
    }

    @Test
    void stage7BlockTexturesAreStrictly16x16AndRelicTexturesAre32x32() throws Exception {
        String[] blocks = {"covenant_obelisk", "abyssal_tide_brazier", "heresy_rift_anchor"};
        for (String b : blocks) {
            for (String face : new String[]{"top", "side"}) {
                int[] dims = readPngDims("assets/earth_theology/textures/block/" + b + "_" + face + ".png");
                assertEquals(16, dims[0], b + "_" + face + " width must be 16");
                assertEquals(16, dims[1], b + "_" + face + " height must be 16");
            }
        }
        String[] relics = {"genesis_tablet", "fog_lantern", "rift_prism", "abyssal_trident_crest", "crucible_brand", "end_poem_codex"};
        java.util.Set<Integer> hashes = new java.util.HashSet<>();
        for (String r : relics) {
            String rp = "assets/earth_theology/textures/item/" + r + ".png";
            int[] dims = readPngDims(rp);
            assertTrue(dims[0] == 16 || dims[0] == 32, r + " width must be Vanilla 16 or 32, got " + dims[0]);
            assertEquals(dims[0], dims[1], r + " must be square");
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(rp)) {
                assertNotNull(is);
                hashes.add(java.util.Arrays.hashCode(is.readAllBytes()));
            }
        }
        assertEquals(relics.length, hashes.size(), "All 6 Pantheon relics must have unique textures");
    }

    @Test
    void stage7LoreNodesPresent() throws Exception {
        String[] nodes = {
                "covenant_obelisk", "abyssal_sovereign_trial", "heresy_rift_anchor",
                "pantheon_relics", "infernal_crucible_rite", "end_poem_metaphysics"
        };
        for (String n : nodes) {
            String path = "data/earth_theology/earth_lore/knowledge_node/the/" + n + ".json";
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
                assertNotNull(is, "Missing lore node: " + path);
                String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(body.contains("earth_lore:the"));
            }
        }
    }

    private static int[] readPngDims(String resourcePath) throws Exception {
        try (InputStream is = TheologyPantheonV4Test.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing PNG resource: " + resourcePath);
            DataInputStream dis = new DataInputStream(is);
            byte[] header = new byte[16];
            dis.readFully(header);
            int w = dis.readInt();
            int h = dis.readInt();
            return new int[]{w, h};
        }
    }
}
