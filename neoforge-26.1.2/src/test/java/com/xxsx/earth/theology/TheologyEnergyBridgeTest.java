package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.EnergyInteractionContext;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTransferResult;
import com.xxsx.earth.core.energy.SimpleEnergyStorage;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TheologyEnergyBridgeTest {

    @Test
    void faithNeverConvertsDirectlyToElectricityButLightningMiracleCanInduceCopperCoil() {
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
}
