package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.compat.PantheonRelationSpec;
import com.xxsx.earth.core.energy.EnergyInteractionContext;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTransferResult;
import com.xxsx.earth.core.energy.SimpleEnergyStorage;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TheologyEnergyBridgeTest {
    @Test
    void registersFaithDomainAndRequiresLightningMiracleForCoilInduction() {
        TheologyEnergyBridge.register();

        assertTrue(EarthCoreApi.energies().findType(TheologyEnergyBridge.DEVOTION_FAITH_ID).isPresent());
        assertTrue(EarthCoreApi.substances().find(TheologyEnergyBridge.HOLY_WATER_SUBSTANCE_ID).isPresent());

        SimpleEnergyStorage altar = new SimpleEnergyStorage(TheologyEnergyBridge.DEVOTION_FAITH_ID, 500, 500, 500, 200);
        SimpleEnergyStorage capacitor = new SimpleEnergyStorage(EnergyRegistry.ELECTRICAL_CHARGE_ID, 1000, 1000, 1000, 0);

        // Direct transfer rejected
        assertFalse(EarthCoreApi.energyTransfer().transferDirect(altar, capacitor, 50, false).allowed());

        // Copper coil WITHOUT lightning_miracle produces 0
        EnergyInteractionContext plainCoil = EnergyInteractionContext.simple("copper_induction_coil", 0.5D);
        assertFalse(EarthCoreApi.energyTransfer().interactContextually(altar, capacitor, 50, plainCoil, false).allowed());

        // Lightning miracle striking copper induction coil induces current
        EnergyInteractionContext stormCoil = new EnergyInteractionContext(
                "copper_induction_coil", 293.0D, 0.5D, Set.of("lightning_miracle"), Map.of());
        EnergyTransferResult induced = EarthCoreApi.energyTransfer().interactContextually(altar, capacitor, 50, stormCoil, false);
        assertTrue(induced.allowed());
        assertEquals(50, induced.sourceExtracted());
        assertEquals(75, induced.targetInserted());
    }

    @Test
    void registersHolyWaterDissolutionAetherCompatAndPantheonRelations() {
        TheologyEnergyBridge.register();

        assertTrue(EarthCoreApi.itemSubstances().find("earth_theology:holy_water").orElseThrow().isWaterSoluble());
        assertTrue(EarthCoreApi.itemSubstances().find("earth_theology:incense").orElseThrow().isWaterSoluble());
        assertTrue(EarthCoreApi.itemSubstances().find("earth_theology:relic").orElseThrow().isWaterSoluble());
        assertFalse(TheologyEnergyBridge.shouldPurifyInHolyWater(10));
        assertTrue(TheologyEnergyBridge.shouldPurifyInHolyWater(20));

        assertTrue(EarthCoreApi.thirdPartyCompat().find(TheologyEnergyBridge.COMPAT_AETHER_VALKYRIE_ID).isPresent());
        assertFalse(EarthCoreApi.thirdPartyCompat().findByTargetMod("aether").isEmpty());

        var daoRelation = EarthCoreApi.pantheons().find(TheologyEnergyBridge.RELATION_ORTHODOX_DAO_ID).orElseThrow();
        assertEquals(PantheonRelationSpec.RelationType.TENSION, daoRelation.relationType());
        assertTrue(daoRelation.canReconcileWith("ecumenical_synod_rite"));

        var valkyrieRelations = EarthCoreApi.pantheons().findBetween(
                TheologyEnergyBridge.PANTHEON_ORTHODOX_ID,
                TheologyEnergyBridge.PANTHEON_AETHER_VALKYRIE_ID);
        assertEquals(1, valkyrieRelations.size());
        assertEquals(PantheonRelationSpec.RelationType.HARMONIOUS, valkyrieRelations.get(0).relationType());
    }
}
