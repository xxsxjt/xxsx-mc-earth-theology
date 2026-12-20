package com.xxsx.earth.theology;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Shrine Altar Menu (v0.9.5):
 * - Slot 0: Water Bottle input (consecrated into Holy Water)
 * - Slot 1: Incense catalyst input (halves consecration time & raises sanctum resonance)
 * - Slot 2: Consecrated Holy Water output (extractable via bottom hopper)
 * - 7 ContainerData fields: [progress, maxProgress, sanctum, piety, statusCode, templeFormed, litFacilities]
 */
public final class TheologyAltarMenu extends AbstractContainerMenu {

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_CATALYST = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int CONTAINER_SLOTS = 3;
    public static final int DATA_COUNT = 7;

    private final Container container;
    private final ContainerData data;

    public TheologyAltarMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(CONTAINER_SLOTS), new SimpleContainerData(DATA_COUNT));
    }

    public TheologyAltarMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(EarthTheology.ALTAR_MENU.get(), containerId);
        checkContainerSize(container, CONTAINER_SLOTS);
        checkContainerDataCount(data, DATA_COUNT);
        this.container = container;
        this.data = data;

        // Slot 0: Water Bottle input
        this.addSlot(new Slot(container, SLOT_INPUT, 44, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return TheologyBlocks.isWaterBottle(stack);
            }
        });
        // Slot 1: Incense catalyst input
        this.addSlot(new Slot(container, SLOT_CATALYST, 44, 56) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(EarthTheology.INCENSE.get());
            }
        });
        // Slot 2: Consecrated Holy Water output
        this.addSlot(new Slot(container, SLOT_OUTPUT, 116, 45) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        // Player inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        // Player hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 150));
        }

        this.addDataSlots(data);
    }

    public int progress() { return data.get(0); }
    public int maxProgress() { return Math.max(1, data.get(1)); }
    public int sanctum() { return data.get(2); }
    public int piety() { return data.get(3); }
    public int statusCode() { return data.get(4); }
    public boolean templeFormed() { return data.get(5) != 0; }
    public int litFacilities() { return data.get(6); }

    public int scaledProgress(int width) {
        int p = progress();
        int m = maxProgress();
        return p <= 0 ? 0 : Math.min(width, (p * width) / m);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack current = slot.getItem();
            copy = current.copy();
            if (index < CONTAINER_SLOTS) {
                if (!this.moveItemStackTo(current, CONTAINER_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (TheologyBlocks.isWaterBottle(current)) {
                    if (!this.moveItemStackTo(current, SLOT_INPUT, SLOT_INPUT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (current.is(EarthTheology.INCENSE.get())) {
                    if (!this.moveItemStackTo(current, SLOT_CATALYST, SLOT_CATALYST + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < CONTAINER_SLOTS + 27) {
                    if (!this.moveItemStackTo(current, CONTAINER_SLOTS + 27, this.slots.size(), false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(current, CONTAINER_SLOTS, CONTAINER_SLOTS + 27, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (current.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (current.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, current);
        }
        return copy;
    }
}
