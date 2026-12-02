package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.ContextualEnergyInteraction;
import com.xxsx.earth.core.energy.EnergyConservationPolicy;
import com.xxsx.earth.core.energy.EnergyDomain;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTypeSpec;
import com.xxsx.earth.core.matter.MiscibilityGroup;
import com.xxsx.earth.core.matter.SubstancePhase;
import com.xxsx.earth.core.matter.SubstanceSpec;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Registers theology's heterogeneous Faith domain and lore-consistent contextual hooks
 * with {@code earth_core v0.7.0}.
 * <p>
 * Faith is NEVER directly convertible into electricity; only concrete manifested physical events
 * (such as a lightning miracle inductively exciting a copper coil) are permitted as opt-in hooks.
 */
public final class TheologyEnergyBridge {

    public static final String DEVOTION_FAITH_ID = "earth_theology:devotion_faith";
    public static final String HOLY_WATER_SUBSTANCE_ID = "earth_theology:holy_water";
    public static final String LIGHTNING_MIRACLE_COIL_ID = "earth_theology:lightning_miracle_coil_induction";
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
    }
}
