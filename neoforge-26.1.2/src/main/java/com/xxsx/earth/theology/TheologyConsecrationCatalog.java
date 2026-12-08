package com.xxsx.earth.theology;

import java.util.List;

/**
 * Pure-Java consecration ritual catalog mirroring {@link TheologyPantheonBlocks}
 * so JEI and §7.3/§7.5 unit tests share a single source of truth.
 */
public final class TheologyConsecrationCatalog {
    public record ConsecrationRitual(
            String id,
            String offeringId,
            String altarId,
            String outputId,
            int pietyCost,
            boolean sneakRequired
    ) {
    }

    private static final List<ConsecrationRitual> RITUALS = List.of(
            new ConsecrationRitual("consecrate_genesis_tablet",
                    "minecraft:book", "earth_theology:covenant_obelisk",
                    "earth_theology:genesis_tablet", 35, false),
            new ConsecrationRitual("consecrate_fog_lantern",
                    "minecraft:soul_lantern", "earth_theology:covenant_obelisk",
                    "earth_theology:fog_lantern", 35, false),
            new ConsecrationRitual("consecrate_crucible_brand",
                    "minecraft:blaze_rod", "earth_theology:covenant_obelisk",
                    "earth_theology:crucible_brand", 40, false),
            new ConsecrationRitual("consecrate_end_poem_codex",
                    "minecraft:ender_pearl", "earth_theology:covenant_obelisk",
                    "earth_theology:end_poem_codex", 45, false),
            new ConsecrationRitual("consecrate_sea_chalice",
                    "earth_theology:abyssal_crown_shard", "earth_theology:abyssal_tide_brazier",
                    "earth_theology:sanctified_sea_chalice", 40, false),
            new ConsecrationRitual("consecrate_trident_crest",
                    "earth_theology:abyssal_crown_shard", "earth_theology:abyssal_tide_brazier",
                    "earth_theology:abyssal_trident_crest", 50, true),
            new ConsecrationRitual("consecrate_rift_prism",
                    "minecraft:amethyst_shard", "earth_theology:heresy_rift_anchor",
                    "earth_theology:rift_prism", 40, false)
    );

    private TheologyConsecrationCatalog() {
    }

    public static List<ConsecrationRitual> all() {
        return RITUALS;
    }
}
