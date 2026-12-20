package com.xxsx.earth.theology;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mojang.serialization.MapCodec;
import com.xxsx.earth.lore.api.Grade;
import com.xxsx.earth.lore.api.LoreApi;
import com.xxsx.earth.lore.api.StudyResult;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * All 9 blocks for Earth: Theology (18 册 §4–§9).
 */
public final class TheologyBlocks {
    private TheologyBlocks() {
    }

    public static Component failMsg(String code) {
        return Component.translatable("theology.earth_theology.fail." + code).withStyle(ChatFormatting.RED);
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return ShrineAltarBlock.isWaterBottle(stack);
    }

    /** Subtle tactile audio + smoke cue replacing spammy failure overlay popups (v0.9.5). */
    public static void playRejectCue(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.45F, 0.72F);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D, 3, 0.15D, 0.1D, 0.15D, 0.01D);
    }

    public static void emitSacredParticles(ServerLevel level, BlockPos pos, int endRodCount, int waxOnCount, int glowCount) {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.65D;
        double cz = pos.getZ() + 0.5D;
        if (endRodCount > 0) {
            level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, endRodCount, 0.35D, 0.35D, 0.35D, 0.03D);
        }
        if (waxOnCount > 0) {
            level.sendParticles(ParticleTypes.WAX_ON, cx, cy, cz, waxOnCount, 0.40D, 0.30D, 0.40D, 0.02D);
        }
        if (glowCount > 0) {
            level.sendParticles(ParticleTypes.GLOW, cx, cy, cz, glowCount, 0.35D, 0.35D, 0.35D, 0.02D);
        }
    }

    /** T-002 shrine_altar. */
    public static final class ShrineAltarBlock extends Block implements EntityBlock {
        private static final VoxelShape SHRINE_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 15.0D, 15.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHRINE_SHAPE; }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p, Direction d) { return l.getBlockEntity(p) instanceof TheologyBlockEntities.ShrineAltarBlockEntity ? 15 : 0; }
        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 1.05, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.025, 0);
            }
        }
        public ShrineAltarBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.ShrineAltarBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthTheology.SHRINE_ALTAR_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> TheologyBlockEntities.ShrineAltarBlockEntity.serverTick(
                    lvl, pos, st, (TheologyBlockEntities.ShrineAltarBlockEntity) be);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level instanceof ServerLevel serverLevel) {
                var owner = placer instanceof Player p ? p.getUUID() : null;
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ShrineAltarBlockEntity altarBe) {
                    altarBe.setOwnerUuid(owner);
                }
                boolean registered = SanctumFieldSavedData.get(serverLevel).tryRegisterAltar(serverLevel, pos, owner);
                if (!registered && placer instanceof ServerPlayer sp) {
                    playRejectCue(serverLevel, pos);
                }
            }
        }

        @Override
        public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack toolStack, boolean willHarvest, FluidState fluid) {
            if (level instanceof ServerLevel serverLevel) {
                SanctumFieldSavedData.get(serverLevel).removeAltar(pos);
            }
            return super.onDestroyedByPlayer(state, level, pos, player, toolStack, willHarvest, fluid);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthTheology.PILGRIM_STAFF.get())) {
                if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                    return InteractionResult.SUCCESS;
                }
                return TheologyItems.PilgrimStaffItem.handleAltarInteraction(serverLevel, pos, serverPlayer, hand, stack);
            }
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            if (!(level.getBlockEntity(pos) instanceof TheologyBlockEntities.ShrineAltarBlockEntity altarBe)) {
                return InteractionResult.PASS;
            }
            SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
            Optional<SanctumFieldSavedData.AltarRecord> recordOpt = field.getAltar(pos);
            if (recordOpt.isEmpty() && field.nearestAltar(pos, TheologyMath.ALTAR_REACH).isEmpty()) {
                if (field.tryRegisterAltar(serverLevel, pos, altarBe.ownerUuid() != null ? altarBe.ownerUuid() : serverPlayer.getUUID())) {
                    recordOpt = field.getAltar(pos);
                }
            }

            if (player.isShiftKeyDown() && stack.is(EarthTheology.INCENSE.get())) {
                return performBlessing(serverLevel, pos, serverPlayer, hand, stack, altarBe, field, recordOpt);
            }
            if (stack.is(EarthTheology.INCENSE.get()) && altarBe.tryDirectFeed(stack, serverPlayer.getAbilities().instabuild)) {
                serverPlayer.swing(hand, true);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.2F);
                emitSacredParticles(serverLevel, pos, 4, 2, 4);
                return InteractionResult.SUCCESS;
            }
            if (isWaterBottle(stack)) {
                return makeHolyWater(serverLevel, pos, serverPlayer, hand, stack, altarBe, field, recordOpt);
            }
            if (stack.is(EarthTheology.HOLY_WATER.get())) {
                return performExorcism(serverLevel, pos, serverPlayer, hand, stack, altarBe, field, recordOpt);
            }
            if (stack.is(Items.BREAD)) {
                return performCommunion(serverLevel, pos, serverPlayer, hand, stack, field, recordOpt);
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                    long now = sl.getGameTime();
                    long until = sp.getPersistentData().getLongOr("earth_theology_sanctuary_cd", 0L);
                    if (now < until) {
                        playRejectCue(sl, pos);
                        return InteractionResult.SUCCESS;
                    }
                    int sanctum = SanctumFieldSavedData.get(sl).getSanctumAt(sl, pos);
                    if (sanctum < 12) {
                        playRejectCue(sl, pos);
                        return InteractionResult.SUCCESS;
                    }
                    PietyAttachment piety = sp.getData(EarthTheology.PIETY.get());
                    if (piety.value() < 15) {
                        playRejectCue(sl, pos);
                        return InteractionResult.SUCCESS;
                    }
                    piety.addPiety(-15);
                    sp.setData(EarthTheology.PIETY.get(), piety);
                    sp.getPersistentData().putLong("earth_theology_sanctuary_cd", now + 600L);
                    float healAmt = Math.min(10.0F, 4.0F + sanctum / 10.0F);
                    int wardTicks = Math.min(480, 160 + sanctum * 5);
                    float smiteDmg = Math.min(14.0F, 6.0F + sanctum / 6.0F);
                    sp.heal(healAmt);
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.min(240, 120 + sanctum * 2), 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, wardTicks, 0));
                    int banished = 0;
                    for (LivingEntity mob : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(12.0D))) {
                        if (mob.is(EntityTypeTags.UNDEAD)) {
                            mob.hurtServer(sl, level.damageSources().magic(), smiteDmg);
                            mob.igniteForSeconds(5);
                            sl.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1.0D, mob.getZ(), 10, 0.3D, 0.5D, 0.3D, 0.05D);
                            banished++;
                        }
                    }
                    sl.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.15F);
                    sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 24, 0.9D, 0.5D, 0.9D, 0.04D);
                    sp.sendOverlayMessage(Component.translatable("message.earth_theology.sanctuary_blessing", banished, piety.value()));
                }
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
                Optional<SanctumFieldSavedData.AltarRecord> recordOpt = field.getAltar(pos);
                if (recordOpt.isEmpty() && field.nearestAltar(pos, TheologyMath.ALTAR_REACH).isEmpty()) {
                    if (field.tryRegisterAltar(serverLevel, pos, serverPlayer.getUUID())) {
                        recordOpt = field.getAltar(pos);
                    }
                }
                if (recordOpt.isEmpty()) {
                    playRejectCue(serverLevel, pos);
                    if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ShrineAltarBlockEntity altarBe) {
                        serverPlayer.openMenu(altarBe);
                    }
                    return InteractionResult.SUCCESS;
                }
                SanctumFieldSavedData.AltarRecord record = recordOpt.get();
                if (record.ownerUuid() == null) {
                    record.setOwnerUuid(serverPlayer.getUUID());
                }
                SanctumFieldSavedData.ScanBreakdown scan = field.rescanAltar(serverLevel, record);
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ShrineAltarBlockEntity altarBe) {
                    if (altarBe.ownerUuid() == null) {
                        altarBe.setOwnerUuid(serverPlayer.getUUID());
                    }
                    altarBe.refreshTelemetryForPlayer(serverLevel, serverPlayer, scan);
                    serverPlayer.openMenu(altarBe);
                }
                serverPlayer.swing(InteractionHand.MAIN_HAND, true);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.1F);
                emitSacredParticles(serverLevel, pos, 4, 2, 4);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        }

    public static boolean isWaterBottle(ItemStack stack) {
            if (!stack.is(Items.POTION)) {
                return false;
            }
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            return contents != null && contents.is(Potions.WATER);
        }

        private static InteractionResult makeHolyWater(
                ServerLevel level,
                BlockPos pos,
                ServerPlayer player,
                InteractionHand hand,
                ItemStack bottleStack,
                TheologyBlockEntities.ShrineAltarBlockEntity altarBe,
                SanctumFieldSavedData field,
                Optional<SanctumFieldSavedData.AltarRecord> recordOpt
        ) {
            if (altarBe.waterCooldown() > 0) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            int sanctum = recordOpt.map(r -> field.rescanAltar(level, r).total()).orElse(0);
            if (sanctum < 10) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            boolean knowsHolyWater = LoreApi.knows(player, TheologyLoreIntegration.NODE_HOLY_WATER);
            boolean knowsMastery = LoreApi.knows(player, TheologyLoreIntegration.NODE_MASTERY);
            Grade grade = TheologyMath.resolveHolyWaterGrade(sanctum, knowsHolyWater, knowsMastery);
            ItemStack holyWater = TheologyItems.HolyWaterItem.create(grade, sanctum);
            altarBe.setWaterCooldown(100);
            if (!player.getAbilities().instabuild) {
                bottleStack.shrink(1);
            }
            if (bottleStack.isEmpty()) {
                player.setItemInHand(hand, holyWater);
            } else if (!player.getInventory().add(holyWater)) {
                player.drop(holyWater, false);
            }
            player.swing(hand, true);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.1F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
            level.playSound(null, pos, EarthTheology.SOUND_ALTAR_BLESS.get(), SoundSource.BLOCKS, 0.6F, 1.15F);
            emitSacredParticles(level, pos, 8, 6, 8);
            return InteractionResult.SUCCESS;
        }

        private static InteractionResult performBlessing(
                ServerLevel level,
                BlockPos pos,
                ServerPlayer player,
                InteractionHand hand,
                ItemStack incenseStack,
                TheologyBlockEntities.ShrineAltarBlockEntity altarBe,
                SanctumFieldSavedData field,
                Optional<SanctumFieldSavedData.AltarRecord> recordOpt
        ) {
            if (!LoreApi.knows(player, TheologyLoreIntegration.NODE_BLESSINGS)) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            if (altarBe.blessCooldown() > 0) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            int sanctum = recordOpt.map(r -> field.rescanAltar(level, r).total()).orElse(0);
            if (sanctum < 20) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            if (incenseStack.isEmpty() || !incenseStack.is(EarthTheology.INCENSE.get())) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                incenseStack.shrink(1);
            }
            altarBe.setBlessCooldown(1200);
            int piety = player.getData(EarthTheology.PIETY.get()).value();
            boolean feast = TheologyMath.isFeastDay(level.getDefaultClockTime());
            boolean vestment = player.getItemBySlot(EquipmentSlot.CHEST).is(EarthTheology.VESTMENT.get());
            int duration = TheologyMath.computeBlessDurationTicks(piety, feast, vestment);
            AABB box = new AABB(pos).inflate(TheologyMath.ALTAR_REACH);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e instanceof Player || e instanceof Villager)) {
                if (target.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D) {
                    target.addEffect(new MobEffectInstance(EarthTheology.BLESSED, duration, 0, false, true, true));
                    emitSacredParticles(level, target.blockPosition(), 6, 4, 4);
                }
            }
            player.swing(hand, true);
            level.playSound(null, pos, EarthTheology.SOUND_ALTAR_BLESS.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6F, 1.2F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.1F);
            emitSacredParticles(level, pos, 14, 10, 12);
            return InteractionResult.SUCCESS;
        }

        private static InteractionResult performExorcism(
                ServerLevel level,
                BlockPos pos,
                ServerPlayer player,
                InteractionHand hand,
                ItemStack holyWaterStack,
                TheologyBlockEntities.ShrineAltarBlockEntity altarBe,
                SanctumFieldSavedData field,
                Optional<SanctumFieldSavedData.AltarRecord> recordOpt
        ) {
            if (!LoreApi.knows(player, TheologyLoreIntegration.NODE_EXORCISM)) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            if (altarBe.exorcismCooldown() > 0) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            boolean hasLitCenser = false;
            for (int dx = -8; dx <= 8 && !hasLitCenser; dx++) {
                for (int dy = -4; dy <= 4 && !hasLitCenser; dy++) {
                    for (int dz = -8; dz <= 8 && !hasLitCenser; dz++) {
                        BlockPos p = pos.offset(dx, dy, dz);
                        if (p.distSqr(pos) <= 64.0D && level.isLoaded(p)) {
                            BlockState st = level.getBlockState(p);
                            if (st.is(EarthTheology.CENSER.get()) && st.getValue(CenserBlock.LIT)) {
                                hasLitCenser = true;
                            }
                        }
                    }
                }
            }
            if (!hasLitCenser) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            SanctityComponent sanctity = holyWaterStack.getOrDefault(EarthTheology.SANCTITY.get(), SanctityComponent.DEFAULT);
            float damage = TheologyMath.computeExorcismDamage(sanctity.grade());
            if (!player.getAbilities().instabuild) {
                holyWaterStack.shrink(1);
            }
            altarBe.setExorcismCooldown(6000);
            field.clearDesecrationAtAltar(level, pos);
            AABB box = new AABB(pos).inflate(16.0D);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (entity.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 256.0D) {
                    continue;
                }
                if (TheologyTags.isUndead(entity)) {
                    entity.hurtServer(level, level.damageSources().magic(), damage);
                    entity.igniteForTicks(100);
                    emitSacredParticles(level, entity.blockPosition(), 8, 4, 6);
                } else if (entity instanceof Player targetPlayer) {
                    targetPlayer.removeEffect(MobEffects.WITHER);
                    targetPlayer.removeEffect(MobEffects.DARKNESS);
                    targetPlayer.removeEffect(MobEffects.BLINDNESS);
                }
            }
            player.swing(hand, true);
            level.playSound(null, pos, EarthTheology.SOUND_ALTAR_EXORCISE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.9F, 0.9F);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.15F);
            emitSacredParticles(level, pos, 20, 12, 16);
            return InteractionResult.SUCCESS;
        }

        private static InteractionResult performCommunion(
                ServerLevel level,
                BlockPos pos,
                ServerPlayer player,
                InteractionHand hand,
                ItemStack breadStack,
                SanctumFieldSavedData field,
                Optional<SanctumFieldSavedData.AltarRecord> recordOpt
        ) {
            int sanctum = recordOpt.map(r -> field.rescanAltar(level, r).total()).orElse(0);
            if (sanctum < 10) {
                playRejectCue(level, pos);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                breadStack.shrink(1);
            }
            player.getFoodData().eat(6, 0.7F);
            player.heal(3.0F);
            player.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 600, 0, false, true, true));
            player.addEffect(new MobEffectInstance(EarthTheology.BLESSED, 400, 0, false, true, true));
            TheologyItems.treatEarthHumanInjuries(player, 0.25D, 1.5D, 15.0D, 8.0D);
            player.swing(hand, true);
            player.sendOverlayMessage(Component.translatable("theology.earth_theology.altar.communion").withStyle(ChatFormatting.GOLD));
            level.playSound(null, pos, EarthTheology.SOUND_ALTAR_BLESS.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
            emitSacredParticles(level, pos, 8, 6, 6);
            return InteractionResult.SUCCESS;
        }
    }

    /** T-003 prayer_candle. */
    public static final class PrayerCandleBlock extends Block {
        private static final VoxelShape CANDLE_SHAPE = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 10.0D, 11.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return CANDLE_SHAPE; }
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public PrayerCandleBlock(Properties properties) {
            super(properties.lightLevel(state -> state.getValue(LIT) ? 12 : 0));
            this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!state.getValue(LIT) && (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE))) {
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                    SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
                    if (stack.is(Items.FIRE_CHARGE) && !player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    serverLevel.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.8F, 1.1F);
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.3F);
                    emitSacredParticles(serverLevel, pos, 4, 3, 4);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (state.getValue(LIT)) {
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
                    SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
                    serverLevel.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!state.getValue(LIT)) {
                return;
            }
            double x = pos.getX() + 0.5D;
            double y = pos.getY() + 0.65D;
            double z = pos.getZ() + 0.5D;
            level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0D, 0.0D, 0.0D);
            if (random.nextInt(5) == 0) {
                level.addParticle(ParticleTypes.END_ROD, x + (random.nextDouble() - 0.5D) * 0.2D, y + 0.1D, z + (random.nextDouble() - 0.5D) * 0.2D, 0.0D, 0.01D, 0.0D);
            }
        }
    }

    /** T-004 scripture_lectern. */
    public static final class ScriptureLecternBlock extends Block implements EntityBlock {
        private static final VoxelShape LECTERN_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 15.0D, 15.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return LECTERN_SHAPE; }
        public static final BooleanProperty HAS_SCROLL = BooleanProperty.create("has_scroll");

        public ScriptureLecternBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(HAS_SCROLL, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HAS_SCROLL);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.ScriptureLecternBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthTheology.SCRIPTURE_SCROLL.get())) {
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ScriptureLecternBlockEntity be && be.scroll().isEmpty()) {
                    if (level instanceof ServerLevel serverLevel) {
                        be.setScroll(stack.split(1));
                        serverLevel.playSound(null, pos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 0.9F, 1.0F);
                        serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.2F);
                        emitSacredParticles(serverLevel, pos, 6, 4, 6);
                    }
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level.getBlockEntity(pos) instanceof TheologyBlockEntities.ScriptureLecternBlockEntity be)) {
                return InteractionResult.PASS;
            }
            ItemStack scroll = be.scroll();
            if (scroll.isEmpty()) {
                return InteractionResult.PASS;
            }
            if (player.isShiftKeyDown()) {
                if (level instanceof ServerLevel serverLevel) {
                    ItemStack taken = scroll.copy();
                    be.setScroll(ItemStack.EMPTY);
                    if (!player.getInventory().add(taken)) {
                        player.drop(taken, false);
                    }
                    serverLevel.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 0.9F);
                    emitSacredParticles(serverLevel, pos, 3, 1, 3);
                }
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                StudyResult result = LoreApi.beginStudy(serverPlayer, scroll);
                if (!result.started()) {
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.FAIL;
                }
                serverPlayer.swing(InteractionHand.MAIN_HAND, true);
                serverLevel.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 1.05F);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.15F);
                emitSacredParticles(serverLevel, pos, 5, 3, 6);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return state.getValue(HAS_SCROLL) ? 15 : 0;
        }
    }

    /** T-005 offering_tray. */
    public static final class OfferingTrayBlock extends Block implements EntityBlock {
        private static final VoxelShape TRAY_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 5.0D, 14.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return TRAY_SHAPE; }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p, Direction d) { return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(p)); }
        public OfferingTrayBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.OfferingTrayBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthTheology.OFFERING_TRAY_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> TheologyBlockEntities.OfferingTrayBlockEntity.serverTick(
                    lvl, pos, st, (TheologyBlockEntities.OfferingTrayBlockEntity) be);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level instanceof ServerLevel serverLevel) {
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.OfferingTrayBlockEntity trayBe && placer instanceof Player p) {
                    trayBe.setOwnerUuid(p.getUUID());
                }
                if (SanctumFieldSavedData.get(serverLevel).nearestAltar(pos, 4).isEmpty()) {
                    playRejectCue(serverLevel, pos);
                }
            }
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.isEmpty()) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            if (!(level.getBlockEntity(pos) instanceof TheologyBlockEntities.OfferingTrayBlockEntity trayBe)) {
                return InteractionResult.PASS;
            }
            if (!TheologyTags.isOffering(stack)) {
                if (level instanceof ServerLevel sl) playRejectCue(sl, pos);
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel serverLevel) {
                if (!trayBe.insertStack(stack)) {
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.FAIL;
                }
                if (trayBe.ownerUuid() == null) {
                    trayBe.setOwnerUuid(player.getUUID());
                }
                player.swing(hand, true);
                serverLevel.playSound(null, pos, EarthTheology.SOUND_ALTAR_OFFER.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.15F);
                emitSacredParticles(serverLevel, pos, 6, 6, 4);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TheologyBlockEntities.OfferingTrayBlockEntity trayBe) {
                if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
                    int gained = trayBe.settleImmediate(serverLevel, sp);
                    if (gained >= 0) {
                        sp.sendOverlayMessage(Component.translatable("theology.earth_theology.offering.settled", gained).withStyle(ChatFormatting.GOLD));
                        sp.swing(InteractionHand.MAIN_HAND, true);
                        return InteractionResult.SUCCESS;
                    }
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.CONSUME;
                }
                ItemStack taken = trayBe.removeLastStack();
                if (!taken.isEmpty()) {
                    if (!player.getInventory().add(taken)) {
                        player.drop(taken, false);
                    }
                    player.swing(InteractionHand.MAIN_HAND, true);
                    serverLevel.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7F, 1.0F);
                    emitSacredParticles(serverLevel, pos, 2, 0, 3);
                    return InteractionResult.SUCCESS;
                }
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
    }

    /** T-007 censer. */
    public static final class CenserBlock extends Block implements EntityBlock {
        private static final VoxelShape CENSER_SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 12.0D, 12.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return CENSER_SHAPE; }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p, Direction d) { return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(p)); }
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public CenserBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.CenserBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthTheology.CENSER_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> TheologyBlockEntities.CenserBlockEntity.serverTick(
                    lvl, pos, st, (TheologyBlockEntities.CenserBlockEntity) be);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthTheology.INCENSE.get())) {
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.CenserBlockEntity be) {
                    if (level instanceof ServerLevel serverLevel) {
                        ItemStack cur = be.incenseStack();
                        int room = 16 - cur.getCount();
                        if (room > 0) {
                            int move = Math.min(room, stack.getCount());
                            if (cur.isEmpty()) {
                                be.setIncenseStack(stack.split(move));
                            } else {
                                cur.grow(move);
                                stack.shrink(move);
                                be.setChanged();
                            }
                            player.swing(hand, true);
                            serverLevel.playSound(null, pos, EarthTheology.SOUND_CENSER_BURN.get(), SoundSource.BLOCKS, 0.85F, 1.05F);
                            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.1F);
                            emitSacredParticles(serverLevel, pos, 6, 6, 6);
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TheologyBlockEntities.CenserBlockEntity be) {
                if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
                    if (be.burnTicks() > 0) {
                        AABB aura = new AABB(pos).inflate(8.0D);
                        for (LivingEntity ally : serverLevel.getEntitiesOfClass(LivingEntity.class, aura, e -> e instanceof Player || e instanceof Villager)) {
                            ally.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 300, 0, false, true, true));
                        }
                        int secs = Math.max(1, (be.burnTicks() + 19) / 20);
                        sp.sendOverlayMessage(Component.translatable("theology.earth_theology.censer.pulse", secs).withStyle(ChatFormatting.GOLD));
                        serverLevel.playSound(null, pos, EarthTheology.SOUND_CENSER_BURN.get(), SoundSource.BLOCKS, 0.85F, 1.15F);
                        emitSacredParticles(serverLevel, pos, 8, 6, 8);
                        sp.swing(InteractionHand.MAIN_HAND, true);
                        return InteractionResult.SUCCESS;
                    }
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.CONSUME;
                }
                ItemStack cur = be.incenseStack();
                if (!cur.isEmpty()) {
                    ItemStack taken = cur.copy();
                    be.setIncenseStack(ItemStack.EMPTY);
                    if (!player.getInventory().add(taken)) {
                        player.drop(taken, false);
                    }
                    player.swing(InteractionHand.MAIN_HAND, true);
                    serverLevel.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
                    emitSacredParticles(serverLevel, pos, 2, 1, 2);
                    return InteractionResult.SUCCESS;
                }
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
    }

    /** T-008 pew. */
    public static final class PewBlock extends HorizontalDirectionalBlock {
        private static final VoxelShape PEW_SHAPE = Block.box(0.0D, 0.0D, 1.0D, 16.0D, 11.0D, 15.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return PEW_SHAPE; }
        public static final MapCodec<PewBlock> CODEC = simpleCodec(PewBlock::new);
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

        public PewBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level instanceof ServerLevel serverLevel) {
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel) {
                List<PewSeatEntity> existing = serverLevel.getEntitiesOfClass(PewSeatEntity.class, new AABB(pos));
                if (!existing.isEmpty()) {
                    return InteractionResult.PASS;
                }
                PewSeatEntity seat = EarthTheology.SEAT_ENTITY.get().create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                if (seat != null) {
                    seat.bindTo(pos);
                    serverLevel.addFreshEntity(seat);
                    player.startRiding(seat, false, false);
                    player.swing(InteractionHand.MAIN_HAND, true);
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.55F, 1.2F);
                    emitSacredParticles(serverLevel, pos, 4, 2, 4);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** T-010 reliquary. */
    public static final class ReliquaryBlock extends Block implements EntityBlock {
        private static final VoxelShape RELIQUARY_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 15.0D, 14.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return RELIQUARY_SHAPE; }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p, Direction d) {
            return (l.getBlockEntity(p) instanceof TheologyBlockEntities.ReliquaryBlockEntity r && !r.relic().isEmpty()) ? 15 : 0;
        }
        public static final BooleanProperty OCCUPIED = BlockStateProperties.OCCUPIED;

        public ReliquaryBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(OCCUPIED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(OCCUPIED);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.ReliquaryBlockEntity(pos, state);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ReliquaryBlockEntity be && placer instanceof Player p) {
                be.setOwnerUuid(p.getUUID());
            }
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthTheology.RELIC.get())) {
                if (level.getBlockEntity(pos) instanceof TheologyBlockEntities.ReliquaryBlockEntity be) {
                    if (!be.relic().isEmpty()) {
                        if (level instanceof ServerLevel sl) playRejectCue(sl, pos);
                        return InteractionResult.FAIL;
                    }
                    if (level instanceof ServerLevel serverLevel) {
                        be.setRelic(stack.split(1));
                        if (be.ownerUuid() == null) {
                            be.setOwnerUuid(player.getUUID());
                        }
                        player.swing(hand, true);
                        serverLevel.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.15F);
                        serverLevel.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.85F, 1.1F);
                        serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
                        emitSacredParticles(serverLevel, pos, 14, 10, 12);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TheologyBlockEntities.ReliquaryBlockEntity be) {
                if (be.relic().isEmpty()) {
                    return InteractionResult.PASS;
                }
                if (!player.isShiftKeyDown()) {
                    CompoundTag tag = be.relic().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    String pilgrim = tag.getStringOr("pilgrim_name", "-");
                    int sites = tag.getIntOr("sites", 3);
                    if (player instanceof ServerPlayer sp) {
                        sp.sendOverlayMessage(Component.translatable("theology.earth_theology.reliquary.inspect", pilgrim, sites).withStyle(ChatFormatting.GOLD));
                        sp.addEffect(new MobEffectInstance(EarthTheology.SERENITY, 240, 0, false, true, true));
                    }
                    player.swing(InteractionHand.MAIN_HAND, true);
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.25F);
                    serverLevel.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.6F, 1.3F);
                    emitSacredParticles(serverLevel, pos, 8, 4, 8);
                    return InteractionResult.SUCCESS;
                }
                if (be.ownerUuid() != null && !be.ownerUuid().equals(player.getUUID())) {
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.FAIL;
                }
                ItemStack taken = be.relic().copy();
                be.setRelic(ItemStack.EMPTY);
                if (!player.getInventory().add(taken)) {
                    player.drop(taken, false);
                }
                player.swing(InteractionHand.MAIN_HAND, true);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 1.0F);
                emitSacredParticles(serverLevel, pos, 6, 4, 6);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** T-012 temple_keystone. */
    public static final class TempleKeystoneBlock extends Block {
        private static final VoxelShape KEYSTONE_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 15.0D, 15.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return KEYSTONE_SHAPE; }
        public TempleKeystoneBlock(Properties properties) {
            super(properties);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level instanceof ServerLevel serverLevel) {
                SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
                if (field.nearestAltar(pos, TheologyMath.ALTAR_REACH).isEmpty()) {
                    playRejectCue(serverLevel, pos);
                } else {
                    field.rescanNearbyAltars(serverLevel, pos);
                }
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
                SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
                Optional<SanctumFieldSavedData.AltarRecord> near = field.nearestAltar(pos, TheologyMath.ALTAR_REACH);
                if (near.isEmpty()) {
                    playRejectCue(serverLevel, pos);
                    return InteractionResult.FAIL;
                }
                SanctumFieldSavedData.AltarRecord altar = near.get();
                List<String> fails = field.checkTempleFormation(serverLevel, altar.pos());
                field.rescanAltar(serverLevel, altar);
                if (fails.isEmpty()) {
                    sp.sendOverlayMessage(Component.translatable("theology.earth_theology.temple.formed").withStyle(ChatFormatting.GOLD));
                    serverLevel.playSound(null, pos, EarthTheology.SOUND_TEMPLE_FORMED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                    serverLevel.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9F, 1.05F);
                    serverLevel.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 1.0F);
                    emitSacredParticles(serverLevel, pos, 18, 12, 16);
                } else {
                    sp.sendOverlayMessage(Component.translatable(
                            "theology.earth_theology.temple.incomplete",
                            Component.translatable("theology.earth_theology.fail." + fails.get(0)),
                            fails.size()
                    ).withStyle(ChatFormatting.YELLOW));
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.7F, 0.9F);
                    emitSacredParticles(serverLevel, pos, 2, 0, 4);
                }
                sp.swing(InteractionHand.MAIN_HAND, true);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** T-015 ward_stone. */
    public static final class WardStoneBlock extends Block implements EntityBlock {
        private static final VoxelShape WARD_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D);
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return WARD_SHAPE; }
        public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

        public WardStoneBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(ACTIVE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TheologyBlockEntities.WardStoneBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthTheology.WARD_STONE_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> TheologyBlockEntities.WardStoneBlockEntity.serverTick(
                    lvl, pos, st, (TheologyBlockEntities.WardStoneBlockEntity) be);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level instanceof ServerLevel serverLevel) {
                if (SanctumFieldSavedData.get(serverLevel).nearestAltar(pos, TheologyMath.ALTAR_REACH).isEmpty()) {
                    playRejectCue(serverLevel, pos);
                }
            }
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthTheology.HOLY_WATER.get())) {
                if (!(level.getBlockEntity(pos) instanceof TheologyBlockEntities.WardStoneBlockEntity wardBe)) {
                    return InteractionResult.PASS;
                }
                if (wardBe.water() >= 16) {
                    if (level instanceof ServerLevel sl) playRejectCue(sl, pos);
                    return InteractionResult.FAIL;
                }
                if (level instanceof ServerLevel serverLevel) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                        if (!player.getInventory().add(bottle)) {
                            player.drop(bottle, false);
                        }
                    }
                    wardBe.setWater(wardBe.water() + 1);
                    // Ward stone activates automatically once an altar is within reach
                    player.swing(hand, true);
                    serverLevel.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 1.1F);
                    serverLevel.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6F, 1.25F);
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.2F);
                    emitSacredParticles(serverLevel, pos, 8, 6, 8);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof TheologyBlockEntities.WardStoneBlockEntity wardBe) {
                if (sp.isShiftKeyDown()) {
                    if (wardBe.water() <= 0) {
                        playRejectCue(serverLevel, pos);
                        return InteractionResult.CONSUME;
                    }
                    wardBe.setWater(wardBe.water() - 1);
                    int repelled = 0;
                    for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(12.0D), TheologyTags::isUndead)) {
                        mob.hurtServer(serverLevel, serverLevel.damageSources().magic(), 6.0F);
                        mob.igniteForSeconds(4);
                        double dx = mob.getX() - (pos.getX() + 0.5D);
                        double dz = mob.getZ() - (pos.getZ() + 0.5D);
                        mob.knockback(0.9D, -dx, -dz);
                        emitSacredParticles(serverLevel, mob.blockPosition(), 6, 3, 6);
                        repelled++;
                    }
                    sp.sendOverlayMessage(Component.translatable("theology.earth_theology.ward.pulse", repelled, wardBe.water()).withStyle(ChatFormatting.AQUA));
                    serverLevel.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.3F);
                    emitSacredParticles(serverLevel, pos, 12, 8, 12);
                    sp.swing(InteractionHand.MAIN_HAND, true);
                    return InteractionResult.SUCCESS;
                }
                sp.sendOverlayMessage(Component.translatable("theology.earth_theology.ward.status",
                        wardBe.water(), wardBe.active()
                                ? Component.translatable("theology.earth_theology.ward.active")
                                : Component.translatable("theology.earth_theology.ward.inactive")).withStyle(ChatFormatting.GOLD));
                sp.swing(InteractionHand.MAIN_HAND, true);
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.15F);
                emitSacredParticles(serverLevel, pos, 4, 2, 4);
            }
            return InteractionResult.SUCCESS;
        }
    }
}

