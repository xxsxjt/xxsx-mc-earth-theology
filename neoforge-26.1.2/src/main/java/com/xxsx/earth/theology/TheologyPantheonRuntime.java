package com.xxsx.earth.theology;

import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Runtime execution layer for Earth: Theology's systematic MC-native 6-Pantheon &
 * Multi-Dimension Theology system:
 * <ul>
 *   <li>Shrine Altar Covenant Attunement (with conflict tension &amp; ecumenical reconciliation)</li>
 *   <li>Abyssal Sovereign Trial Rite (Heart of the Sea at water-adjacent altar)</li>
 *   <li>Boss &amp; Dimensional Calamity Consecration (Wither, Ender Dragon, Elder Guardian, Warden, Drowned Sovereign, Nether/End foes)</li>
 *   <li>Multi-Dimension Covenant Grace pulses</li>
 * </ul>
 */
public final class TheologyPantheonRuntime {
    public static final String SOVEREIGN_TAG = "EarthTheologyAbyssalSovereign";
    private static final String LAST_COVENANT_PULSE_KEY = "EarthTheologyCovenantPulseTick";
    private static final String LAST_TRIAL_TICK_KEY = "EarthTheologyAbyssalTrialTick";

    private TheologyPantheonRuntime() {}

    public static boolean tryShrineCovenantInteraction(
            ServerLevel level,
            ServerPlayer player,
            BlockPos altarPos,
            ItemStack held
    ) {
        if (held == null || held.isEmpty()) {
            return false;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
        Optional<TheologyPantheonCatalog.PantheonProfile> matchedOpt =
                TheologyPantheonCatalog.matchOfferingItem(itemId.toString());
        if (matchedOpt.isEmpty()) {
            return false;
        }

        if (held.is(Items.HEART_OF_THE_SEA) && hasWaterNearby(level, altarPos, 6)) {
            if (trySummonAbyssalSovereign(level, player, altarPos, held)) {
                return true;
            }
        }

        TheologyPantheonCatalog.PantheonProfile target = matchedOpt.get();
        CovenantAttachment cov = player.getData(EarthTheology.COVENANT.get());
        boolean reconciled = cov.isReconciledWith(target.id());
        TheologyPantheonCatalog.CovenantSwitchEvaluation eval =
                TheologyPantheonCatalog.evaluateSwitch(cov.activePantheonId(), target.id(), reconciled);

        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        cov.setActivePantheonId(target.id());
        cov.adjustTension(eval.tensionDelta());
        player.setData(EarthTheology.COVENANT.get(), cov);

        if (eval.pietyDelta() > 0) {
            PietyAttachment piety = player.getData(EarthTheology.PIETY.get());
            piety.addPiety(eval.pietyDelta());
            player.setData(EarthTheology.PIETY.get(), piety);
        }

        level.playSound(null, altarPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.85F, 1.15F);
        TheologyBlocks.emitSacredParticles(level, altarPos, 12, 8, 12);

        Component pantheonName = Component.translatable(target.nameLangKey());
        if (eval.requiresReconciliation()) {
            player.sendSystemMessage(Component.translatable(
                    "theology.earth_theology.covenant.attuned_tension",
                    pantheonName,
                    cov.doctrinalTension()
            ).withStyle(ChatFormatting.YELLOW), true);
        } else {
            player.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 600, 0, false, true, true));
            player.sendSystemMessage(Component.translatable(
                    "theology.earth_theology.covenant.attuned",
                    pantheonName,
                    eval.pietyDelta()
            ).withStyle(ChatFormatting.GOLD), true);
        }
        return true;
    }

    private static boolean trySummonAbyssalSovereign(
            ServerLevel level,
            ServerPlayer player,
            BlockPos altarPos,
            ItemStack offering
    ) {
        long now = level.getGameTime();
        long last = player.getPersistentData().getLongOr(LAST_TRIAL_TICK_KEY, -2400L);
        if (now - last < 600L) {
            return false;
        }
        Drowned sovereign = EntityType.DROWNED.create(level, EntitySpawnReason.EVENT);
        if (sovereign == null) {
            return false;
        }
        player.getPersistentData().putLong(LAST_TRIAL_TICK_KEY, now);
        if (!player.getAbilities().instabuild) {
            offering.shrink(1);
        }
        sovereign.setPos(altarPos.getX() + 0.5D, altarPos.getY() + 1.5D, altarPos.getZ() + 0.5D);
        sovereign.setCustomName(Component.translatable("entity.earth_theology.abyssal_drowned_sovereign")
                .withStyle(ChatFormatting.AQUA));
        sovereign.setCustomNameVisible(true);
        sovereign.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        sovereign.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.NAUTILUS_SHELL));
        sovereign.setDropChance(EquipmentSlot.MAINHAND, 0.35F);
        sovereign.setDropChance(EquipmentSlot.OFFHAND, 1.0F);
        sovereign.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 4, false, true, true));
        sovereign.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 1, false, true, true));
        sovereign.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 6000, 1, false, true, true));
        sovereign.addEffect(new MobEffectInstance(MobEffects.GLOWING, 6000, 0, false, false, true));
        sovereign.getPersistentData().putBoolean(SOVEREIGN_TAG, true);
        sovereign.setPersistenceRequired();
        level.addFreshEntity(sovereign);

        level.playSound(null, altarPos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 1.2F, 0.85F);
        TheologyBlocks.emitSacredParticles(level, altarPos, 18, 12, 16);
        player.sendSystemMessage(Component.translatable("theology.earth_theology.trial.abyssal_summoned")
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    public static void onEnemySlain(ServerLevel level, ServerPlayer killer, LivingEntity victim) {
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        boolean isSovereign = victim.getPersistentData().getBooleanOr(SOVEREIGN_TAG, false);
        boolean holdingTrident = victim.getMainHandItem().is(Items.TRIDENT);
        CovenantAttachment cov = killer.getData(EarthTheology.COVENANT.get());

        TheologyPantheonCatalog.CalamityConsecration consecration =
                TheologyPantheonCatalog.evaluateCalamityVictory(
                        typeId.toString(), isSovereign, holdingTrident, cov.activePantheonId());
        if (!consecration.recognized()) {
            return;
        }

        PietyAttachment piety = killer.getData(EarthTheology.PIETY.get());
        piety.addPiety(consecration.pietyReward());
        killer.setData(EarthTheology.PIETY.get(), piety);

        cov.incrementCalamities();
        if (consecration.isMajorBoss()) {
            cov.adjustTension(-20);
        }
        killer.setData(EarthTheology.COVENANT.get(), cov);

        TheologyBlocks.emitSacredParticles(level, victim.blockPosition(),
                consecration.isMajorBoss() ? 20 : 8,
                consecration.isMajorBoss() ? 14 : 4,
                consecration.isMajorBoss() ? 18 : 6);

        if (consecration.isMajorBoss()) {
            ItemStack relic = TheologyItems.RelicItem.create(
                    killer.getScoreboardName() + " · " + consecration.calamityKey(),
                    consecration.relicSites()
            );
            victim.spawnAtLocation(level, relic);
            if (isSovereign) {
                int shardCount = AbyssalBossLoop.computeCrownShardDrops(true, 1);
                victim.spawnAtLocation(level, new ItemStack(EarthTheology.ABYSSAL_CROWN_SHARD.get(), shardCount));
            }
            killer.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 1200, 1, false, true, true));
            killer.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 1200, 0, false, true, true));
            level.playSound(null, victim.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9F, 1.05F);
            killer.sendSystemMessage(Component.translatable(
                    "theology.earth_theology.calamity.boss_consecrated",
                    Component.translatable("calamity.earth_theology." + consecration.calamityKey()),
                    consecration.pietyReward()
            ).withStyle(ChatFormatting.GOLD), false);
        } else {
            killer.sendSystemMessage(Component.translatable(
                    "theology.earth_theology.calamity.foe_consecrated",
                    consecration.pietyReward()
            ).withStyle(ChatFormatting.AQUA), true);
        }
    }

    public static void pulseMultiDimensionCovenantGrace(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        long last = player.getPersistentData().getLongOr(LAST_COVENANT_PULSE_KEY, -2000L);
        if (now - last < 400L) {
            return;
        }
        CovenantAttachment cov = player.getData(EarthTheology.COVENANT.get());
        if (cov.doctrinalTension() >= 50) {
            return;
        }
        String dimId = level.dimension().identifier().toString();
        int sanctum = SanctumFieldSavedData.get(level).getSanctumAt(level, player.blockPosition());
        boolean triggered = false;

        switch (cov.activePantheonId()) {
            case TheologyPantheonCatalog.CREATION_ORDER -> {
                if ("minecraft:overworld".equals(dimId) && sanctum >= 10) {
                    player.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 460, 0, true, false, true));
                    triggered = true;
                }
            }
            case TheologyPantheonCatalog.LIMINAL_FOLKLORE -> {
                if (player.getY() < 48 || level.isRaining()) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 500, 0, true, false, true));
                    triggered = true;
                }
            }
            case TheologyPantheonCatalog.GLITCH_HERESY -> {
                if ("minecraft:the_nether".equals(dimId) || "minecraft:the_end".equals(dimId) || player.getY() < 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.HASTE, 460, 0, true, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.SPEED, 460, 0, true, false, true));
                    triggered = true;
                }
            }
            case TheologyPantheonCatalog.ABYSSAL_TIDE -> {
                if (player.isInWater() || level.isRainingAt(player.blockPosition()) || hasWaterNearby(level, player.blockPosition(), 4)) {
                    player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 500, 0, true, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 320, 0, true, false, true));
                    triggered = true;
                }
            }
            case TheologyPantheonCatalog.INFERNAL_CRUCIBLE -> {
                if ("minecraft:the_nether".equals(dimId)) {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 500, 0, true, false, true));
                    triggered = true;
                }
            }
            case TheologyPantheonCatalog.END_DREAM -> {
                if ("minecraft:the_end".equals(dimId)) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 460, 0, true, false, true));
                    player.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 500, 0, true, false, true));
                    triggered = true;
                }
            }
            default -> {}
        }

        if (triggered) {
            player.getPersistentData().putLong(LAST_COVENANT_PULSE_KEY, now);
        }
    }

    public static void onEcumenicalReconciliationSucceeded(ServerPlayer player) {
        CovenantAttachment cov = player.getData(EarthTheology.COVENANT.get());
        cov.reconcileAllRegistered();
        player.setData(EarthTheology.COVENANT.get(), cov);
    }

    private static boolean hasWaterNearby(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos p : BlockPos.betweenClosed(
                center.offset(-radius, -2, -radius),
                center.offset(radius, 2, radius))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    public static boolean summonAbyssalSovereignAt(
            ServerLevel level,
            ServerPlayer player,
            BlockPos pos,
            ItemStack offering
    ) {
        if (!hasWaterNearby(level, pos, 8) && !level.isRainingAt(pos.above())) {
            return false;
        }
        return trySummonAbyssalSovereign(level, player, pos, offering);
    }
}
