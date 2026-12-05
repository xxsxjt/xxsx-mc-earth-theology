package com.xxsx.earth.theology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.compat.PantheonRelationSpec;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Stage 5 zero-coupling runtime integrations for Earth: Theology:
 * <ul>
 *   <li>The Aether / Aether II Valkyrie Sanctuary Resonance (dimension & entity-ID driven, zero hard deps)</li>
 *   <li>Shrine Altar Universal Reconciliation Rite ({@code ecumenical_synod_rite} between Orthodox Sanctum & Heavenly Dao)</li>
 * </ul>
 */
public final class TheologyStage5Compat {

    public static final String ECUMENICAL_RITE_ID = "ecumenical_synod_rite";
    private static final String LAST_AETHER_TICK_KEY = "EarthTheologyStage5AetherTick";
    private static final String LAST_RECONCILE_TICK_KEY = "EarthTheologyStage5ReconcileTick";

    private TheologyStage5Compat() {
    }

    public record AetherResonanceBonus(int blessedTicks, int slowFallingTicks, int pietyDelta, boolean active) {
    }

    public static boolean isAetherDimensionId(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return false;
        }
        String norm = dimensionId.trim().toLowerCase(Locale.ROOT);
        return norm.startsWith("aether:") || norm.startsWith("aether_ii:");
    }

    public static boolean isValkyrieEntityId(String entityTypeId) {
        if (entityTypeId == null || entityTypeId.isBlank()) {
            return false;
        }
        String norm = entityTypeId.trim().toLowerCase(Locale.ROOT);
        return (norm.startsWith("aether:") || norm.startsWith("aether_ii:")) && norm.contains("valkyrie");
    }

    public static AetherResonanceBonus computeAetherResonance(boolean inAetherDimension, int nearbyValkyries, int sanctumScore) {
        int valkyries = Math.max(0, nearbyValkyries);
        int sanctum = Math.max(0, sanctumScore);
        if (!inAetherDimension && valkyries == 0) {
            return new AetherResonanceBonus(0, 0, 0, false);
        }
        int blessedTicks = 240 + (inAetherDimension ? 160 : 0) + Math.min(3, valkyries) * 120 + Math.min(40, sanctum) * 4;
        int slowFallingTicks = (inAetherDimension || valkyries > 0) ? (140 + Math.min(3, valkyries) * 60) : 0;
        int pietyDelta = (inAetherDimension && valkyries > 0) ? 2 : 1;
        return new AetherResonanceBonus(blessedTicks, slowFallingTicks, pietyDelta, true);
    }

    public static boolean isEcumenicalRiteSupportedByPantheon() {
        List<PantheonRelationSpec> relations = EarthCoreApi.pantheons()
                .findBetween(TheologyEnergyBridge.PANTHEON_ORTHODOX_ID, TheologyEnergyBridge.PANTHEON_DAO_ID);
        return relations.stream().anyMatch(rel -> rel.canReconcileWith(ECUMENICAL_RITE_ID));
    }

    public static boolean canPerformEcumenicalReconciliation(int sanctumScore, boolean holdingSacredOffering) {
        return holdingSacredOffering && sanctumScore >= 5 && isEcumenicalRiteSupportedByPantheon();
    }

    /**
     * Runtime pulse invoked from {@link TheologyEvents#onPlayerTickPost} every 80 ticks.
     */
    public static void pulseAetherSanctuaryResonance(ServerLevel level, ServerPlayer player) {
        String dimId = level.dimension().identifier().toString();
        boolean inAether = isAetherDimensionId(dimId);
        int nearbyValkyries = 0;
        AABB box = player.getBoundingBox().inflate(14.0D);
        for (LivingEntity ent : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(ent.getType());
            if (isValkyrieEntityId(typeId.toString())) {
                nearbyValkyries++;
            }
        }
        int sanctum = SanctumFieldSavedData.get(level).getSanctumAt(level, player.blockPosition());
        AetherResonanceBonus bonus = computeAetherResonance(inAether, nearbyValkyries, sanctum);
        if (!bonus.active()) {
            return;
        }
        long now = level.getGameTime();
        long last = player.getPersistentData().getLongOr(LAST_AETHER_TICK_KEY, -2000L);
        if (now - last < 400L) {
            return;
        }
        player.getPersistentData().putLong(LAST_AETHER_TICK_KEY, now);
        player.addEffect(new MobEffectInstance(EarthTheology.BLESSED, bonus.blessedTicks(), 0, true, true, true));
        if (bonus.slowFallingTicks() > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, bonus.slowFallingTicks(), 0, true, false, true));
        }
        PietyAttachment piety = player.getData(EarthTheology.PIETY.get());
        piety.addPiety(bonus.pietyDelta());
        player.setData(EarthTheology.PIETY.get(), piety);
        TheologyBlocks.emitSacredParticles(level, player.blockPosition(), 6, 4, 6);
        player.sendSystemMessage(Component.translatable("theology.earth_theology.stage5.aether_resonance", bonus.pietyDelta())
                .withStyle(ChatFormatting.AQUA), true);
    }

    /**
     * Attempts the Shrine Altar Universal Reconciliation Rite when a sneaking player presents
     * Incense or a Prayer Candle at a Shrine Altar.
     */
    public static boolean tryPerformShrineReconciliationRite(
            ServerLevel level,
            ServerPlayer player,
            BlockPos altarPos,
            ItemStack held
    ) {
        boolean offering = held.is(EarthTheology.INCENSE.get()) || held.is(EarthTheology.PRAYER_CANDLE_ITEM.get());
        int sanctum = SanctumFieldSavedData.get(level).getSanctumAt(level, altarPos);
        if (!canPerformEcumenicalReconciliation(sanctum, offering)) {
            return false;
        }
        long now = level.getGameTime();
        long last = player.getPersistentData().getLongOr(LAST_RECONCILE_TICK_KEY, -2000L);
        if (now - last < 200L) {
            return false;
        }
        player.getPersistentData().putLong(LAST_RECONCILE_TICK_KEY, now);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        SanctumFieldSavedData.get(level).clearDesecrationAtAltar(level, altarPos);
        TheologyPantheonRuntime.onEcumenicalReconciliationSucceeded(player);
        PietyAttachment piety = player.getData(EarthTheology.PIETY.get());
        piety.addPiety(3);
        player.setData(EarthTheology.PIETY.get(), piety);

        AABB area = new AABB(altarPos).inflate(12.0D);
        for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e instanceof ServerPlayer || e instanceof net.minecraft.world.entity.npc.villager.Villager)) {
            ally.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 600, 0, false, true, true));
            ally.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 800, 0, false, true, true));
        }
        level.playSound(null, altarPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.75F, 1.25F);
        level.playSound(null, altarPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 1.15F);
        TheologyBlocks.emitSacredParticles(level, altarPos, 14, 10, 12);
        player.sendSystemMessage(Component.translatable("theology.earth_theology.stage5.reconcile_rite")
                .withStyle(ChatFormatting.GOLD), true);
        return true;
    }
}
