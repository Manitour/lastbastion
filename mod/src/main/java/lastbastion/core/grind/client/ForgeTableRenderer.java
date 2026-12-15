package lastbastion.core.grind.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import lastbastion.core.grind.ForgeLook;
import lastbastion.core.grind.ForgeTableBlock;
import lastbastion.core.grind.ForgeTableBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.joml.Matrix4f;

/** MF ForgingTableRenderer 1:1: grid items flat on the plate (orbiting while forging), the spinning preview, rune rings, shockwave, title. */
public class ForgeTableRenderer implements BlockEntityRenderer<ForgeTableBlockEntity> {
    private final ItemRenderer itemRenderer;
    private final Font font;

    public ForgeTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
    }

    @Override
    public void render(ForgeTableBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null) return;
        int blockLight = level.getBrightness(LightLayer.BLOCK, be.getBlockPos().above());
        int skyLight = level.getBrightness(LightLayer.SKY, be.getBlockPos().above());
        int lightAbove = LightTexture.pack(Math.max(blockLight, 12), skyLight);
        float time = level.getGameTime() + partialTick;
        int hitTicks = be.getClientHitAnimTicks();
        float hitProgress = hitTicks > 0 ? (14.0F - (hitTicks - partialTick)) / 14.0F : 0.0F;
        float hitImpact = hitTicks > 0 ? Mth.sin(Mth.clamp(hitProgress, 0.0F, 1.0F) * (float) Math.PI) : 0.0F;
        float conv = be.getConvergence(partialTick);
        Direction facing = be.getBlockState().getOptionalValue(ForgeTableBlock.FACING).orElse(Direction.NORTH);
        NonNullList<ItemStack> grid = be.getGridItems();
        boolean started = be.isForgingStarted();
        int finishingTicks = be.getFinishingTicks();
        boolean skipCenter = be.previewIsCenter();

        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid.get(i);
            if (stack.isEmpty() || (skipCenter && i == ForgeTableBlockEntity.CENTER)) continue;
            int row = i / 3;
            int col = i % 3;
            double[] slotXZ = ForgeTableBlock.getSlotLocalPos(row, col, facing);
            double orbitAngle = time * 0.09 + i * (Math.PI * 2.0 / 9.0);
            double orbitRadius = 0.27 * (1.0 - hitImpact * 0.62);
            double orbitX = 0.5 + Math.cos(orbitAngle) * orbitRadius;
            double orbitZ = 0.5 + Math.sin(orbitAngle) * orbitRadius;
            double finalX = Mth.lerp(conv, slotXZ[0], orbitX);
            double finalZ = Mth.lerp(conv, slotXZ[1], orbitZ);
            double bob = Math.sin(time * 0.08 + i * 0.9) * 0.025;
            double gridY = 1.04 + bob;
            double orbitY = 1.2 + bob - hitImpact * 0.06;
            double finalY = Mth.lerp(conv, gridY, orbitY);
            poseStack.pushPose();
            poseStack.translate(finalX, finalY, finalZ);
            float rotSpeed = Mth.lerp(conv, 1.5F, 4.5F);
            float angle = (time * rotSpeed + i * 40.0F) % 360.0F;
            poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(conv, 65.0F, 25.0F)));
            float scale = Mth.lerp(conv, 0.28F, 0.22F) * (1.0F + hitImpact * 0.2F);
            poseStack.scale(scale, scale, scale);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, lightAbove, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, level, i);
            poseStack.popPose();
        }

        ItemStack preview = be.getTargetPreview();
        if (preview.isEmpty()) return;
        poseStack.pushPose();
        double centerBob = Math.sin(time * 0.1) * 0.035;
        float mainScale;
        double centerY;
        float spinDegrees;
        if (finishingTicks > 0) {
            float fin = Mth.clamp((28.0F - (finishingTicks - partialTick)) / 28.0F, 0.0F, 1.0F);
            centerY = 1.26 + Math.sin(fin * Math.PI * 0.85) * 0.42;
            spinDegrees = time * 4.0F + fin * fin * 920.0F;
            mainScale = 0.55F + Mth.sin(fin * (float) Math.PI) * 0.28F;
        } else {
            centerY = started ? 1.28 + centerBob - hitImpact * 0.08 : 1.22 + centerBob;
            spinDegrees = time * (started ? 3.5F : 1.8F) % 360.0F;
            mainScale = started ? 0.54F : 0.42F;
            if (hitTicks > 0) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(hitImpact * 14.0F));
                mainScale *= 1.0F + hitImpact * 0.25F;
            }
        }
        poseStack.translate(0.5, centerY, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(spinDegrees));
        poseStack.scale(mainScale, mainScale, mainScale);
        int enh = be.getEnhancement();
        int quenchAnim = be.getClientQuenchAnimTicks();
        boolean redHot = started && finishingTicks == 0 && quenchAnim == 0 && enh >= 60 && (enh >= 82 || Math.sin(time * 0.35) > -0.2);
        int overlay = redHot ? OverlayTexture.pack(0.0F, true) : OverlayTexture.NO_OVERLAY;
        itemRenderer.renderStatic(preview, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, overlay, poseStack, bufferSource, level, 99);
        if (redHot && enh >= 80) {
            poseStack.pushPose();
            float pulse = 1.05F + Mth.sin(time * 0.5F) * 0.04F;
            poseStack.scale(pulse, pulse, pulse);
            itemRenderer.renderStatic(preview, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.pack(0.0F, true), poseStack, bufferSource, level, 100);
            poseStack.popPose();
        }
        poseStack.popPose();
        if (started) renderQualityRuneCircle(be, time, hitImpact, poseStack, bufferSource);
        if (be.getClientAscensionTicks() > 0) renderAscensionShockwave(be, partialTick, poseStack, bufferSource);
        renderCompactTitle(be, preview, poseStack, bufferSource);
    }

    private static int[] lookRgb(ForgeTableBlockEntity be, float time) {
        int look = ForgeLook.of(be.getForgeLevel());
        int rgb = ForgeLook.rgb(look);
        int r = rgb >>> 16 & 255, g = rgb >>> 8 & 255, b = rgb & 255;
        if (look == ForgeLook.UNKNOWN) {
            float phase = time * 0.06F % 1.0F;
            if (phase < 0.33F) {
                float t = phase / 0.33F;
                r = 255;
                g = (int) Mth.lerp(t, 215.0F, 70.0F);
                b = (int) Mth.lerp(t, 60.0F, 255.0F);
            } else if (phase < 0.66F) {
                float t = (phase - 0.33F) / 0.33F;
                r = (int) Mth.lerp(t, 255.0F, 70.0F);
                g = (int) Mth.lerp(t, 70.0F, 245.0F);
                b = 255;
            } else {
                float t = (phase - 0.66F) / 0.34F;
                r = (int) Mth.lerp(t, 70.0F, 255.0F);
                g = (int) Mth.lerp(t, 245.0F, 215.0F);
                b = (int) Mth.lerp(t, 255.0F, 60.0F);
            }
        }
        return new int[]{look, r, g, b};
    }

    private void renderQualityRuneCircle(ForgeTableBlockEntity be, float time, float hitImpact, PoseStack poseStack, MultiBufferSource bufferSource) {
        int[] c = lookRgb(be, time);
        if (c[0] < ForgeLook.EPIC) return;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
        float baseRadius = 0.34F + hitImpact * 0.05F;
        int alpha = 150 + (int) (Mth.sin(time * 0.15F) * 35.0F);
        poseStack.pushPose();
        poseStack.translate(0.5, 1.012, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.2F));
        drawFlatPolygonRing(vc, poseStack.last().pose(), 8, baseRadius, 0.018F, c[1], c[2], c[3], alpha);
        poseStack.popPose();
        if (c[0] >= ForgeLook.LEGENDARY) {
            poseStack.pushPose();
            poseStack.translate(0.5, 1.014, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(-time * 3.0F));
            drawFlatPolygonRing(vc, poseStack.last().pose(), 4, baseRadius * 0.78F, 0.015F, 255, 215, 70, alpha);
            poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
            drawFlatPolygonRing(vc, poseStack.last().pose(), 4, baseRadius * 0.78F, 0.015F, c[1], c[2], c[3], alpha);
            poseStack.popPose();
        }
    }

    private void renderAscensionShockwave(ForgeTableBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        int ticks = be.getClientAscensionTicks();
        float progress = Mth.clamp((24.0F - (ticks - partialTick)) / 24.0F, 0.0F, 1.0F);
        float inv = 1.0F - progress;
        int rgb = ForgeLook.rgb(ForgeLook.of(be.getForgeLevel()));
        int r = rgb >>> 16 & 255, g = rgb >>> 8 & 255, b = rgb & 255;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());
        float ringRadius = 0.18F + (1.0F - inv * inv) * 0.98F;
        int ringAlpha = (int) (220.0F * inv);
        if (ringAlpha > 5) {
            poseStack.pushPose();
            poseStack.translate(0.5, 1.03 + progress * 0.12F, 0.5);
            drawFlatPolygonRing(vc, poseStack.last().pose(), 16, ringRadius, 0.045F * inv + 0.01F, r, g, b, ringAlpha);
            drawFlatPolygonRing(vc, poseStack.last().pose(), 16, ringRadius * 0.72F, 0.03F * inv, 255, 230, 110, (int) (ringAlpha * 0.85F));
            poseStack.popPose();
        }
    }

    private static void drawFlatPolygonRing(VertexConsumer vc, Matrix4f mat, int segments, float radius, float thickness, int r, int g, int b, int a) {
        float innerR = Math.max(0.01F, radius - thickness);
        float outerR = radius + thickness;
        for (int i = 0; i < segments; i++) {
            float a1 = (float) (i * Math.PI * 2.0 / segments);
            float a2 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            float cos1 = Mth.cos(a1), sin1 = Mth.sin(a1), cos2 = Mth.cos(a2), sin2 = Mth.sin(a2);
            vc.addVertex(mat, cos1 * innerR, 0.0F, sin1 * innerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos1 * outerR, 0.0F, sin1 * outerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos2 * outerR, 0.0F, sin2 * outerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos2 * innerR, 0.0F, sin2 * innerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos2 * innerR, 0.0F, sin2 * innerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos2 * outerR, 0.0F, sin2 * outerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos1 * outerR, 0.0F, sin1 * outerR).setColor(r, g, b, a);
            vc.addVertex(mat, cos1 * innerR, 0.0F, sin1 * innerR).setColor(r, g, b, a);
        }
    }

    private void renderCompactTitle(ForgeTableBlockEntity be, ItemStack preview, PoseStack poseStack, MultiBufferSource bufferSource) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.distanceToSqr(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 0.5, be.getBlockPos().getZ() + 0.5) > 64.0) return;
        poseStack.pushPose();
        double titleY = be.getFinishingTicks() > 0 ? 1.98 : 1.74;
        poseStack.translate(0.5, titleY, 0.5);
        poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(-0.014F, -0.014F, 0.014F);
        Matrix4f matrix = poseStack.last().pose();
        MutableComponent title;
        if (!be.isForgingStarted()) {
            title = Component.literal("⚒ ").withStyle(ChatFormatting.GOLD).append(preview.getHoverName().copy().withStyle(ChatFormatting.WHITE));
        } else {
            int lv = be.getForgeLevel();
            title = ForgeLook.badge(lv).append(Component.literal(" ")).append(preview.getHoverName().copy().withStyle(ForgeLook.chat(ForgeLook.of(lv))));
        }
        float x = -font.width(title) / 2.0F;
        font.drawInBatch(title, x, 0.0F, 0xFFFFFF, false, matrix, bufferSource, Font.DisplayMode.NORMAL, 0x55000000, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
