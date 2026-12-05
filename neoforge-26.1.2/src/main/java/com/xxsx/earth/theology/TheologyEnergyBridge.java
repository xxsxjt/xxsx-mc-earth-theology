package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.sociology.CivicDecreeSpec;
import com.xxsx.earth.core.sociology.CivicGuildSpec;
import com.xxsx.earth.core.compat.PantheonRelationSpec;
import com.xxsx.earth.core.compat.ThirdPartyCompatSpec;
import com.xxsx.earth.core.energy.ContextualEnergyInteraction;
import com.xxsx.earth.core.energy.EnergyConservationPolicy;
import com.xxsx.earth.core.energy.EnergyDomain;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTypeSpec;
import com.xxsx.earth.core.matter.ItemSubstanceRegistry;
import com.xxsx.earth.core.matter.MatterMixture;
import com.xxsx.earth.core.matter.MiscibilityGroup;
import com.xxsx.earth.core.matter.SubstancePhase;
import com.xxsx.earth.core.matter.SubstanceSpec;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Registers Earth: Theology's heterogeneous Faith/Devotion domain, consecrated holy-water
 * dissolution and immersion purification hooks, pantheon relations, and opt-in third-party
 * mythological compat profiles (such as The Aether Valkyrie faith) with {@code earth_core v0.7.1+}.
 *
 * <p>Per Earth Series heterogeneous energy law, Faith is NOT directly convertible into electricity;
 * only concrete manifested physical events (such as a lightning miracle inductively exciting a
 * copper coil) are permitted as opt-in hooks.</p>
 */
public final class TheologyEnergyBridge {
    public static final String DEVOTION_FAITH_ID = "earth_theology:devotion_faith";
    public static final String HOLY_WATER_SUBSTANCE_ID = "earth_theology:holy_water";
    public static final String LIGHTNING_MIRACLE_COIL_ID = "earth_theology:lightning_miracle_coil_induction";
    public static final String COMPAT_AETHER_VALKYRIE_ID = "earth_theology:compat_aether_valkyrie";
    public static final String COMPAT_AETHER_II_VALKYRIE_ID = "earth_theology:compat_aether_ii_valkyrie";
    public static final String PANTHEON_ORTHODOX_ID = "earth_theology:orthodox_sanctum";
    public static final String PANTHEON_DAO_ID = "earth_xuanxue:heavenly_dao";
    public static final String PANTHEON_AETHER_VALKYRIE_ID = "aether:valkyrie_order";
    public static final String RELATION_ORTHODOX_DAO_ID = "earth_theology:relation_orthodox_vs_dao";
    public static final String RELATION_ORTHODOX_VALKYRIE_ID = "earth_theology:relation_orthodox_valkyrie";

    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private TheologyEnergyBridge() {}

    public static void register() {
        if (!REGISTERED.compareAndSet(false, true)) {
            return;
        }
        EarthCoreApi.energies().registerType(new EnergyTypeSpec(
                DEVOTION_FAITH_ID,
                EnergyDomain.FAITH,
                "Devotion",
                EnergyConservationPolicy.CONCEPTUAL_POOL,
                0xFFD54F,
                "energy.earth_theology.devotion_faith",
                Set.of("supernatural", "devotion", "sanctum")
        ));

        EarthCoreApi.energyInteractions().register(new ContextualEnergyInteraction(
                LIGHTNING_MIRACLE_COIL_ID,
                DEVOTION_FAITH_ID,
                EnergyRegistry.ELECTRICAL_CHARGE_ID,
                "copper_induction_coil",
                "energy_interaction.earth_theology.lightning_miracle_coil",
                (consumed, ctx) -> {
                    if (!ctx.environmentTags().contains("lightning_miracle")) {
                        return 0L;
                    }
                    return Math.max(0L, Math.round(consumed * 3.0D * ctx.couplingEfficiency()));
                }
        ));

        EarthCoreApi.substances().register(new SubstanceSpec(
                HOLY_WATER_SUBSTANCE_ID,
                "substance.earth_theology.holy_water",
                SubstancePhase.LIQUID,
                MiscibilityGroup.AQUEOUS,
                1005.0D,
                273.0D,
                373.2D,
                0.0D,
                0.60D,
                0.15D,
                0.40D,
                1000,
                0.25D,
                0xFFF59D
        ));

        // Consecrated catalysts dissolve into 3D diffusing holy water pools
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_theology:holy_water",
                MatterMixture.single(HOLY_WATER_SUBSTANCE_ID, SubstancePhase.LIQUID, 250_000L, 293),
                HOLY_WATER_SUBSTANCE_ID,
                180_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_theology:incense",
                MatterMixture.single(HOLY_WATER_SUBSTANCE_ID, SubstancePhase.POWDER, 120_000L, 293),
                HOLY_WATER_SUBSTANCE_ID,
                55_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_theology:relic",
                MatterMixture.single(HOLY_WATER_SUBSTANCE_ID, SubstancePhase.SOLID, 500_000L, 293),
                HOLY_WATER_SUBSTANCE_ID,
                250_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().registerPrecipitate(
                HOLY_WATER_SUBSTANCE_ID,
                "earth_theology:incense"
        );

        // Immersion purification hook: consecrated baptismal pools (>= 2% holy water) cleanse afflictions
        EarthCoreApi.fluids().registerImmersionHook((level, player, pos, sparseCell, effectiveComposition) -> {
            if (level == null || player == null || effectiveComposition == null) {
                return;
            }
            if (level.getGameTime() % 20L != 0L) {
                return;
            }
            int holyPermille = effectiveComposition.concentrationOf(HOLY_WATER_SUBSTANCE_ID);
            if (!shouldPurifyInHolyWater(holyPermille)) {
                return;
            }
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.WITHER);
            player.removeEffect(MobEffects.WEAKNESS);
            if (!player.hasEffect(MobEffects.REGENERATION)) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true));
            }
        });

        // Pillar 5: Third-party mythological soft-compat (The Aether Valkyrie faith propagation)
        EarthCoreApi.thirdPartyCompat().register(new ThirdPartyCompatSpec(
                COMPAT_AETHER_VALKYRIE_ID,
                "aether",
                "earth_theology",
                "faith",
                "compat.earth_theology.aether_valkyrie",
                Set.of("valkyrie_faith_propagation", "sky_sanctum_blessing", "pantheon_bridge")
        ));
        EarthCoreApi.thirdPartyCompat().register(new ThirdPartyCompatSpec(
                COMPAT_AETHER_II_VALKYRIE_ID,
                "aether_ii",
                "earth_theology",
                "faith",
                "compat.earth_theology.aether_ii_valkyrie",
                Set.of("valkyrie_faith_propagation", "sky_sanctum_blessing", "pantheon_bridge")
        ));

        // Cross-mod pantheon relation rules (conflict + ecumenical reconciliation & harmonious covenant)
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                RELATION_ORTHODOX_DAO_ID,
                PANTHEON_ORTHODOX_ID,
                PANTHEON_DAO_ID,
                PantheonRelationSpec.RelationType.TENSION,
                "ecumenical_synod_rite",
                0.85D,
                Set.of("cross_mod_theology", "reconcilable_tension", "syncretism_supported")
        ));
        EarthCoreApi.pantheons().register(new PantheonRelationSpec(
                RELATION_ORTHODOX_VALKYRIE_ID,
                PANTHEON_ORTHODOX_ID,
                PANTHEON_AETHER_VALKYRIE_ID,
                PantheonRelationSpec.RelationType.HARMONIOUS,
                "valkyrie_covenant_blessing",
                1.15D,
                Set.of("third_party_pantheon", "aether_compat", "devotion_synergy")
        ));

        // Stage 7 Sociology SPI Bridge: Sanctuary Conclave Guild & Ecumenical Accord Decree
        EarthCoreApi.sociology().registerGuild(new CivicGuildSpec(
                "earth_theology:sanctuary_conclave",
                "earth_theology",
                "Sanctuary Conclave",
                "THE",
                1.15,
                "Ecumenical priestly order harmonizing settlement shrines, piety, and cross-pantheon sanctuaries"
        ));
        EarthCoreApi.sociology().registerDecree(new CivicDecreeSpec(
                "earth_theology:ecumenical_sanctuary_accord",
                "earth_theology",
                "Ecumenical Sanctuary Accord",
                1.12,
                1.18,
                15,
                "Civic sanctuary charter easing doctrinal tension and strengthening regional ward protection"
        ));
        TheologyPantheonCatalog.registerDefaults();
    }

    public static boolean shouldPurifyInHolyWater(int holyPermille) {
        return holyPermille >= 20;
    }
}
