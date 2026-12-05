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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Six craftable Pantheon Relics for Earth: Theology v0.4.0, one per MC-native pantheon,
 * each granting an active right-click miracle invocation with cooldown & visual/audio feedback.
 */
public final class PantheonRelicItems {
    private PantheonRelicItems() {}

    public enum PantheonRelicKind {
        GENESIS_TABLET(TheologyPantheonCatalog.CREATION_ORDER, 240, "genesis_tablet"),
        FOG_LANTERN(TheologyPantheonCatalog.LIMINAL_FOLKLORE, 200, "fog_lantern"),
        RIFT_PRISM(TheologyPantheonCatalog.GLITCH_HERESY, 240, "rift_prism"),
        ABYSSAL_TRIDENT_CREST(TheologyPantheonCatalog.ABYSSAL_TIDE, 240, "abyssal_trident_crest"),
        CRUCIBLE_BRAND(TheologyPantheonCatalog.INFERNAL_CRUCIBLE, 240, "crucible_brand"),
        END_POEM_CODEX(TheologyPantheonCatalog.END_DREAM, 300, "end_poem_codex");

        public final String pantheonId;
        public final int cooldownTicks;
        public final String key;

        PantheonRelicKind(String pantheonId, int cooldownTicks, String key) {
            this.pantheonId = pantheonId;
            this.cooldownTicks = cooldownTicks;
            this.key = key;
        }
    }

    public static final class PantheonRelicItem extends Item {
        private final PantheonRelicKind kind;

        public PantheonRelicItem(PantheonRelicKind kind, Properties props) {
            super(props);
            this.kind = kind;
        }

        public PantheonRelicKind kind() {
            return kind;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            if (sp.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.PASS;
            }

            switch (kind) {
                case GENESIS_TABLET -> {
                    sp.removeEffect(MobEffects.POISON);
                    sp.removeEffect(MobEffects.WITHER);
                    sp.removeEffect(MobEffects.WEAKNESS);
                    sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                    sp.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 600, 0));
                    sl.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.55F, 1.25F);
                    sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.1, sp.getZ(), 24, 0.6, 0.5, 0.6, 0.08);
                }
                case FOG_LANTERN -> {
                    sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 0));
                    List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(24.0D),
                            e -> e.isAlive() && e instanceof Enemy);
                    for (LivingEntity foe : foes) {
                        foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                    }
                    sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 0.85F);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.1, sp.getZ(), 20, 0.7, 0.5, 0.7, 0.04);
                }
                case RIFT_PRISM -> {
                    sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 240, 1));
                    List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(7.0D),
                            e -> e.isAlive() && e instanceof Enemy);
                    for (LivingEntity foe : foes) {
                        foe.hurtServer(sl, sl.damageSources().magic(), 7.0F);
                        Vec3 push = foe.position().subtract(sp.position()).normalize().scale(0.9D);
                        foe.push(push.x, 0.35D, push.z);
                    }
                    sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85F, 0.75F);
                    sl.sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 32, 0.8, 0.5, 0.8, 0.2);
                }
                case ABYSSAL_TRIDENT_CREST -> {
                    sp.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 800, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 600, 0));
                    List<LivingEntity> undead = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(8.0D),
                            e -> e.isAlive() && TheologyTags.isUndead(e));
                    for (LivingEntity u : undead) {
                        u.hurtServer(sl, sl.damageSources().magic(), 6.0F);
                    }
                    sl.playSound(null, sp.blockPosition(), SoundEvents.CONDUIT_ATTACK_TARGET, SoundSource.PLAYERS, 0.9F, 1.1F);
                    sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 28, 0.8, 0.4, 0.8, 0.12);
                }
                case CRUCIBLE_BRAND -> {
                    sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 300, 1));
                    List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(6.0D),
                            e -> e.isAlive() && e instanceof Enemy);
                    for (LivingEntity foe : foes) {
                        foe.igniteForTicks(140);
                        foe.hurtServer(sl, sl.damageSources().onFire(), 5.0F);
                    }
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 0.9F);
                    sl.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 26, 0.7, 0.4, 0.7, 0.08);
                }
                case END_POEM_CODEX -> {
                    sp.heal(4.0F);
                    sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
                    sp.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 800, 0));
                    PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
                    piety.addPiety(2);
                    sp.setData(EarthTheology.PIETY.get(), piety);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75F, 1.3F);
                    sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 32, 0.7, 0.6, 0.7, 0.25);
                }
            }

            sp.getCooldowns().addCooldown(stack, kind.cooldownTicks);
            sp.sendOverlayMessage(Component.translatable("message.earth_theology.relic_invoked." + kind.key)
                    .withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
    }
}
