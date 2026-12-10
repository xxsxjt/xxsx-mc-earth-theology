package com.xxsx.earth.theology;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Stage 9 physical 6-Pantheon ritual altars for Earth: Theology v0.6.0.
 * All 7 sacred relics are consecrated via offering + Piety rituals rather than wooden 3x3 crafting tables.
 */
public final class TheologyPantheonBlocks {

    public static final int PULSE_PIETY_COST = 5;

    private TheologyPantheonBlocks() {}

    private static boolean tryConsecrate(ServerLevel sl, ServerPlayer sp, BlockPos pos,
                                         ItemStack offering, int pietyCost, Item relic, String msgKey) {
        PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
        if (!AbyssalBossLoop.canConsecrateRelic(piety.value(), pietyCost)) {
            sp.sendOverlayMessage(Component.translatable("message.earth_theology.consecrate_need_piety", pietyCost, piety.value())
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        piety.addPiety(-pietyCost);
        sp.setData(EarthTheology.PIETY.get(), piety);
        if (!sp.getAbilities().instabuild) {
            offering.shrink(1);
        }
        ItemStack out = new ItemStack(relic, 1);
        if (!sp.getInventory().add(out)) {
            sp.drop(out, false);
        }
        sl.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.9F, 1.1F);
        TheologyBlocks.emitSacredParticles(sl, pos, 22, 16, 18);
        sp.sendOverlayMessage(Component.translatable(msgKey, pietyCost).withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static final class CovenantObeliskBlock extends Block {
        private static final VoxelShape PANTHEON_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return PANTHEON_SHAPE; }
        public CovenantObeliskBlock(Properties props) { super(props); }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.BOOK)) {
                tryConsecrate(sl, sp, pos, stack, 35, EarthTheology.GENESIS_TABLET.get(), "message.earth_theology.consecrated_genesis_tablet");
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.SOUL_LANTERN)) {
                tryConsecrate(sl, sp, pos, stack, 35, EarthTheology.FOG_LANTERN.get(), "message.earth_theology.consecrated_fog_lantern");
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.BLAZE_ROD)) {
                tryConsecrate(sl, sp, pos, stack, 40, EarthTheology.CRUCIBLE_BRAND.get(), "message.earth_theology.consecrated_crucible_brand");
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.ENDER_PEARL)) {
                tryConsecrate(sl, sp, pos, stack, 45, EarthTheology.END_POEM_CODEX.get(), "message.earth_theology.consecrated_end_poem_codex");
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            TheologyPantheonCatalog.registerDefaults();
            CovenantAttachment cov = sp.getData(EarthTheology.COVENANT.get());
            if (sp.isShiftKeyDown()) {
                TheologyPantheonRuntime.onEcumenicalReconciliationSucceeded(sp);
                sp.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 800, 0, false, true, true));
                sl.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.15F);
                TheologyBlocks.emitSacredParticles(sl, pos, 18, 12, 16);
                sp.sendOverlayMessage(Component.translatable("message.earth_theology.obelisk_reconciled")
                        .withStyle(ChatFormatting.AQUA));
                return InteractionResult.SUCCESS;
            }
            List<TheologyPantheonCatalog.PantheonProfile> list = new ArrayList<>(TheologyPantheonCatalog.all());
            int curIdx = 0;
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).id().equals(cov.activePantheonId())) {
                    curIdx = i;
                    break;
                }
            }
            TheologyPantheonCatalog.PantheonProfile next = list.get((curIdx + 1) % list.size());
            boolean reconciled = cov.isReconciledWith(next.id());
            TheologyPantheonCatalog.CovenantSwitchEvaluation eval =
                    TheologyPantheonCatalog.evaluateSwitch(cov.activePantheonId(), next.id(), reconciled);
            cov.setActivePantheonId(next.id());
            cov.adjustTension(eval.tensionDelta());
            sp.setData(EarthTheology.COVENANT.get(), cov);
            if (eval.pietyDelta() > 0) {
                PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
                piety.addPiety(eval.pietyDelta());
                sp.setData(EarthTheology.PIETY.get(), piety);
            }
            sl.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.85F, 1.2F);
            TheologyBlocks.emitSacredParticles(sl, pos, 14, 10, 12);
            sp.sendOverlayMessage(Component.translatable(
                    "message.earth_theology.obelisk_sworn",
                    Component.translatable(next.nameLangKey()),
                    cov.doctrinalTension()
            ).withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class AbyssalTideBrazierBlock extends Block {
        private static final VoxelShape PANTHEON_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 14.0D, 14.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return PANTHEON_SHAPE; }
        public AbyssalTideBrazierBlock(Properties props) { super(props); }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            if (stack.is(EarthTheology.ABYSSAL_CROWN_SHARD.get())) {
                if (sp.isShiftKeyDown()) {
                    tryConsecrate(sl, sp, pos, stack, 50, EarthTheology.ABYSSAL_TRIDENT_CREST.get(), "message.earth_theology.consecrated_trident_crest");
                } else {
                    tryConsecrate(sl, sp, pos, stack, 40, EarthTheology.SANCTIFIED_SEA_CHALICE.get(), "message.earth_theology.consecrated_sea_chalice");
                }
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.HEART_OF_THE_SEA) || stack.is(Items.NAUTILUS_SHELL) || stack.is(Items.TRIDENT)) {
                boolean summoned = TheologyPantheonRuntime.summonAbyssalSovereignAt(sl, sp, pos, stack);
                if (summoned) {
                    sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 24, 0.6, 0.4, 0.6, 0.12);
                    sl.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 0.9F, 0.95F);
                    sp.sendOverlayMessage(Component.translatable("message.earth_theology.brazier_trial_summoned")
                            .withStyle(ChatFormatting.DARK_AQUA));
                } else {
                    sp.sendOverlayMessage(Component.translatable("message.earth_theology.brazier_needs_water_or_ready")
                            .withStyle(ChatFormatting.YELLOW));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
            if (!AbyssalBossLoop.canConsecrateRelic(piety.value(), PULSE_PIETY_COST)) {
                sp.sendOverlayMessage(Component.translatable("message.earth_theology.consecrate_need_piety", PULSE_PIETY_COST, piety.value())
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.CONSUME;
            }
            piety.addPiety(-PULSE_PIETY_COST);
            sp.setData(EarthTheology.PIETY.get(), piety);
            sp.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 600, 0, false, true, true));
            sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0, false, true, true));
            sl.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.15F);
            sl.sendParticles(ParticleTypes.NAUTILUS, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 16, 0.4, 0.3, 0.4, 0.05);
            sp.sendOverlayMessage(Component.translatable("message.earth_theology.brazier_oceanic_blessing")
                    .withStyle(ChatFormatting.AQUA));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class HeresyRiftAnchorBlock extends Block {
        private static final VoxelShape PANTHEON_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 15.0D, 14.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return PANTHEON_SHAPE; }
        public HeresyRiftAnchorBlock(Properties props) { super(props); }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.AMETHYST_SHARD)) {
                tryConsecrate(sl, sp, pos, stack, 40, EarthTheology.RIFT_PRISM.get(), "message.earth_theology.consecrated_rift_prism");
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.CRYING_OBSIDIAN) || stack.is(Items.ENDER_EYE) || stack.is(Items.NETHER_STAR)) {
                int bonus = stack.is(Items.NETHER_STAR) ? 12 : 4;
                if (!sp.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                CovenantAttachment cov = sp.getData(EarthTheology.COVENANT.get());
                cov.setActivePantheonId(TheologyPantheonCatalog.GLITCH_HERESY);
                cov.adjustTension(4);
                sp.setData(EarthTheology.COVENANT.get(), cov);
                PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
                piety.addPiety(bonus);
                sp.setData(EarthTheology.PIETY.get(), piety);
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0, false, true, true));
                sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 0, false, true, true));
                sl.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.9F, 1.1F);
                sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 28, 0.5, 0.5, 0.5, 0.15);
                sp.sendOverlayMessage(Component.translatable("message.earth_theology.rift_anchor_channeled", bonus)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.SUCCESS;
            }
            PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
            if (!AbyssalBossLoop.canConsecrateRelic(piety.value(), PULSE_PIETY_COST)) {
                sp.sendOverlayMessage(Component.translatable("message.earth_theology.consecrate_need_piety", PULSE_PIETY_COST, piety.value())
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.CONSUME;
            }
            piety.addPiety(-PULSE_PIETY_COST);
            sp.setData(EarthTheology.PIETY.get(), piety);
            List<LivingEntity> hostiles = sl.getEntitiesOfClass(
                    LivingEntity.class, new AABB(pos).inflate(8.0D), e -> e.isAlive() && e instanceof Enemy);
            int affected = 0;
            for (LivingEntity hostile : hostiles) {
                hostile.hurtServer(sl, sl.damageSources().magic(), 5.0F);
                hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                affected++;
            }
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.9F, 0.8F);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 18, 0.5, 0.4, 0.5, 0.08);
            sp.sendOverlayMessage(Component.translatable("message.earth_theology.rift_anchor_pulse", affected)
                    .withStyle(ChatFormatting.DARK_PURPLE));
            return InteractionResult.SUCCESS;
        }
    }
}
