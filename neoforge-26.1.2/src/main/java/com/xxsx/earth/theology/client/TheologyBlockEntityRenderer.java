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
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Refined Live 3D BlockEntityRenderer for Earth: Theology sacred furniture & altars:
 * - Offering Tray: renders all 4 stored offerings cleanly in a 2x2 sacred plate arrangement
 * - Scripture Lectern: orients resting scroll along horizontal block FACING
 * - Reliquary / Shrine Altar / Censer: floating holy rotation with frustum-safe bounding box
 */
public final class TheologyBlockEntityRenderer<T extends BlockEntity>
        implements BlockEntityRenderer<T, TheologyBlockEntityRenderer.TheoRenderState> {

    private static final int FULLBRIGHT = 0x00F000F0;
    private final ItemModelResolver itemModelResolver;

    public TheologyBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemModelResolver = ctx.itemModelResolver();
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(0.5D, 1.25D, 0.5D);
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
        state.isTray = false;
        state.isLectern = false;
        state.facingYaw = 0.0F;
        state.trayCount = 0;
        state.item.clear();
        for (ItemStackRenderState s : state.traySlots) s.clear();

        if (be.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction dir = be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            state.facingYaw = -dir.toYRot();
        }

        ItemStack stack = ItemStack.EMPTY;
        if (be instanceof TheologyBlockEntities.ReliquaryBlockEntity rel) {
            stack = rel.relic();
            state.yHeight = 1.04F;
        } else if (be instanceof TheologyBlockEntities.ScriptureLecternBlockEntity lec) {
            stack = lec.scroll();
            state.yHeight = 0.94F;
            state.glow = false;
            state.isLectern = true;
        } else if (be instanceof TheologyBlockEntities.OfferingTrayBlockEntity tray) {
            state.isTray = true;
            state.glow = false;
            int idx = 0;
            for (int i = 0; i < tray.getContainerSize() && idx < 4; i++) {
                ItemStack s = tray.getItem(i);
                if (!s.isEmpty()) {
                    itemModelResolver.updateForTopItem(state.traySlots[idx], s, ItemDisplayContext.FIXED, be.getLevel(), null, i);
                    idx++;
                }
            }
            state.trayCount = idx;
            return;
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
        if (state.isTray) {
            float[][] offsets = { {-0.14F, -0.14F}, {0.14F, -0.14F}, {-0.14F, 0.14F}, {0.14F, 0.14F} };
            for (int i = 0; i < state.trayCount; i++) {
                poseStack.pushPose();
                poseStack.translate(0.5F + offsets[i][0], 0.34F, 0.5F + offsets[i][1]);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.scale(0.24F, 0.24F, 0.24F);
                state.traySlots[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
            return;
        }
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        if (state.isLectern) {
            poseStack.translate(0.5F, state.yHeight, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.facingYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(62.0F));
            poseStack.scale(0.42F, 0.42F, 0.42F);
        } else {
            float bob = Mth.sin(state.animTime * 0.08F) * 0.035F;
            poseStack.translate(0.5F, state.yHeight + bob, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees((state.animTime * 2.2F) % 360.0F));
            poseStack.scale(0.36F, 0.36F, 0.36F);
        }
        state.item.submit(poseStack, collector, state.glow ? FULLBRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static final class TheoRenderState extends BlockEntityRenderState {
        public float animTime;
        public float yHeight;
        public boolean glow;
        public boolean isTray;
        public boolean isLectern;
        public float facingYaw;
        public int trayCount;
        public final ItemStackRenderState item = new ItemStackRenderState();
        public final ItemStackRenderState[] traySlots = {
            new ItemStackRenderState(), new ItemStackRenderState(),
            new ItemStackRenderState(), new ItemStackRenderState()
        };
    }
}
