package com.xxsx.earth.theology;

import com.xxsx.earth.lore.api.LoreApi;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * All 6 BlockEntities for Earth: Theology v0.9.5.
 * Every BlockEntity implements strict {@link WorldlyContainer} hopper filtering
 * and physical direct feeding without misplaced items or unwanted extraction.
 */
public final class TheologyBlockEntities {
    private TheologyBlockEntities() {
    }

    /**
     * T-002 shrine_altar BlockEntity:
     * 3-slot WorldlyContainer + MenuProvider (Water Bottle input, Incense catalyst, Holy Water output)
     * with automated sanctum consecration and live ContainerData telemetry for TheologyAltarScreen.
     */
    public static final class ShrineAltarBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_IN = {TheologyAltarMenu.SLOT_INPUT, TheologyAltarMenu.SLOT_CATALYST};
        private static final int[] SLOTS_OUT = {TheologyAltarMenu.SLOT_OUTPUT};

        private NonNullList<ItemStack> items = NonNullList.withSize(TheologyAltarMenu.CONTAINER_SLOTS, ItemStack.EMPTY);
        private UUID ownerUuid;
        private int waterCooldown;
        private int exorcismCooldown;
        private int blessCooldown;
        private boolean generatedSanctuary;
        private boolean monastery;
        private boolean residentsSpawned;

        // v0.9.5 automated consecration & GUI synced telemetry
        private int consecrationProgress;
        private int maxConsecrationTicks = TheologyDeviceMechanics.ALTAR_CONSECRATE_TICKS;
        private int cachedSanctum;
        private int cachedPiety;
        private int statusCode = TheologyDeviceMechanics.STATUS_IDLE;
        private boolean cachedTempleFormed;
        private int cachedLitFacilities;
        private double cachedDesecration;

        private final ContainerData dataAccess = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> consecrationProgress;
                    case 1 -> maxConsecrationTicks;
                    case 2 -> cachedSanctum;
                    case 3 -> cachedPiety;
                    case 4 -> statusCode;
                    case 5 -> cachedTempleFormed ? 1 : 0;
                    case 6 -> cachedLitFacilities;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> consecrationProgress = value;
                    case 1 -> maxConsecrationTicks = Math.max(1, value);
                    case 2 -> cachedSanctum = value;
                    case 3 -> cachedPiety = value;
                    case 4 -> statusCode = value;
                    case 5 -> cachedTempleFormed = value != 0;
                    case 6 -> cachedLitFacilities = value;
                    default -> {}
                }
            }

            @Override
            public int getCount() {
                return TheologyAltarMenu.DATA_COUNT;
            }
        };

        public ShrineAltarBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.SHRINE_ALTAR_BE.get(), pos, state);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, ShrineAltarBlockEntity be) {
            boolean changed = false;
            if (be.waterCooldown > 0) {
                be.waterCooldown--;
                changed = true;
            }
            if (be.exorcismCooldown > 0) {
                be.exorcismCooldown--;
                changed = true;
            }
            if (be.blessCooldown > 0) {
                be.blessCooldown--;
                changed = true;
            }
            if (!(level instanceof ServerLevel serverLevel)) {
                return;
            }
            SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
            if (be.generatedSanctuary && serverLevel.getGameTime() % 20 == 0) {
                if (field.getAltar(pos).isEmpty()) {
                    field.tryRegisterAltar(serverLevel, pos, be.ownerUuid);
                }
                if (!be.residentsSpawned) {
                    be.spawnSanctuaryClergy(serverLevel, pos);
                    be.residentsSpawned = true;
                    changed = true;
                }
            }

            Optional<SanctumFieldSavedData.AltarRecord> recOpt = field.getAltar(pos);
            if (serverLevel.getGameTime() % 20 == 0 || serverLevel.getGameTime() % TheologyMath.SANCTUM_REFRESH_TICKS == 0) {
                if (recOpt.isPresent()) {
                    SanctumFieldSavedData.ScanBreakdown scan = field.rescanAltar(serverLevel, recOpt.get());
                    be.cachedSanctum = scan.total();
                    be.cachedDesecration = scan.desecration();
                    be.cachedTempleFormed = scan.templeFormed();
                    be.cachedLitFacilities = scan.litCandles() + scan.litCensers() + scan.scrollLecterns()
                            + scan.filledReliquaries() + scan.activeWardStones();
                } else {
                    be.cachedSanctum = 0;
                    be.cachedDesecration = 0.0D;
                    be.cachedTempleFormed = false;
                    be.cachedLitFacilities = 0;
                }
                if (be.ownerUuid != null && serverLevel.getServer() != null) {
                    ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(be.ownerUuid);
                    if (owner != null) {
                        be.cachedPiety = owner.getData(EarthTheology.PIETY.get()).value();
                    }
                }
            }

            ItemStack input = be.items.get(TheologyAltarMenu.SLOT_INPUT);
            ItemStack catalyst = be.items.get(TheologyAltarMenu.SLOT_CATALYST);
            ItemStack output = be.items.get(TheologyAltarMenu.SLOT_OUTPUT);
            boolean hasWater = TheologyBlocks.isWaterBottle(input);
            boolean outputHasRoom = output.isEmpty() || (output.is(EarthTheology.HOLY_WATER.get()) && output.getCount() < output.getMaxStackSize());
            boolean hasCatalyst = !catalyst.isEmpty() && catalyst.is(EarthTheology.INCENSE.get());
            be.maxConsecrationTicks = hasCatalyst
                    ? TheologyDeviceMechanics.ALTAR_CONSECRATE_CATALYZED_TICKS
                    : TheologyDeviceMechanics.ALTAR_CONSECRATE_TICKS;

            if (recOpt.isPresent() && hasWater && outputHasRoom && be.cachedSanctum >= TheologyDeviceMechanics.ALTAR_MIN_SANCTUM) {
                be.consecrationProgress++;
                if (serverLevel.getGameTime() % 15 == 0) {
                    TheologyBlocks.emitSacredParticles(serverLevel, pos, 2, 1, 2);
                }
                if (be.consecrationProgress >= be.maxConsecrationTicks) {
                    be.consecrationProgress = 0;
                    input.shrink(1);
                    if (input.isEmpty()) {
                        be.items.set(TheologyAltarMenu.SLOT_INPUT, ItemStack.EMPTY);
                    }
                    if (hasCatalyst) {
                        catalyst.shrink(1);
                        if (catalyst.isEmpty()) {
                            be.items.set(TheologyAltarMenu.SLOT_CATALYST, ItemStack.EMPTY);
                        }
                    }
                    boolean knowsConsecration = be.ownerUuid != null
                            && LoreApi.knows(be.ownerUuid, TheologyLoreIntegration.NODE_HOLY_WATER);
                    boolean feast = TheologyMath.isFeastDay(serverLevel.getDefaultClockTime());
                    int effectiveSanctum = be.cachedSanctum + (hasCatalyst ? 10 : 0);
                    var grade = TheologyMath.resolveHolyWaterGrade(effectiveSanctum, knowsConsecration, feast);
                    ItemStack created = TheologyItems.HolyWaterItem.create(grade, effectiveSanctum);
                    if (output.isEmpty()) {
                        be.items.set(TheologyAltarMenu.SLOT_OUTPUT, created);
                    } else if (ItemStack.isSameItemSameComponents(output, created) && output.getCount() < output.getMaxStackSize()) {
                        output.grow(1);
                    } else if (output.is(EarthTheology.HOLY_WATER.get()) && output.getCount() < output.getMaxStackSize()) {
                        output.grow(1);
                    }
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.25F);
                    TheologyBlocks.emitSacredParticles(serverLevel, pos, 6, 4, 6);
                }
                changed = true;
            } else if (be.consecrationProgress > 0) {
                be.consecrationProgress = Math.max(0, be.consecrationProgress - 2);
                changed = true;
            }

            double desecration = be.cachedDesecration;
            boolean blessed = recOpt.map(r -> r.blessedUntil() > serverLevel.getGameTime()).orElse(false);
            be.statusCode = TheologyDeviceMechanics.computeAltarStatus(
                    recOpt.isPresent(),
                    be.cachedSanctum,
                    desecration,
                    be.cachedTempleFormed,
                    blessed,
                    hasWater,
                    !outputHasRoom,
                    be.consecrationProgress
            );

            if (changed) {
                be.setChanged();
            }
        }

        public void refreshTelemetryForPlayer(ServerLevel level, ServerPlayer player, SanctumFieldSavedData.ScanBreakdown scan) {
            this.cachedSanctum = scan.total();
            this.cachedTempleFormed = scan.templeFormed();
            this.cachedLitFacilities = scan.litCandles() + scan.litCensers() + scan.scrollLecterns()
                    + scan.filledReliquaries() + scan.activeWardStones();
            this.cachedPiety = player.getData(EarthTheology.PIETY.get()).value();
            ItemStack input = items.get(TheologyAltarMenu.SLOT_INPUT);
            ItemStack output = items.get(TheologyAltarMenu.SLOT_OUTPUT);
            boolean outputFull = !output.isEmpty() && output.getCount() >= output.getMaxStackSize();
            this.statusCode = TheologyDeviceMechanics.computeAltarStatus(
                    true, scan.total(), scan.desecration(), scan.templeFormed(), scan.blessed(),
                    TheologyBlocks.isWaterBottle(input), outputFull, this.consecrationProgress
            );
            setChanged();
        }

        public boolean tryDirectFeed(ItemStack held, boolean creative) {
            if (held.isEmpty()) return false;
            if (TheologyBlocks.isWaterBottle(held)) {
                ItemStack cur = items.get(TheologyAltarMenu.SLOT_INPUT);
                if (cur.isEmpty()) {
                    items.set(TheologyAltarMenu.SLOT_INPUT, creative ? held.copyWithCount(1) : held.split(1));
                    setChanged();
                    syncToClient();
                    return true;
                }
                return false;
            }
            if (held.is(EarthTheology.INCENSE.get())) {
                ItemStack cur = items.get(TheologyAltarMenu.SLOT_CATALYST);
                if (cur.isEmpty()) {
                    items.set(TheologyAltarMenu.SLOT_CATALYST, creative ? held.copyWithCount(1) : held.split(1));
                    setChanged();
                    syncToClient();
                    return true;
                }
                if (ItemStack.isSameItemSameComponents(cur, held) && cur.getCount() < cur.getMaxStackSize()) {
                    cur.grow(1);
                    if (!creative) held.shrink(1);
                    setChanged();
                    syncToClient();
                    return true;
                }
            }
            return false;
        }

        public void configureGeneratedSanctuary(boolean monastery) {
            this.generatedSanctuary = true;
            this.monastery = monastery;
            this.residentsSpawned = false;
            setChanged();
        }

        public boolean generatedSanctuary() { return generatedSanctuary; }
        public boolean monastery() { return monastery; }

        private void spawnSanctuaryClergy(ServerLevel level, BlockPos pos) {
            spawnClergyMember(level, pos.offset(1, 0, 1), true, monastery ? 2 : 1);
            if (monastery) {
                spawnClergyMember(level, pos.offset(-1, 0, 1), false, 1);
            }
        }

        private static void spawnClergyMember(ServerLevel level, BlockPos spot, boolean priest, int profLevel) {
            Villager villager = EntityType.VILLAGER.create(level, EntitySpawnReason.STRUCTURE);
            if (villager == null) return;
            var prof = priest ? EarthTheology.PRIEST : EarthTheology.SCRIBE;
            villager.setVillagerData(villager.getVillagerData().withProfession(prof).withLevel(profLevel));
            villager.snapTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
            villager.setPersistenceRequired();
            villager.getOffers();
            level.addFreshEntity(villager);
        }

        public UUID ownerUuid() { return ownerUuid; }
        public void setOwnerUuid(UUID ownerUuid) { this.ownerUuid = ownerUuid; setChanged(); }
        public int waterCooldown() { return waterCooldown; }
        public void setWaterCooldown(int waterCooldown) { this.waterCooldown = Math.max(0, Math.min(100, waterCooldown)); setChanged(); }
        public int exorcismCooldown() { return exorcismCooldown; }
        public void setExorcismCooldown(int exorcismCooldown) { this.exorcismCooldown = Math.max(0, Math.min(6000, exorcismCooldown)); setChanged(); }
        public int blessCooldown() { return blessCooldown; }
        public void setBlessCooldown(int blessCooldown) { this.blessCooldown = Math.max(0, Math.min(1200, blessCooldown)); setChanged(); }

        @Override public int getContainerSize() { return TheologyAltarMenu.CONTAINER_SLOTS; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
        @Override protected Component getDefaultName() { return Component.translatable("block.earth_theology.shrine_altar"); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return new TheologyAltarMenu(id, inventory, this, this.dataAccess);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_OUT : SLOTS_IN;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            if (index == TheologyAltarMenu.SLOT_INPUT) {
                return TheologyBlocks.isWaterBottle(stack);
            }
            if (index == TheologyAltarMenu.SLOT_CATALYST) {
                return stack.is(EarthTheology.INCENSE.get());
            }
            return false;
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == TheologyAltarMenu.SLOT_OUTPUT
                    && stack.is(EarthTheology.HOLY_WATER.get());
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
            if (level instanceof ServerLevel serverLevel) {
                SanctumFieldSavedData.get(serverLevel).removeAltar(pos);
            }
            if (level != null) {
                Containers.dropContents(level, pos, this);
            }
            super.preRemoveSideEffects(pos, oldState);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
            output.storeNullable("owner_uuid", UUIDUtil.CODEC, ownerUuid);
            output.putInt("water_cooldown", waterCooldown);
            output.putInt("exorcism_cooldown", exorcismCooldown);
            output.putInt("bless_cooldown", blessCooldown);
            output.putInt("consecration_progress", consecrationProgress);
            output.putBoolean("generated_sanctuary", generatedSanctuary);
            output.putBoolean("monastery", monastery);
            output.putBoolean("residents_spawned", residentsSpawned);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            items = NonNullList.withSize(TheologyAltarMenu.CONTAINER_SLOTS, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, items);
            ownerUuid = input.read("owner_uuid", UUIDUtil.CODEC).orElse(null);
            waterCooldown = Math.max(0, Math.min(100, input.getIntOr("water_cooldown", 0)));
            exorcismCooldown = Math.max(0, Math.min(6000, input.getIntOr("exorcism_cooldown", 0)));
            blessCooldown = Math.max(0, Math.min(1200, input.getIntOr("bless_cooldown", 0)));
            consecrationProgress = Math.max(0, input.getIntOr("consecration_progress", 0));
            generatedSanctuary = input.getBooleanOr("generated_sanctuary", false);
            monastery = input.getBooleanOr("monastery", false);
            residentsSpawned = input.getBooleanOr("residents_spawned", false);
        }
    }

    /** T-004 scripture_lectern BlockEntity (strict 1-slot WorldlyContainer for scripture_scroll). */
    public static final class ScriptureLecternBlockEntity extends BlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_IN = {0};
        private static final int[] SLOTS_NONE = {};
        private ItemStack scroll = ItemStack.EMPTY;

        public ScriptureLecternBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.SCRIPTURE_LECTERN_BE.get(), pos, state);
        }

        public ItemStack scroll() { return scroll; }

        public void setScroll(ItemStack stack) {
            this.scroll = stack == null ? ItemStack.EMPTY : stack;
            setChanged();
            syncToClient();
            if (level instanceof ServerLevel serverLevel) {
                BlockState st = getBlockState();
                boolean has = !this.scroll.isEmpty();
                if (st.is(EarthTheology.SCRIPTURE_LECTERN.get()) && st.getValue(TheologyBlocks.ScriptureLecternBlock.HAS_SCROLL) != has) {
                    serverLevel.setBlock(worldPosition, st.setValue(TheologyBlocks.ScriptureLecternBlock.HAS_SCROLL, has), Block.UPDATE_ALL);
                }
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, worldPosition);
            }
        }

        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return scroll.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? scroll : ItemStack.EMPTY; }
        @Override public int getMaxStackSize() { return 1; }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || scroll.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack split = scroll.split(amount);
            setScroll(scroll.isEmpty() ? ItemStack.EMPTY : scroll);
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack old = scroll;
            scroll = ItemStack.EMPTY;
            return old;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot != 0) return;
            setScroll(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }

        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { setScroll(ItemStack.EMPTY); }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_NONE : SLOTS_IN;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            return index == 0 && scroll.isEmpty() && stack.is(EarthTheology.SCRIPTURE_SCROLL.get());
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return false; // Protect enshrined scripture from accidental hopper extraction
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
            if (level != null && !scroll.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, scroll.copy());
                scroll = ItemStack.EMPTY;
            }
            super.preRemoveSideEffects(pos, oldState);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.storeNullable("scroll", ItemStack.CODEC, scroll.isEmpty() ? null : scroll);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            scroll = input.read("scroll", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
    }

    /** T-005 offering_tray BlockEntity (strict 4-slot WorldlyContainer for #earth_theology:offerings). */
    public static final class OfferingTrayBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_IN = {0, 1, 2, 3};
        private static final int[] SLOTS_NONE = {};
        private NonNullList<ItemStack> contents = NonNullList.withSize(4, ItemStack.EMPTY);
        private UUID ownerUuid;
        private long lastSettledDay = -1L;

        public OfferingTrayBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.OFFERING_TRAY_BE.get(), pos, state);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, OfferingTrayBlockEntity be) {
            if (!(level instanceof ServerLevel serverLevel)) return;
            long dayTime = serverLevel.getDefaultClockTime();
            long currentDay = TheologyMath.gameDay(dayTime);
            if (dayTime % 24000L == 0L && be.lastSettledDay != currentDay) {
                be.lastSettledDay = currentDay;
                be.settle(serverLevel);
            }
        }

        public int settle(ServerLevel level) {
            return settleInternal(level, null);
        }

        /**
         * On-demand votive offering settlement triggered by Sneak + empty-hand click.
         * Returns piety gained (>= 0), or -1 if no altar nearby / tray empty.
         */
        public int settleImmediate(ServerLevel level, ServerPlayer actor) {
            return settleInternal(level, actor);
        }

        private int settleInternal(ServerLevel level, @org.jetbrains.annotations.Nullable ServerPlayer actor) {
            SanctumFieldSavedData field = SanctumFieldSavedData.get(level);
            Optional<SanctumFieldSavedData.AltarRecord> near = field.nearestAltar(worldPosition, 4);
            if (near.isEmpty()) {
                return -1;
            }
            int maxVal = 0;
            boolean any = false;
            for (ItemStack stack : contents) {
                if (!stack.isEmpty()) {
                    any = true;
                    maxVal = Math.max(maxVal, TheologyTags.offeringValue(stack));
                }
            }
            if (!any || maxVal <= 0) {
                return -1;
            }
            for (int i = 0; i < contents.size(); i++) {
                contents.set(i, ItemStack.EMPTY);
            }
            long nextDayStart = (TheologyMath.gameDay(level.getDefaultClockTime()) + 1L) * 24000L;
            SanctumFieldSavedData.AltarRecord altar = near.get();
            altar.setBlessedUntil(Math.max(level.getGameTime() + 24000L, nextDayStart));
            field.rescanAltar(level, altar);
            setChanged();
            syncToClient();
            level.playSound(null, worldPosition, EarthTheology.SOUND_ALTAR_OFFER.get(), SoundSource.BLOCKS, 0.9F, 1.0F);
            level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7F, 1.2F);
            TheologyBlocks.emitSacredParticles(level, worldPosition, 10, 8, 8);
            TheologyBlocks.emitSacredParticles(level, altar.pos(), 8, 6, 6);

            int gained = 0;
            ServerPlayer beneficiary = actor;
            if (beneficiary == null && ownerUuid != null && level.getServer() != null) {
                beneficiary = level.getServer().getPlayerList().getPlayer(ownerUuid);
            }
            UUID targetId = beneficiary != null ? beneficiary.getUUID() : ownerUuid;
            boolean knowsOfferings = targetId != null && LoreApi.knows(targetId, TheologyLoreIntegration.NODE_OFFERINGS);
            if (beneficiary != null) {
                PietyAttachment piety = beneficiary.getData(EarthTheology.PIETY.get());
                long today = TheologyMath.gameDay(level.getDefaultClockTime());
                if (piety.offeringDay() != today) {
                    piety.setOfferingDay(today);
                    piety.setOfferingGained(0);
                }
                boolean feast = TheologyMath.isFeastDay(level.getDefaultClockTime());
                int gain = TheologyMath.computeOfferingPietyGain(maxVal, piety.offeringGained(), feast, knowsOfferings || actor != null);
                if (gain > 0) {
                    piety.addPiety(gain);
                    piety.setOfferingGained(piety.offeringGained() + gain);
                    beneficiary.setData(EarthTheology.PIETY.get(), piety);
                    gained = gain;
                }
            }
            return gained;
        }

        public boolean insertStack(ItemStack stack) {
            if (!TheologyTags.isOffering(stack)) return false;
            for (int i = 0; i < contents.size(); i++) {
                if (contents.get(i).isEmpty()) {
                    contents.set(i, stack.split(1));
                    setChanged();
                    syncToClient();
                    return true;
                }
            }
            return false;
        }

        public ItemStack removeLastStack() {
            for (int i = contents.size() - 1; i >= 0; i--) {
                if (!contents.get(i).isEmpty()) {
                    ItemStack out = contents.get(i);
                    contents.set(i, ItemStack.EMPTY);
                    setChanged();
                    syncToClient();
                    return out;
                }
            }
            return ItemStack.EMPTY;
        }

        public UUID ownerUuid() { return ownerUuid; }
        public void setOwnerUuid(UUID ownerUuid) { this.ownerUuid = ownerUuid; setChanged(); }
        public NonNullList<ItemStack> contents() { return contents; }

        @Override public int getContainerSize() { return 4; }
        @Override protected NonNullList<ItemStack> getItems() { return contents; }
        @Override protected void setItems(NonNullList<ItemStack> items) { this.contents = items; }
        @Override protected Component getDefaultName() { return Component.translatable("block.earth_theology.offering_tray"); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return null; }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_NONE : SLOTS_IN;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            return index >= 0 && index < contents.size() && TheologyTags.isOffering(stack);
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return false;
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, contents);
            output.storeNullable("owner_uuid", UUIDUtil.CODEC, ownerUuid);
            output.putLong("last_settled_day", lastSettledDay);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            contents = NonNullList.withSize(4, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, contents);
            ownerUuid = input.read("owner_uuid", UUIDUtil.CODEC).orElse(null);
            lastSettledDay = input.getLongOr("last_settled_day", -1L);
        }
    }

    /** T-007 censer BlockEntity (strict 1-slot WorldlyContainer for incense). */
    public static final class CenserBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_IN = {0};
        private static final int[] SLOTS_NONE = {};
        private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        private int burnTicks;

        public CenserBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.CENSER_BE.get(), pos, state);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, CenserBlockEntity be) {
            boolean wasLit = state.getValue(TheologyBlocks.CenserBlock.LIT);
            if (be.burnTicks == 0 && !be.items.get(0).isEmpty() && be.items.get(0).is(EarthTheology.INCENSE.get())) {
                be.items.get(0).shrink(1);
                if (be.items.get(0).isEmpty()) {
                    be.items.set(0, ItemStack.EMPTY);
                }
                be.burnTicks = 2400;
                be.setChanged();
            } else if (be.burnTicks > 0) {
                be.burnTicks--;
                if (level instanceof ServerLevel serverLevel && serverLevel.getGameTime() % 10 == 0) {
                    serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 1, 0.05D, 0.05D, 0.05D, 0.01D);
                    if (serverLevel.getGameTime() % 20 == 0) {
                        TheologyBlocks.emitSacredParticles(serverLevel, pos, 1, 1, 1);
                    }
                    if (serverLevel.getGameTime() % 80 == 0) {
                        serverLevel.playSound(null, pos, EarthTheology.SOUND_CENSER_BURN.get(), SoundSource.BLOCKS, 0.35F, 1.0F);
                    }
                }
                be.setChanged();
            }
            boolean nowLit = be.burnTicks > 0;
            if (wasLit != nowLit && level instanceof ServerLevel serverLevel) {
                serverLevel.setBlock(pos, state.setValue(TheologyBlocks.CenserBlock.LIT, nowLit), Block.UPDATE_ALL);
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
            }
        }

        public int burnTicks() { return burnTicks; }
        public void setBurnTicks(int burnTicks) { this.burnTicks = Math.max(0, Math.min(2400, burnTicks)); setChanged(); }
        public ItemStack incenseStack() { return items.get(0); }
        public void setIncenseStack(ItemStack stack) { items.set(0, stack); setChanged(); syncToClient(); }

        @Override public int getContainerSize() { return 1; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
        @Override protected Component getDefaultName() { return Component.translatable("block.earth_theology.censer"); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return null; }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_NONE : SLOTS_IN;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            return index == 0 && stack.is(EarthTheology.INCENSE.get())
                    && (items.get(0).isEmpty() || items.get(0).getCount() < 16);
        }

        @Override public int getMaxStackSize() { return 16; }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return false;
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
            output.putInt("burn_ticks", burnTicks);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            items = NonNullList.withSize(1, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, items);
            burnTicks = Math.max(0, Math.min(2400, input.getIntOr("burn_ticks", 0)));
        }
    }

    /** T-010 reliquary BlockEntity (strict 1-slot WorldlyContainer for relic; protected against hopper theft). */
    public static final class ReliquaryBlockEntity extends BlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_IN = {0};
        private static final int[] SLOTS_NONE = {};
        private ItemStack relic = ItemStack.EMPTY;
        private UUID ownerUuid;

        public ReliquaryBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.RELIQUARY_BE.get(), pos, state);
        }

        public ItemStack relic() { return relic; }

        public void setRelic(ItemStack stack) {
            this.relic = stack == null ? ItemStack.EMPTY : stack;
            setChanged();
            syncToClient();
            if (level instanceof ServerLevel serverLevel) {
                BlockState st = getBlockState();
                boolean occ = !this.relic.isEmpty();
                if (st.is(EarthTheology.RELIQUARY.get()) && st.getValue(TheologyBlocks.ReliquaryBlock.OCCUPIED) != occ) {
                    serverLevel.setBlock(worldPosition, st.setValue(TheologyBlocks.ReliquaryBlock.OCCUPIED, occ), Block.UPDATE_ALL);
                }
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, worldPosition);
            }
        }

        public UUID ownerUuid() { return ownerUuid; }
        public void setOwnerUuid(UUID ownerUuid) { this.ownerUuid = ownerUuid; setChanged(); }

        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return relic.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? relic : ItemStack.EMPTY; }
        @Override public int getMaxStackSize() { return 1; }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || relic.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack split = relic.split(amount);
            setRelic(relic.isEmpty() ? ItemStack.EMPTY : relic);
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack old = relic;
            relic = ItemStack.EMPTY;
            return old;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot != 0) return;
            setRelic(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }

        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { setRelic(ItemStack.EMPTY); }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_NONE : SLOTS_IN;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            return index == 0 && relic.isEmpty() && stack.is(EarthTheology.RELIC.get());
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return false; // Owner-locked relic cannot be stolen by hoppers
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
            if (level != null && !relic.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, relic.copy());
                relic = ItemStack.EMPTY;
            }
            super.preRemoveSideEffects(pos, oldState);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.storeNullable("relic", ItemStack.CODEC, relic.isEmpty() ? null : relic);
            output.storeNullable("owner_uuid", UUIDUtil.CODEC, ownerUuid);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            relic = input.read("relic", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            ownerUuid = input.read("owner_uuid", UUIDUtil.CODEC).orElse(null);
        }
    }

    /**
     * T-015 ward_stone BlockEntity (strict 1-slot WorldlyContainer):
     * Accepts holy_water from UP/SIDES when water < 16, auto-absorbs charge,
     * and outputs empty glass_bottle extractable from DOWN.
     */
    public static final class WardStoneBlockEntity extends BlockEntity implements WorldlyContainer {
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @org.jetbrains.annotations.Nullable
        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        private static final int[] SLOTS_ALL = {0};
        private ItemStack bottleSlot = ItemStack.EMPTY;
        private int water;
        private boolean active;
        private long lastUpkeepDay = -1L;

        public WardStoneBlockEntity(BlockPos pos, BlockState state) {
            super(EarthTheology.WARD_STONE_BE.get(), pos, state);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, WardStoneBlockEntity be) {
            if (!(level instanceof ServerLevel serverLevel)) return;

            // Auto-absorb hopper-fed holy_water into ward charge, leaving empty glass_bottle for bottom extraction
            if (!be.bottleSlot.isEmpty() && be.bottleSlot.is(EarthTheology.HOLY_WATER.get()) && be.water < 16) {
                be.water++;
                be.bottleSlot = new ItemStack(Items.GLASS_BOTTLE);
                be.setChanged();
                be.syncToClient();
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
                TheologyBlocks.emitSacredParticles(serverLevel, pos, 4, 2, 4);
            }

            long dayTime = serverLevel.getDefaultClockTime();
            long currentDay = TheologyMath.gameDay(dayTime);
            if (dayTime % 24000L == 0L && be.lastUpkeepDay != currentDay) {
                be.lastUpkeepDay = currentDay;
                if (be.water > 0) {
                    be.water--;
                    be.setChanged();
                    SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, pos);
                }
            }
            if (be.active && serverLevel.getGameTime() % 40 == 0) {
                TheologyBlocks.emitSacredParticles(serverLevel, pos, 2, 1, 3);
                SanctumFieldSavedData field = SanctumFieldSavedData.get(serverLevel);
                field.nearestAltar(pos, TheologyMath.ALTAR_REACH).ifPresent(altar -> {
                    BlockPos center = altar.pos();
                    AABB box = new AABB(center).inflate(TheologyMath.WARD_RADIUS);
                    for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, box, TheologyTags::isUndead)) {
                        if (entity.distanceToSqr(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D)
                                <= TheologyMath.WARD_RADIUS * TheologyMath.WARD_RADIUS) {
                            entity.hurtServer(serverLevel, serverLevel.damageSources().magic(), 1.0F);
                            TheologyBlocks.emitSacredParticles(serverLevel, entity.blockPosition(), 3, 1, 3);
                        }
                    }
                });
            }
        }

        public int water() { return water; }

        public void setWater(int water) {
            this.water = Math.max(0, Math.min(16, water));
            setChanged();
            syncToClient();
            if (level instanceof ServerLevel serverLevel) {
                SanctumFieldSavedData.get(serverLevel).rescanNearbyAltars(serverLevel, worldPosition);
            }
        }

        public boolean active() { return active; }

        public void updateActiveState(ServerLevel level, BlockPos pos, boolean shouldActive) {
            if (this.active != shouldActive) {
                this.active = shouldActive;
                setChanged();
                BlockState st = level.getBlockState(pos);
                if (st.is(EarthTheology.WARD_STONE.get()) && st.getValue(TheologyBlocks.WardStoneBlock.ACTIVE) != shouldActive) {
                    level.setBlock(pos, st.setValue(TheologyBlocks.WardStoneBlock.ACTIVE, shouldActive), Block.UPDATE_ALL);
                }
            }
        }

        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return bottleSlot.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? bottleSlot : ItemStack.EMPTY; }
        @Override public int getMaxStackSize() { return 1; }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || bottleSlot.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack split = bottleSlot.split(amount);
            setChanged();
            syncToClient();
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack old = bottleSlot;
            bottleSlot = ItemStack.EMPTY;
            return old;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot != 0) return;
            bottleSlot = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
            setChanged();
            syncToClient();
        }

        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() { bottleSlot = ItemStack.EMPTY; setChanged(); }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS_ALL;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            return index == 0 && bottleSlot.isEmpty() && water < 16 && stack.is(EarthTheology.HOLY_WATER.get());
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction != Direction.DOWN && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == 0 && stack.is(Items.GLASS_BOTTLE);
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
            if (level != null && !bottleSlot.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, bottleSlot.copy());
                bottleSlot = ItemStack.EMPTY;
            }
            super.preRemoveSideEffects(pos, oldState);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.storeNullable("bottle_slot", ItemStack.CODEC, bottleSlot.isEmpty() ? null : bottleSlot);
            output.putInt("water", water);
            output.putBoolean("active", active);
            output.putLong("last_upkeep_day", lastUpkeepDay);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            bottleSlot = input.read("bottle_slot", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            water = Math.max(0, Math.min(16, input.getIntOr("water", 0)));
            active = input.getBooleanOr("active", false);
            lastUpkeepDay = input.getLongOr("last_upkeep_day", -1L);
        }
    }
}
