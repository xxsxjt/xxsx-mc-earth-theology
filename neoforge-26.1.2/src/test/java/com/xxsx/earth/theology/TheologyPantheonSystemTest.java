package com.xxsx.earth.theology;

import static org.junit.jupiter.api.Assertions.*;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.compat.PantheonRelationSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TheologyPantheonSystemTest {

    @BeforeAll
    static void init() {
        TheologyEnergyBridge.register();
        TheologyPantheonCatalog.registerDefaults();
    }

    @Test
    void sixMcNativePantheonsAndRelationMatrixRegisteredInEarthCore() {
        assertTrue(TheologyPantheonCatalog.all().size() >= 6);
        assertTrue(TheologyPantheonCatalog.find("creation_order").isPresent());
        assertTrue(TheologyPantheonCatalog.find("liminal_folklore").isPresent());
        assertTrue(TheologyPantheonCatalog.find("glitch_heresy").isPresent());
        assertTrue(TheologyPantheonCatalog.find("abyssal_tide").isPresent());
        assertTrue(TheologyPantheonCatalog.find("infernal_crucible").isPresent());
        assertTrue(TheologyPantheonCatalog.find("end_dream").isPresent());

        // Exclusive conflict between Creation Order and Rift Heresy, reconcilable by Ecumenical Synod Rite
        var conflict = EarthCoreApi.pantheons().findBetween(
                TheologyPantheonCatalog.CREATION_ORDER, TheologyPantheonCatalog.GLITCH_HERESY);
        assertFalse(conflict.isEmpty());
        assertEquals(PantheonRelationSpec.RelationType.EXCLUSIVE_CONFLICT, conflict.get(0).relationType());
        assertTrue(conflict.get(0).canReconcileWith(TheologyStage5Compat.ECUMENICAL_RITE_ID));

        // Harmonious bond between Creation Order and End Dream
        var harmony = EarthCoreApi.pantheons().findBetween(
                TheologyPantheonCatalog.CREATION_ORDER, TheologyPantheonCatalog.END_DREAM);
        assertFalse(harmony.isEmpty());
        assertEquals(PantheonRelationSpec.RelationType.HARMONIOUS, harmony.get(0).relationType());
    }

    @Test
    void covenantSwitchEvaluatesConflictTensionAndReconciliationRelief() {
        var conflictSwitch = TheologyPantheonCatalog.evaluateSwitch(
                TheologyPantheonCatalog.CREATION_ORDER, TheologyPantheonCatalog.GLITCH_HERESY, false);
        assertTrue(conflictSwitch.requiresReconciliation());
        assertEquals(35, conflictSwitch.tensionDelta());

        var reconciledSwitch = TheologyPantheonCatalog.evaluateSwitch(
                TheologyPantheonCatalog.CREATION_ORDER, TheologyPantheonCatalog.GLITCH_HERESY, true);
        assertFalse(reconciledSwitch.requiresReconciliation());
        assertTrue(reconciledSwitch.tensionDelta() <= 0);
        assertTrue(reconciledSwitch.pietyDelta() > 0);
    }

    @Test
    void bossAndMultiDimensionCalamitiesGrantSynergizedConsecration() {
        var witherBase = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:wither", false, false, TheologyPantheonCatalog.CREATION_ORDER);
        var witherInfernal = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:wither", false, false, TheologyPantheonCatalog.INFERNAL_CRUCIBLE);
        assertTrue(witherBase.recognized() && witherBase.isMajorBoss());
        assertTrue(witherInfernal.pietyReward() > witherBase.pietyReward());

        var dragon = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:ender_dragon", false, false, TheologyPantheonCatalog.END_DREAM);
        assertTrue(dragon.recognized() && dragon.isMajorBoss());
        assertEquals(18, dragon.pietyReward());

        var sovereign = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:drowned", true, true, TheologyPantheonCatalog.ABYSSAL_TIDE);
        assertTrue(sovereign.recognized() && sovereign.isMajorBoss());
        assertEquals("abyssal_drowned_sovereign", sovereign.calamityKey());
        assertEquals(14, sovereign.pietyReward());

        var tridentDrowned = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:drowned", false, true, TheologyPantheonCatalog.ABYSSAL_TIDE);
        assertTrue(tridentDrowned.recognized() && !tridentDrowned.isMajorBoss());

        var plainDrowned = TheologyPantheonCatalog.evaluateCalamityVictory(
                "minecraft:drowned", false, false, TheologyPantheonCatalog.ABYSSAL_TIDE);
        assertFalse(plainDrowned.recognized());
    }

    @Test
    void covenantAttachmentReconcilesAndTracksCalamities() {
        CovenantAttachment cov = new CovenantAttachment();
        assertEquals(TheologyPantheonCatalog.CREATION_ORDER, cov.activePantheonId());
        cov.adjustTension(40);
        assertEquals(40, cov.doctrinalTension());
        cov.reconcileAllRegistered();
        assertEquals(0, cov.doctrinalTension());
        assertTrue(cov.isReconciledWith(TheologyPantheonCatalog.GLITCH_HERESY));
        cov.incrementCalamities();
        assertEquals(1, cov.calamitiesConsecrated());
    }
}
