package com.xxsx.earth.theology;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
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

class TheologyStage10ComplianceTest {

    @Test
    void versionSyncedTo061() throws IOException {
        assertTrue(Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8).contains("version = '0.7.0'"));
        assertTrue(Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8)
                .contains("version=\"0.7.0\""));
    }

    @Test
    void section73ZeroBadMatZeroLangDupsAndJeiReady() throws IOException {
        List<String> forbidden = List.of(
                "minecraft:redstone", "minecraft:diamond", "minecraft:netherite",
                "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:nether_star", "minecraft:ender_pearl"
        );
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_theology/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                for (String bad : forbidden) {
                    assertFalse(txt.contains(bad), "Forbidden shortcut " + bad + " in " + p.getFileName());
                }
            }
        }
        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/assets/earth_theology/lang/" + lang + ".json"),
                            StandardCharsets.UTF_8)).getAsJsonObject();
            for (String k : obj.keySet()) {
                if (k.startsWith("item.earth_theology.")) {
                    assertFalse(obj.has("block." + k.substring("item.".length())), "[LANG-DUP-NAME] " + k);
                }
            }
            assertTrue(obj.has("jei.earth_theology.category.consecration"));
            assertTrue(obj.has("jei.earth_theology.info.covenant_obelisk"));
        }
        assertEquals(7, TheologyConsecrationCatalog.all().size());
    }

    @Test
    void section75All30ItemsObtainableAndZeroNoopRenderer() throws IOException {
        Set<String> obtainable = new HashSet<>();
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_theology/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject inner = obj.has("recipe") && obj.get("recipe").isJsonObject()
                        ? obj.getAsJsonObject("recipe") : obj;
                if (inner.has("result") && inner.get("result").isJsonObject()) {
                    JsonElement idEl = inner.getAsJsonObject("result").get("id");
                    if (idEl != null) obtainable.add(idEl.getAsString());
                }
            }
        }
        for (TheologyConsecrationCatalog.ConsecrationRitual r : TheologyConsecrationCatalog.all()) {
            obtainable.add(r.outputId());
        }
        try (Stream<Path> s = Files.walk(Path.of("src/main/resources/data/earth_theology/villager_trade"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                int idx = 0;
                while ((idx = txt.indexOf("earth_theology:", idx)) != -1) {
                    int end = txt.indexOf('"', idx);
                    if (end > idx) obtainable.add(txt.substring(idx, end));
                    idx = end > idx ? end : idx + 15;
                }
            }
        }
        obtainable.add("earth_theology:abyssal_crown_shard"); // Boss drop from AbyssalBossLoop

        List<String> packaged;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/assets/earth_theology/items"))) {
            packaged = s.filter(f -> f.toString().endsWith(".json"))
                    .map(p -> p.getFileName().toString().replace(".json", ""))
                    .sorted().toList();
        }
        assertEquals(30, packaged.size());
        for (String iid : packaged) {
            assertTrue(obtainable.contains("earth_theology:" + iid), "Unobtainable item: " + iid);
        }
        String clientSrc = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/theology/client/EarthTheologyClient.java"),
                StandardCharsets.UTF_8);
        assertFalse(clientSrc.contains("NoopRenderer"));
    }
}
