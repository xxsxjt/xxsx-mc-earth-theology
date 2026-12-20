package com.xxsx.earth.theology.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.xxsx.earth.lore.client.LoreTreeScreen;
import com.xxsx.earth.theology.EarthTheology;
import com.xxsx.earth.theology.PewSeatEntity;
import com.xxsx.earth.theology.TheologyAltarMenu;
import com.xxsx.earth.theology.TheologyDeviceMechanics;
import com.xxsx.earth.theology.TheologyLoreIntegration;
import com.xxsx.earth.theology.TheologyMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

public final class EarthTheologyClient {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(EarthTheology.id("theology"));

    public static final KeyMapping OPEN_THEOLOGY_KEY = new KeyMapping(
            "key.earth_theology.open_theology",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            CATEGORY);

    private EarthTheologyClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EarthTheologyClient::registerEntityRenderers);
        modBus.addListener(EarthTheologyClient::registerScreens);
        modBus.addListener(EarthTheologyClient::registerGuiLayers);
        modBus.addListener(EarthTheologyClient::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(EarthTheologyClient::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(EarthTheologyClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(EarthTheologyClient::onRenderPlayerPre);
    }

    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthTheology.SEAT_ENTITY.get(), SeatRenderer::new);
        event.registerBlockEntityRenderer(EarthTheology.SHRINE_ALTAR_BE.get(), TheologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthTheology.SCRIPTURE_LECTERN_BE.get(), TheologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthTheology.OFFERING_TRAY_BE.get(), TheologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthTheology.CENSER_BE.get(), TheologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthTheology.RELIQUARY_BE.get(), TheologyBlockEntityRenderer::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EarthTheology.ALTAR_MENU.get(), TheologyAltarScreen::new);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, EarthTheology.id("piety_hud"), EarthTheologyClient::renderPietyHud);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_THEOLOGY_KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_THEOLOGY_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new LoreTreeScreen(TheologyLoreIntegration.DISCIPLINE_THE));
            }
        }
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        boolean praying = player.isUsingItem() && player.getUseItem().is(EarthTheology.PRAYER_BEADS.get());
        boolean seatedOnPew = player.getVehicle() instanceof PewSeatEntity;
        boolean blessed = player.hasEffect(EarthTheology.BLESSED);
        if (praying && player.tickCount % 4 == 0) {
            double angle = (player.tickCount * 0.35D) % (Math.PI * 2.0D);
            double px = player.getX() + Math.cos(angle) * 0.45D;
            double py = player.getY() + 0.9D + (minecraft.level.getRandom().nextDouble() - 0.5D) * 0.3D;
            double pz = player.getZ() + Math.sin(angle) * 0.45D;
            minecraft.level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0D, 0.015D, 0.0D);
        } else if ((seatedOnPew || blessed) && player.tickCount % 16 == 0) {
            double px = player.getX() + (minecraft.level.getRandom().nextDouble() - 0.5D) * 0.7D;
            double py = player.getY() + 0.6D + minecraft.level.getRandom().nextDouble() * 0.9D;
            double pz = player.getZ() + (minecraft.level.getRandom().nextDouble() - 0.5D) * 0.7D;
            minecraft.level.addParticle(ParticleTypes.WAX_ON, px, py, pz, 0.0D, 0.02D, 0.0D);
        }
    }

    private static void onRenderPlayerPre(RenderPlayerEvent.Pre<?> event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(event.getRenderState().id);
        if (!(entity instanceof Player player)) {
            return;
        }
        PlayerModel model = event.getRenderer().getModel();
        boolean praying = player.isUsingItem() && player.getUseItem().is(EarthTheology.PRAYER_BEADS.get());
        boolean seatedOnPew = player.getVehicle() instanceof PewSeatEntity;
        if (praying) {
            float pulse = Mth.sin((player.tickCount + event.getPartialTick()) * 0.18F);
            model.rightArm.xRot = -1.05F - pulse * 0.08F;
            model.leftArm.xRot = -1.05F - pulse * 0.08F;
            model.rightArm.yRot = -0.38F;
            model.leftArm.yRot = 0.38F;
            model.rightArm.zRot = 0.12F;
            model.leftArm.zRot = -0.12F;
            model.head.xRot = Math.max(model.head.xRot, 0.28F);
        } else if (seatedOnPew) {
            model.rightArm.xRot = -0.52F;
            model.leftArm.xRot = -0.52F;
            model.rightArm.yRot = -0.22F;
            model.leftArm.yRot = 0.22F;
        }
    }

    private static void renderPietyHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }
        boolean praying = player.isUsingItem() && player.getUseItem().is(EarthTheology.PRAYER_BEADS.get());
        boolean seatedOnPew = player.getVehicle() instanceof PewSeatEntity;
        MobEffectInstance blessed = player.getEffect(EarthTheology.BLESSED);
        MobEffectInstance serenity = player.getEffect(EarthTheology.SERENITY);
        boolean holdingSacred = isTheologyItem(player.getMainHandItem()) || isTheologyItem(player.getOffhandItem());
        if (!praying && !seatedOnPew && blessed == null && serenity == null && !holdingSacred) {
            return;
        }
        Font font = minecraft.font;
        int piety = TheologyMath.clampPiety(player.getData(EarthTheology.PIETY.get()).value());
        int x = 8;
        int y = 8;
        int width = 148;
        int height = praying ? 44 : 34;
        graphics.fill(x, y, x + width, y + height, 0xD8C4A042);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xCC181410);

        Component pietyText = Component.translatable("hud.earth_theology.piety", piety, TheologyMath.PIETY_MAX);
        graphics.text(font, pietyText, x + 6, y + 5, 0xFFF5E6C4, false);

        int barX = x + 6;
        int barY = y + 16;
        int barW = width - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF3A3124);
        int fillW = Math.round(barW * (piety / (float) TheologyMath.PIETY_MAX));
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + 3, 0xFFE5C158);
        }

        Component subLine;
        if (praying) {
            int elapsed = EarthTheology.PRAYER_BEADS.get().getUseDuration(player.getUseItem(), player)
                    - player.getUseItemRemainingTicks();
            float progress = TheologyMath.computePrayerProgress(elapsed, TheologyMath.PRAYER_TICKS);
            int pct = Math.round(progress * 100.0F);
            subLine = Component.translatable("hud.earth_theology.praying", pct);
            int pBarY = y + 34;
            graphics.fill(barX, pBarY, barX + barW, pBarY + 4, 0xFF2B3530);
            graphics.fill(barX, pBarY, barX + Math.max(1, Math.round(barW * progress)), pBarY + 4, 0xFF8BE8B0);
        } else if (blessed != null || serenity != null) {
            int ticks = Math.max(blessed != null ? blessed.getDuration() : 0,
                    serenity != null ? serenity.getDuration() : 0);
            int secs = Math.max(1, (ticks + 19) / 20);
            subLine = Component.translatable("hud.earth_theology.grace", secs);
        } else {
            subLine = Component.translatable("hud.earth_theology.hint", OPEN_THEOLOGY_KEY.getTranslatedKeyMessage());
        }
        graphics.text(font, subLine, x + 6, y + 22, 0xFFD8CBB0, false);
    }

    private static boolean isTheologyItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && EarthTheology.MODID.equals(id.getNamespace());
    }

    private static final class SeatRenderer extends EntityRenderer<PewSeatEntity, EntityRenderState> {
        SeatRenderer(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.0F;
            this.shadowStrength = 0.0F;
        }

        @Override
        public EntityRenderState createRenderState() {
            return new EntityRenderState();
        }
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !EarthTheology.MODID.equals(id.getNamespace())) return;

        switch (id.getPath()) {
            case "shrine_altar" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.shrine_altar").withStyle(ChatFormatting.GOLD));
            case "offering_tray" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.offering_tray").withStyle(ChatFormatting.YELLOW));
            case "scripture_lectern" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.scripture_lectern").withStyle(ChatFormatting.AQUA));
            case "censer" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.censer").withStyle(ChatFormatting.GOLD));
            case "reliquary" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.reliquary").withStyle(ChatFormatting.LIGHT_PURPLE));
            case "ward_stone" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.ward_stone").withStyle(ChatFormatting.AQUA));
            case "prayer_candle" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.prayer_candle").withStyle(ChatFormatting.YELLOW));
            case "pew" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.pew").withStyle(ChatFormatting.GRAY));
            case "temple_keystone" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.temple_keystone").withStyle(ChatFormatting.GOLD));
            case "covenant_obelisk" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.covenant_obelisk").withStyle(ChatFormatting.GOLD));
            case "abyssal_tide_brazier" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.abyssal_tide_brazier").withStyle(ChatFormatting.AQUA));
            case "heresy_rift_anchor" -> event.getToolTip().add(Component.translatable("tooltip.earth_theology.heresy_rift_anchor").withStyle(ChatFormatting.LIGHT_PURPLE));
            default -> {}
        }
    }

    /**
     * Vanilla+ Shrine Altar Screen (v0.9.5):
     * - Displays live Sanctum, Piety, Temple status, active facilities, and Holy Water consecration slots.
     * - Includes a click-to-toggle [?] side panel with 16x16 real item icons (default CLOSED = zero auto-popup)
     *   covering all 7 Pantheon consecration rituals and all 30 packaged Theology items.
     */
    public static final class TheologyAltarScreen extends AbstractContainerScreen<TheologyAltarMenu> {
        private static final int GUIDE_W = 136;
        private static final int ROWS_PER_PAGE = 5;

        private boolean guideOpen = false;
        private boolean consecrationOnly = false;
        private int guidePage = 0;

        private Button guideToggleBtn;
        private Button guideModeBtn;
        private Button guidePrevBtn;
        private Button guideNextBtn;

        public TheologyAltarScreen(TheologyAltarMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, 176, 174);
            this.inventoryLabelY = 80;
        }

        @Override
        protected void init() {
            super.init();
            this.guideToggleBtn = this.addRenderableWidget(Button.builder(Component.literal("?"), btn -> {
                this.guideOpen = !this.guideOpen;
                this.guidePage = 0;
                refreshGuideButtons();
            }).bounds(this.leftPos + 156, this.topPos + 5, 14, 14).build());

            int gx = this.leftPos + this.imageWidth + 4;
            this.guideModeBtn = this.addRenderableWidget(Button.builder(modeLabel(), btn -> {
                this.consecrationOnly = !this.consecrationOnly;
                this.guidePage = 0;
                refreshGuideButtons();
            }).bounds(gx + 6, this.topPos + 18, 72, 14).build());

            this.guidePrevBtn = this.addRenderableWidget(Button.builder(Component.literal("<"), btn -> {
                if (this.guidePage > 0) this.guidePage--;
                refreshGuideButtons();
            }).bounds(gx + 84, this.topPos + 18, 18, 14).build());

            this.guideNextBtn = this.addRenderableWidget(Button.builder(Component.literal(">"), btn -> {
                int maxPage = Math.max(0, (activeGuideEntries().size() - 1) / ROWS_PER_PAGE);
                if (this.guidePage < maxPage) this.guidePage++;
                refreshGuideButtons();
            }).bounds(gx + 106, this.topPos + 18, 18, 14).build());

            refreshGuideButtons();
        }

        private List<TheologyDeviceMechanics.GuideEntry> activeGuideEntries() {
            return this.consecrationOnly
                    ? TheologyDeviceMechanics.consecrationGuideEntries()
                    : TheologyDeviceMechanics.guideEntries();
        }

        private Component modeLabel() {
            return Component.translatable(this.consecrationOnly
                    ? "gui.earth_theology.guide.mode_consecration"
                    : "gui.earth_theology.guide.mode_all");
        }

        private void refreshGuideButtons() {
            int maxPage = Math.max(0, (activeGuideEntries().size() - 1) / ROWS_PER_PAGE);
            if (this.guidePage > maxPage) this.guidePage = maxPage;
            this.guideModeBtn.visible = this.guideOpen;
            this.guidePrevBtn.visible = this.guideOpen;
            this.guideNextBtn.visible = this.guideOpen;
            this.guideModeBtn.setMessage(modeLabel());
            this.guidePrevBtn.active = this.guidePage > 0;
            this.guideNextBtn.active = this.guidePage < maxPage;
        }

        private static ItemStack iconFor(String itemId) {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
            return (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item, 1);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractBackground(g, mouseX, mouseY, delta);
            int x = this.leftPos;
            int y = this.topPos;

            // Main Vanilla+ sacred stone & gold frame
            g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF3F3629);
            g.fill(x + 1, y + 1, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFFC6C6C6);
            g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 21, 0xFF2B241B);
            g.fill(x + 2, y + 21, x + this.imageWidth - 2, y + 22, 0xFFC4A042);

            // Inner ritual chamber panel
            g.fill(x + 6, y + 25, x + 170, y + 77, 0xFF241F18);
            g.fill(x + 7, y + 26, x + 169, y + 76, 0xFF332C22);

            // Sanctum vertical gauge (left side: x+12..22, y+30..70)
            g.fill(x + 12, y + 30, x + 22, y + 70, 0xFF1A1612);
            int sanctum = Math.min(100, Math.max(0, this.menu.sanctum()));
            int sFill = Math.round(38.0F * (sanctum / 100.0F));
            if (sFill > 0) {
                int sColor = sanctum >= TheologyDeviceMechanics.ALTAR_MIN_SANCTUM ? 0xFFE5C158 : 0xFFC05848;
                g.fill(x + 13, y + 69 - sFill, x + 21, y + 69, sColor);
            }

            // Piety vertical gauge (x+26..36, y+30..70)
            g.fill(x + 26, y + 30, x + 36, y + 70, 0xFF1A1612);
            int piety = Math.min(TheologyMath.PIETY_MAX, Math.max(0, this.menu.piety()));
            int pFill = Math.round(38.0F * (piety / (float) TheologyMath.PIETY_MAX));
            if (pFill > 0) {
                g.fill(x + 27, y + 69 - pFill, x + 35, y + 69, 0xFF63D0E8);
            }

            // Draw slot recesses for the 3 altar slots
            drawSlotBox(g, x + 43, y + 33);
            drawSlotBox(g, x + 43, y + 55);
            drawSlotBox(g, x + 115, y + 44);

            // Progress arrow bar (x+68..108, y+48..57)
            g.fill(x + 68, y + 48, x + 108, y + 57, 0xFF1B1712);
            int progW = this.menu.scaledProgress(38);
            if (progW > 0) {
                g.fill(x + 69, y + 49, x + 69 + progW, y + 56, 0xFFE8C65B);
            }

            // Player inventory slot recesses
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 9; c++) {
                    drawSlotBox(g, x + 7 + c * 18, y + 91 + r * 18);
                }
            }
            for (int c = 0; c < 9; c++) {
                drawSlotBox(g, x + 7 + c * 18, y + 149);
            }

            // Side-docked [?] 16x16 Visual Guide panel (default closed)
            if (this.guideOpen) {
                int gx = x + this.imageWidth + 4;
                g.fill(gx, y, gx + GUIDE_W, y + this.imageHeight, 0xFF3F3629);
                g.fill(gx + 1, y + 1, gx + GUIDE_W - 1, y + this.imageHeight - 1, 0xFF211C16);
                g.fill(gx + 2, y + 2, gx + GUIDE_W - 2, y + 15, 0xFF2F271C);

                List<TheologyDeviceMechanics.GuideEntry> entries = activeGuideEntries();
                int start = this.guidePage * ROWS_PER_PAGE;
                int end = Math.min(entries.size(), start + ROWS_PER_PAGE);
                for (int i = start; i < end; i++) {
                    int row = i - start;
                    int ry = y + 37 + row * 25;
                    TheologyDeviceMechanics.GuideEntry e = entries.get(i);
                    g.fill(gx + 5, ry, gx + GUIDE_W - 5, ry + 22, 0xFF2C251C);
                    g.fill(gx + 6, ry + 1, gx + GUIDE_W - 6, ry + 21, 0xFF383024);

                    // 3 real 16x16 item icons: Input -> Station -> Output
                    g.item(iconFor(e.inputItemId()), gx + 10, ry + 3);
                    g.text(this.font, ">", gx + 31, ry + 7, 0xFFD8B85C, false);
                    g.item(iconFor(e.stationItemId()), gx + 42, ry + 3);
                    g.text(this.font, "=", gx + 63, ry + 7, 0xFF8BE0F0, false);
                    g.item(iconFor(e.outputItemId()), gx + 75, ry + 3);

                    String tag = e.isConsecration() ? "★" : "•";
                    g.text(this.font, tag, gx + 114, ry + 7, e.isConsecration() ? 0xFFFFD866 : 0xFFB8B0A0, false);
                }
            }
        }

        private static void drawSlotBox(GuiGraphicsExtractor g, int sx, int sy) {
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
            g.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
        }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
            g.text(this.font, this.title, 8, 8, 0xFFF5E6C4, false);
            g.text(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFF404040, false);

            // Live telemetry inside chamber header
            Component statusComp = Component.translatable(TheologyDeviceMechanics.statusLangKey(this.menu.statusCode()));
            int statusColor = (this.menu.statusCode() == TheologyDeviceMechanics.STATUS_SANCTUM_LOW
                    || this.menu.statusCode() == TheologyDeviceMechanics.STATUS_DESECRATED
                    || this.menu.statusCode() == TheologyDeviceMechanics.STATUS_ALTAR_CONFLICT)
                    ? 0xFFFF8877 : 0xFFEED27A;
            g.text(this.font, statusComp, 66, 30, statusColor, false);

            Component metrics = Component.translatable("gui.earth_theology.altar.metrics",
                    this.menu.sanctum(), this.menu.litFacilities());
            g.text(this.font, metrics, 66, 64, 0xFFD8CBB0, false);

            if (this.guideOpen) {
                int gx = this.imageWidth + 4;
                int totalPages = Math.max(1, (activeGuideEntries().size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
                Component gTitle = Component.translatable("gui.earth_theology.guide.title", this.guidePage + 1, totalPages);
                g.text(this.font, gTitle, gx + 6, 5, 0xFFF5E6C4, false);
            }
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            super.extractRenderState(g, mouseX, mouseY, partialTick);
            int x = this.leftPos;
            int y = this.topPos;

            // Contextual hover tooltips
            if (isInRect(mouseX, mouseY, x + 12, y + 30, 10, 40)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_theology.tooltip.sanctum", this.menu.sanctum(),
                                TheologyDeviceMechanics.ALTAR_MIN_SANCTUM).withStyle(ChatFormatting.GOLD),
                        Component.translatable(this.menu.templeFormed()
                                ? "theology.earth_theology.altar.temple_yes"
                                : "theology.earth_theology.altar.temple_no").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            } else if (isInRect(mouseX, mouseY, x + 26, y + 30, 10, 40)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("hud.earth_theology.piety", this.menu.piety(), TheologyMath.PIETY_MAX).withStyle(ChatFormatting.AQUA)
                ), mouseX, mouseY);
            } else if (isInRect(mouseX, mouseY, x + 68, y + 48, 40, 9)) {
                int pct = Math.round(100.0F * this.menu.progress() / Math.max(1.0F, this.menu.maxProgress()));
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_theology.tooltip.progress", pct).withStyle(ChatFormatting.GOLD),
                        Component.translatable("gui.earth_theology.tooltip.hopper_hint").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            } else if (isInRect(mouseX, mouseY, x + 156, y + 5, 14, 14)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_theology.guide.button_tip").withStyle(ChatFormatting.GOLD),
                        Component.translatable("gui.earth_theology.guide.button_sub").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            } else if (this.hoveredSlot != null && !this.hoveredSlot.hasItem()) {
                if (this.hoveredSlot.index == TheologyAltarMenu.SLOT_INPUT) {
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable("gui.earth_theology.slot.water_bottle").withStyle(ChatFormatting.AQUA)
                    ), mouseX, mouseY);
                } else if (this.hoveredSlot.index == TheologyAltarMenu.SLOT_CATALYST) {
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable("gui.earth_theology.slot.incense_catalyst").withStyle(ChatFormatting.GOLD)
                    ), mouseX, mouseY);
                } else if (this.hoveredSlot.index == TheologyAltarMenu.SLOT_OUTPUT) {
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable("gui.earth_theology.slot.holy_water_out").withStyle(ChatFormatting.YELLOW)
                    ), mouseX, mouseY);
                }
            }

            if (this.guideOpen) {
                renderGuideTooltips(g, mouseX, mouseY);
            }
            this.extractTooltip(g, mouseX, mouseY);
        }

        private void renderGuideTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
            int gx = this.leftPos + this.imageWidth + 4;
            int y = this.topPos;
            List<TheologyDeviceMechanics.GuideEntry> entries = activeGuideEntries();
            int start = this.guidePage * ROWS_PER_PAGE;
            int end = Math.min(entries.size(), start + ROWS_PER_PAGE);
            for (int i = start; i < end; i++) {
                int row = i - start;
                int ry = y + 37 + row * 25;
                if (isInRect(mouseX, mouseY, gx + 5, ry, GUIDE_W - 10, 22)) {
                    TheologyDeviceMechanics.GuideEntry e = entries.get(i);
                    ItemStack inS = iconFor(e.inputItemId());
                    ItemStack stS = iconFor(e.stationItemId());
                    ItemStack outS = iconFor(e.outputItemId());
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable(e.titleKey()).withStyle(ChatFormatting.GOLD),
                            Component.literal("• ").append(inS.getHoverName()).append(" + ").append(stS.getHoverName())
                                    .append(" → ").append(outS.getHoverName()).withStyle(ChatFormatting.AQUA),
                            Component.translatable(e.detailKey()).withStyle(ChatFormatting.GRAY)
                    ), mouseX, mouseY);
                    return;
                }
            }
        }

        private static boolean isInRect(int mx, int my, int x, int y, int w, int h) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }
}
