package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.compat.PantheonRelationSpec;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Systematic, extensible Minecraft-native Pantheon & Multi-Dimension Theology registry.
 *
 * <p>Rather than hardcoding isolated easter eggs, this catalog abstracts Overworld order,
 * liminal folklore, rift heresy, oceanic abyssal sovereignty, Nether crucible trials, and
 * End Poem dream metaphysics into a unified, data-extensible covenant framework registered
 * directly into {@link EarthCoreApi#pantheons()}.</p>
 */
public final class TheologyPantheonCatalog {
    public static final String CREATION_ORDER = "earth_theology:creation_order";
    public static final String LIMINAL_FOLKLORE = "earth_theology:liminal_folklore";
    public static final String GLITCH_HERESY = "earth_theology:glitch_heresy";
    public static final String ABYSSAL_TIDE = "earth_theology:abyssal_tide";
    public static final String INFERNAL_CRUCIBLE = "earth_theology:infernal_crucible";
    public static final String END_DREAM = "earth_theology:end_dream";

    public record PantheonProfile(
            String id,
            String shortKey,
            String nameLangKey,
            Set<String> nativeDimensions,
            Set<String> offeringItemIds,
            Set<String> resonanceEntities,
            String graceTheme,
            Set<String> tags
    ) {
        public boolean matchesOffering(String itemId) {
            if (itemId == null) return false;
            return offeringItemIds.contains(itemId.trim().toLowerCase(Locale.ROOT));
        }

        public boolean matchesDimension(String dimId) {
            if (dimId == null) return false;
            return nativeDimensions.contains(dimId.trim().toLowerCase(Locale.ROOT));
        }
    }

    public record CalamityConsecration(
            boolean recognized,
            boolean isMajorBoss,
            String calamityKey,
            String alignedPantheonId,
            int pietyReward,
            int relicSites
    ) {}

    public record CovenantSwitchEvaluation(
            PantheonRelationSpec.RelationType relationType,
            int tensionDelta,
            int pietyDelta,
            boolean requiresReconciliation
    ) {}

    private static final Map<String, PantheonProfile> PROFILES = new LinkedHashMap<>();
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    private TheologyPantheonCatalog() {}

    public static void registerDefaults() {
        if (!INITIALIZED.compareAndSet(false, true)) {
            return;
        }
        register(new PantheonProfile(
                CREATION_ORDER,
                "creation_order",
                "pantheon.earth_theology.creation_order",
                Set.of("minecraft:overworld"),
                Set.of("minecraft:golden_apple", "minecraft:enchanted_golden_apple", "minecraft:gold_block"),
                Set.of("minecraft:wither", "minecraft:warden", "minecraft:zombie", "minecraft:skeleton"),
                "radiant_sanctum",
                Set.of("overworld", "builder_mythos", "order", "canonical")
        ));
        register(new PantheonProfile(
                LIMINAL_FOLKLORE,
                "liminal_folklore",
                "pantheon.earth_theology.liminal_folklore",
                Set.of("minecraft:overworld"),
                Set.of("minecraft:redstone_torch", "minecraft:soul_torch", "minecraft:mossy_cobblestone"),
                Set.of("minecraft:warden", "minecraft:enderman", "minecraft:phantom"),
                "fog_vigil",
                Set.of("overworld", "folklore", "liminal", "fog")
        ));
        register(new PantheonProfile(
                GLITCH_HERESY,
                "glitch_heresy",
                "pantheon.earth_theology.glitch_heresy",
                Set.of("minecraft:the_nether", "minecraft:the_end"),
                Set.of("minecraft:crying_obsidian", "minecraft:echo_shard", "minecraft:redstone_block"),
                Set.of("minecraft:warden", "minecraft:wither", "minecraft:ender_dragon"),
                "rift_surge",
                Set.of("apocrypha", "rift", "anomaly", "heresy")
        ));
        register(new PantheonProfile(
                ABYSSAL_TIDE,
                "abyssal_tide",
                "pantheon.earth_theology.abyssal_tide",
                Set.of("minecraft:overworld"),
                Set.of("minecraft:heart_of_the_sea", "minecraft:nautilus_shell", "minecraft:prismarine_crystals"),
                Set.of("minecraft:elder_guardian", "minecraft:guardian", "minecraft:drowned"),
                "ocean_conduit",
                Set.of("ocean", "abyssal", "drowned_sovereign", "monument")
        ));
        register(new PantheonProfile(
                INFERNAL_CRUCIBLE,
                "infernal_crucible",
                "pantheon.earth_theology.infernal_crucible",
                Set.of("minecraft:the_nether"),
                Set.of("minecraft:nether_star", "minecraft:blaze_rod", "minecraft:wither_skeleton_skull"),
                Set.of("minecraft:wither", "minecraft:wither_skeleton", "minecraft:blaze", "minecraft:piglin_brute"),
                "crucible_flame",
                Set.of("nether", "wither", "fire", "trial")
        ));
        register(new PantheonProfile(
                END_DREAM,
                "end_dream",
                "pantheon.earth_theology.end_dream",
                Set.of("minecraft:the_end"),
                Set.of("minecraft:dragon_breath", "minecraft:ender_eye", "minecraft:chorus_fruit"),
                Set.of("minecraft:ender_dragon", "minecraft:enderman", "minecraft:shulker"),
                "poem_serenity",
                Set.of("the_end", "end_poem", "dream", "transcendent")
        ));

        // Register systematic relation graph into earth_core's PantheonRelationRegistry
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_creation_vs_glitch",
                CREATION_ORDER,
                GLITCH_HERESY,
                PantheonRelationSpec.RelationType.EXCLUSIVE_CONFLICT,
                TheologyStage5Compat.ECUMENICAL_RITE_ID,
                0.65D,
                Set.of("mc_mythos", "order_vs_rift", "reconcilable_conflict")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_creation_vs_infernal",
                CREATION_ORDER,
                INFERNAL_CRUCIBLE,
                PantheonRelationSpec.RelationType.TENSION,
                TheologyStage5Compat.ECUMENICAL_RITE_ID,
                0.80D,
                Set.of("mc_mythos", "overworld_vs_nether", "reconcilable_tension")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_creation_vs_liminal",
                CREATION_ORDER,
                LIMINAL_FOLKLORE,
                PantheonRelationSpec.RelationType.TENSION,
                TheologyStage5Compat.ECUMENICAL_RITE_ID,
                0.85D,
                Set.of("mc_mythos", "canon_vs_folklore", "reconcilable_tension")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_creation_end_dream",
                CREATION_ORDER,
                END_DREAM,
                PantheonRelationSpec.RelationType.HARMONIOUS,
                "end_poem_harmony",
                1.15D,
                Set.of("mc_mythos", "end_poem", "devotion_synergy")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_abyssal_vs_infernal",
                ABYSSAL_TIDE,
                INFERNAL_CRUCIBLE,
                PantheonRelationSpec.RelationType.EXCLUSIVE_CONFLICT,
                TheologyStage5Compat.ECUMENICAL_RITE_ID,
                0.70D,
                Set.of("mc_mythos", "ocean_vs_nether", "elemental_conflict")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_liminal_glitch_syncretism",
                LIMINAL_FOLKLORE,
                GLITCH_HERESY,
                PantheonRelationSpec.RelationType.SYNCRETIC,
                "liminal_rift_pact",
                1.10D,
                Set.of("mc_mythos", "folklore_apocrypha", "syncretism")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                "earth_theology:rel_end_dream_aether",
                END_DREAM,
                TheologyEnergyBridge.PANTHEON_AETHER_VALKYRIE_ID,
                PantheonRelationSpec.RelationType.HARMONIOUS,
                "celestial_dream_bridge",
                1.15D,
                Set.of("third_party_pantheon", "aether_compat", "celestial_harmony")
        ));
    }

    public static synchronized void register(PantheonProfile profile) {
        if (profile != null && profile.id() != null && !profile.id().isBlank()) {
            PROFILES.put(profile.id().trim().toLowerCase(Locale.ROOT), profile);
        }
    }

    public static synchronized Optional<PantheonProfile> find(String id) {
        registerDefaults();
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String norm = id.trim().toLowerCase(Locale.ROOT);
        if (!norm.contains(":")) {
            norm = EarthTheology.MODID + ":" + norm;
        }
        return Optional.ofNullable(PROFILES.get(norm));
    }

    public static synchronized Collection<PantheonProfile> all() {
        registerDefaults();
        return Collections.unmodifiableCollection(PROFILES.values());
    }

    public static Optional<PantheonProfile> matchOfferingItem(String itemId) {
        registerDefaults();
        if (itemId == null || itemId.isBlank()) {
            return Optional.empty();
        }
        for (PantheonProfile p : all()) {
            if (p.matchesOffering(itemId)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    /**
     * Evaluates doctrinal harmony or conflict when switching from {@code currentPantheonId} to {@code targetPantheonId}.
     */
    public static CovenantSwitchEvaluation evaluateSwitch(
            String currentPantheonId,
            String targetPantheonId,
            boolean alreadyReconciled
    ) {
        registerDefaults();
        if (currentPantheonId == null || currentPantheonId.equalsIgnoreCase(targetPantheonId)) {
            return new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.HARMONIOUS, -5, 2, false);
        }
        List<PantheonRelationSpec> rels = EarthCoreApi.pantheons().findBetween(currentPantheonId, targetPantheonId);
        if (rels.isEmpty()) {
            return new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.SYNCRETIC, 0, 2, false);
        }
        PantheonRelationSpec primary = rels.get(0);
        if (alreadyReconciled) {
            return new CovenantSwitchEvaluation(primary.relationType(), -10, 3, false);
        }
        return switch (primary.relationType()) {
            case HARMONIOUS -> new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.HARMONIOUS, -10, 4, false);
            case SYNCRETIC -> new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.SYNCRETIC, 0, 3, false);
            case TENSION -> new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.TENSION, 15, 1, true);
            case EXCLUSIVE_CONFLICT -> new CovenantSwitchEvaluation(PantheonRelationSpec.RelationType.EXCLUSIVE_CONFLICT, 35, 0, true);
        };
    }

    /**
     * Evaluates boss & multi-dimension enemy defeats for Calamity Consecration rewards.
     */
    public static CalamityConsecration evaluateCalamityVictory(
            String entityTypeId,
            boolean isAbyssalSovereign,
            boolean holdingTrident,
            String activePantheonId
    ) {
        registerDefaults();
        if (isAbyssalSovereign) {
            int bonus = ABYSSAL_TIDE.equals(activePantheonId) ? 4 : 0;
            return new CalamityConsecration(true, true, "abyssal_drowned_sovereign", ABYSSAL_TIDE, 10 + bonus, 7);
        }
        if (entityTypeId == null || entityTypeId.isBlank()) {
            return new CalamityConsecration(false, false, "", "", 0, 0);
        }
        String norm = entityTypeId.trim().toLowerCase(Locale.ROOT);
        CalamityConsecration base = switch (norm) {
            case "minecraft:wither" ->
                    new CalamityConsecration(true, true, "wither", INFERNAL_CRUCIBLE, 12, 8);
            case "minecraft:ender_dragon" ->
                    new CalamityConsecration(true, true, "ender_dragon", END_DREAM, 14, 8);
            case "minecraft:elder_guardian" ->
                    new CalamityConsecration(true, true, "elder_guardian", ABYSSAL_TIDE, 9, 6);
            case "minecraft:warden" ->
                    new CalamityConsecration(true, true, "warden", LIMINAL_FOLKLORE, 11, 7);
            case "minecraft:piglin_brute" ->
                    new CalamityConsecration(true, false, "piglin_brute", INFERNAL_CRUCIBLE, 3, 0);
            case "minecraft:wither_skeleton" ->
                    new CalamityConsecration(true, false, "wither_skeleton", INFERNAL_CRUCIBLE, 2, 0);
            case "minecraft:blaze" ->
                    new CalamityConsecration(true, false, "blaze", INFERNAL_CRUCIBLE, 2, 0);
            case "minecraft:shulker" ->
                    new CalamityConsecration(true, false, "shulker", END_DREAM, 3, 0);
            case "minecraft:enderman" ->
                    new CalamityConsecration(true, false, "enderman", END_DREAM, 1, 0);
            case "minecraft:drowned" -> holdingTrident
                    ? new CalamityConsecration(true, false, "trident_drowned", ABYSSAL_TIDE, 3, 0)
                    : new CalamityConsecration(false, false, "", "", 0, 0);
            default -> {
                if (norm.contains("boss") || norm.contains("sovereign") || norm.contains("valkyrie_queen")) {
                    yield new CalamityConsecration(true, true, "modded_calamity", CREATION_ORDER, 8, 6);
                }
                yield new CalamityConsecration(false, false, "", "", 0, 0);
            }
        };
        if (!base.recognized()) {
            return base;
        }
        int synergy = base.alignedPantheonId().equalsIgnoreCase(activePantheonId) ? (base.isMajorBoss() ? 4 : 1) : 0;
        return new CalamityConsecration(
                true,
                base.isMajorBoss(),
                base.calamityKey(),
                base.alignedPantheonId(),
                base.pietyReward() + synergy,
                base.relicSites()
        );
    }
}
