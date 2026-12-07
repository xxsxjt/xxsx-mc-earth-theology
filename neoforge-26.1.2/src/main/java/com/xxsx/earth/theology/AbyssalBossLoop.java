package com.xxsx.earth.theology;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Stage 8 closed boss loop for Abyssal Drowned Sovereign:
 * <ul>
 *   <li>Abyssal Tide Armor counterplay: mundane hits deal 55% damage until shattered by Holy Water,
 *       Pilgrim Staff, Pantheon Relics, Sanctified Sea Chalice, or a Blessed attacker.</li>
 *   <li>Guaranteed unique boss drop ({@code earth_theology:abyssal_crown_shard}) used to craft
 *       {@code sanctified_sea_chalice} and empowered {@code abyssal_trident_crest}.</li>
 * </ul>
 */
public final class AbyssalBossLoop {
    public static final String TIDE_ARMOR_BROKEN_UNTIL = "earth_theology_tide_armor_broken_until";
    public static final int TIDE_ARMOR_BREAK_TICKS = 240;
    public static final int CHALICE_PIETY_COST = 25;

    private AbyssalBossLoop() {
    }

    public record SovereignDamageResult(float damage, boolean armorShattered, boolean resistedByArmor) {
    }

    public static SovereignDamageResult evaluateSovereignDamage(
            float rawDamage,
            boolean armorAlreadyBroken,
            boolean consecratedAttack
    ) {
        if (rawDamage <= 0.0F) {
            return new SovereignDamageResult(0.0F, false, false);
        }
        if (armorAlreadyBroken) {
            return new SovereignDamageResult(rawDamage * 1.55F, false, false);
        }
        if (consecratedAttack) {
            return new SovereignDamageResult(rawDamage * 1.30F, true, false);
        }
        return new SovereignDamageResult(Math.max(1.0F, rawDamage * 0.55F), false, true);
    }

    public static boolean canConsecrateRelic(int currentPiety, int requiredPiety) {
        return currentPiety >= requiredPiety && requiredPiety > 0;
    }

    public static int computeCrownShardDrops(boolean isAbyssalSovereign, int lootingLevel) {
        if (!isAbyssalSovereign) {
            return 0;
        }
        return 1 + Math.min(2, Math.max(0, lootingLevel > 0 ? 1 : 0));
    }

    public static boolean isConsecratedAttack(ServerPlayer attacker) {
        if (attacker == null) {
            return false;
        }
        if (attacker.hasEffect(EarthTheology.BLESSED)) {
            return true;
        }
        ItemStack main = attacker.getMainHandItem();
        ItemStack off = attacker.getOffhandItem();
        return isSacredWeaponOrRelic(main) || isSacredWeaponOrRelic(off);
    }

    private static boolean isSacredWeaponOrRelic(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof TheologyItems.HolyWaterItem
                || item instanceof TheologyItems.PilgrimStaffItem
                || item instanceof PantheonRelicItems.PantheonRelicItem
                || item instanceof SanctifiedSeaChaliceItem;
    }

    public static float applySovereignCombatRules(
            ServerLevel level,
            LivingEntity victim,
            ServerPlayer attacker,
            float incomingDamage
    ) {
        if (!victim.getPersistentData().getBooleanOr(TheologyPantheonRuntime.SOVEREIGN_TAG, false)) {
            return incomingDamage;
        }
        long now = level.getGameTime();
        long brokenUntil = victim.getPersistentData().getLongOr(TIDE_ARMOR_BROKEN_UNTIL, 0L);
        boolean armorBroken = now < brokenUntil;
        boolean consecrated = isConsecratedAttack(attacker);
        SovereignDamageResult result = evaluateSovereignDamage(incomingDamage, armorBroken, consecrated);
        if (result.armorShattered()) {
            victim.getPersistentData().putLong(TIDE_ARMOR_BROKEN_UNTIL, now + TIDE_ARMOR_BREAK_TICKS);
            victim.removeEffect(MobEffects.RESISTANCE);
            level.playSound(null, victim.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.9F, 1.35F);
            level.sendParticles(ParticleTypes.SPLASH, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 24, 0.6D, 0.6D, 0.6D, 0.15D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 14, 0.4D, 0.5D, 0.4D, 0.04D);
            if (attacker != null) {
                attacker.sendSystemMessage(Component.translatable("theology.earth_theology.boss.tide_armor_broken")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        } else if (result.resistedByArmor() && attacker != null && victim.tickCount % 20 < 4) {
            attacker.sendSystemMessage(Component.translatable("theology.earth_theology.boss.tide_armor_hint")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return result.damage();
    }

    /**
     * Downstream usable relic crafted from {@code earth_theology:abyssal_crown_shard}.
     */
    public static final class SanctifiedSeaChaliceItem extends Item {
        public SanctifiedSeaChaliceItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
                return InteractionResult.PASS;
            }
            if (sp.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }
            PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
            if (piety.value() < CHALICE_PIETY_COST) {
                sp.sendSystemMessage(Component.translatable("theology.earth_theology.chalice.need_piety", CHALICE_PIETY_COST)
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            piety.addPiety(-CHALICE_PIETY_COST);
            sp.setData(EarthTheology.PIETY.get(), piety);
            cleanseAndBless(sp);
            AABB aura = sp.getBoundingBox().inflate(8.0D);
            List<ServerPlayer> allies = sl.getEntitiesOfClass(ServerPlayer.class, aura, LivingEntity::isAlive);
            for (ServerPlayer ally : allies) {
                if (ally != sp) {
                    cleanseAndBless(ally);
                }
            }
            sp.getCooldowns().addCooldown(stack, 300);
            sl.playSound(null, sp.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.15F);
            sl.sendParticles(ParticleTypes.NAUTILUS, sp.getX(), sp.getY() + 1.2D, sp.getZ(), 20, 0.8D, 0.6D, 0.8D, 0.08D);
            sp.sendSystemMessage(Component.translatable("theology.earth_theology.chalice.activated")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.SUCCESS;
        }

        private static void cleanseAndBless(ServerPlayer target) {
            target.removeEffect(MobEffects.POISON);
            target.removeEffect(MobEffects.WITHER);
            target.removeEffect(MobEffects.WEAKNESS);
            target.removeEffect(MobEffects.MINING_FATIGUE);
            target.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 600, 0, false, true, true));
            target.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 400, 0, false, true, true));
        }
    }
}
