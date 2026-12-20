package com.xxsx.earth.theology.compat;

import com.xxsx.earth.lore.client.LoreTreeScreen;
import com.xxsx.earth.theology.TheologyLoreIntegration;
import net.minecraft.client.Minecraft;

/**
 * Isolated optional client screen opener loaded ONLY via reflection when earth_lore is installed.
 */
public final class TheologyLoreClientCompat {
    private TheologyLoreClientCompat() {}

    public static boolean openLoreTreeScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) {
            mc.setScreen(new LoreTreeScreen(TheologyLoreIntegration.DISCIPLINE_THE));
            return true;
        }
        return false;
    }
}
