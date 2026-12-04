package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TheologyStage5CompatTest {

    @Test
    void detectsAetherAndAetherIiDimensionsAndValkyriesZeroCoupling() {
        assertTrue(TheologyStage5Compat.isAetherDimensionId("aether:the_aether"));
        assertTrue(TheologyStage5Compat.isAetherDimensionId("aether_ii:holy_isles"));
        assertFalse(TheologyStage5Compat.isAetherDimensionId("minecraft:overworld"));

        assertTrue(TheologyStage5Compat.isValkyrieEntityId("aether:valkyrie"));
        assertTrue(TheologyStage5Compat.isValkyrieEntityId("aether_ii:valkyrie_queen"));
        assertFalse(TheologyStage5Compat.isValkyrieEntityId("minecraft:villager"));

        var inactive = TheologyStage5Compat.computeAetherResonance(false, 0, 20);
        assertFalse(inactive.active());
        assertEquals(0, inactive.blessedTicks());

        var skyBonus = TheologyStage5Compat.computeAetherResonance(true, 2, 15);
        assertTrue(skyBonus.active());
        assertTrue(skyBonus.blessedTicks() >= 600);
        assertTrue(skyBonus.slowFallingTicks() >= 200);
        assertEquals(2, skyBonus.pietyDelta());
    }

    @Test
    void ecumenicalReconciliationRiteMatchesPantheonRegistryAndAetherIiProfile() {
        TheologyEnergyBridge.register();
        assertTrue(EarthCoreApi.thirdPartyCompat().find(TheologyEnergyBridge.COMPAT_AETHER_II_VALKYRIE_ID).isPresent());
        assertFalse(EarthCoreApi.thirdPartyCompat().findByTargetMod("aether_ii").isEmpty());
        assertTrue(TheologyStage5Compat.isEcumenicalRiteSupportedByPantheon());
        assertTrue(TheologyStage5Compat.canPerformEcumenicalReconciliation(10, true));
        assertFalse(TheologyStage5Compat.canPerformEcumenicalReconciliation(2, true));
        assertFalse(TheologyStage5Compat.canPerformEcumenicalReconciliation(15, false));
    }
}
