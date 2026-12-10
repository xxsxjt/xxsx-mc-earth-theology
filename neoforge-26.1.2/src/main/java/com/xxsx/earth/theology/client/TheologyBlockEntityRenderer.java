package com.xxsx.earth.theology.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xxsx.earth.theology.TheologyBlockEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Live 3D BlockEntityRenderer for Earth: Theology sacred furniture & altars.
 */
public final class TheologyBlockEntityRenderer<T extends BlockEntity>
        implements BlockEntityRenderer<T, TheologyBlockEntityRenderer.TheoRenderState> {

    private static final int FULLBRIGHT = 0x00F000F0;
    private final ItemModelResolver itemModelResolver;

    public TheologyBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemModelResolver = ctx.itemModelResolver();
    }

    @Override
    public TheoRenderState createRenderState() {
        return new TheoRenderState();
    }

    @Override
    public void extractRenderState(T be, TheoRenderState state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, state, crumbling);
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        state.animTime = gameTime + partialTick;
        state.yHeight = 1.05F;
        state.glow = true;
        state.item.clear();

        ItemStack stack = ItemStack.EMPTY;
        if (be instanceof TheologyBlockEntities.ReliquaryBlockEntity rel) {
            stack = rel.relic();
            state.yHeight = 1.04F;
        } else if (be instanceof TheologyBlockEntities.ScriptureLecternBlockEntity lec) {
            stack = lec.scroll();
            state.yHeight = 0.96F;
            state.glow = false;
        } else if (be instanceof TheologyBlockEntities.OfferingTrayBlockEntity tray) {
            for (int i = 0; i < tray.getContainerSize(); i++) {
                if (!tray.getItem(i).isEmpty()) { stack = tray.getItem(i); break; }
            }
            state.yHeight = 0.42F;
            state.glow = false;
        } else if (be instanceof TheologyBlockEntities.CenserBlockEntity censer) {
            stack = censer.incenseStack();
            state.yHeight = 0.88F;
        } else if (be instanceof TheologyBlockEntities.ShrineAltarBlockEntity) {
            stack = new ItemStack(Items.GOLD_INGOT);
            state.yHeight = 1.12F;
        }
        if (!stack.isEmpty()) {
            itemModelResolver.updateForTopItem(state.item, stack, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        }
    }

    @Override
    public void submit(TheoRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        float bob = Mth.sin(state.animTime * 0.08F) * 0.035F;
        poseStack.translate(0.5F, state.yHeight + bob, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees((state.animTime * 2.2F) % 360.0F));
        poseStack.scale(0.36F, 0.36F, 0.36F);
        state.item.submit(poseStack, collector, state.glow ? FULLBRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static final class TheoRenderState extends BlockEntityRenderState {
        public float animTime;
        public float yHeight;
        public boolean glow;
        public final ItemStackRenderState item = new ItemStackRenderState();
    }
}
