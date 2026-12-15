package lastbastion.core.grind.client;

import com.mojang.blaze3d.systems.RenderSystem;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import lastbastion.core.grind.ForgeCalc;
import lastbastion.core.grind.ForgeHammerItem;
import lastbastion.core.grind.ForgeLook;
import lastbastion.core.grind.ForgeTableBlockEntity;
import lastbastion.core.grind.HammerTier;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** MF ForgingHudOverlay 1:1 (offsets, colours, bar, icons); the quality badge is the +N badge, the multiplier the +N damage bonus. */
public class ForgeHud implements LayeredDraw.Layer {
    private float smoothEnh = 0.0F;
    private float hudAlpha = 0.0F;
    @Nullable
    private BlockPos lastTablePos = null;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            hudAlpha = 0.0F;
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        int screenWidth = g.guiWidth();
        int screenHeight = g.guiHeight();
        ForgeTableBlockEntity activeTable = null;
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(bh.getBlockPos()) instanceof ForgeTableBlockEntity be
                && !be.getTargetPreview().isEmpty() && be.getFinishingTicks() == 0) {
            activeTable = be;
            lastTablePos = bh.getBlockPos();
        }
        float targetAlpha = activeTable != null ? 1.0F : 0.0F;
        hudAlpha = Mth.lerp(0.22F, hudAlpha, targetAlpha);
        if (hudAlpha < 0.03F) {
            hudAlpha = 0.0F;
            return;
        }
        ForgeTableBlockEntity be = activeTable;
        if (be == null && lastTablePos != null && mc.level.getBlockEntity(lastTablePos) instanceof ForgeTableBlockEntity c && !c.getTargetPreview().isEmpty()) be = c;
        if (be == null) return;
        ItemStack preview = be.getTargetPreview();
        if (preview.isEmpty() || be.getFinishingTicks() > 0) return;
        Font font = mc.font;
        int centerX = screenWidth / 2;
        float slideOffsetY = (1.0F - hudAlpha) * 3.5F;
        int hitTicks = be.getClientHitAnimTicks();
        float hitBounceY = 0.0F;
        if (hitTicks > 0) {
            float progress = (hitTicks - partialTick) / 14.0F;
            hitBounceY = Mth.sin(progress * (float) Math.PI * 2.5F) * progress * 2.2F;
        }
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, hudAlpha);
        g.pose().pushPose();
        g.pose().translate(0.0F, slideOffsetY + hitBounceY, 0.0F);
        if (!be.isForgingStarted()) {
            int readyY = screenHeight - 94;
            MutableComponent readyLine = Component.translatable("hud.lastbastion_core.forge.ready_prefix").withStyle(ChatFormatting.GOLD)
                    .append(preview.getHoverName().copy().withStyle(ChatFormatting.WHITE));
            if (!be.isHammerRecipe()) {
                int lv = GearApi.get(preview).level();
                GearData.Level row = GearApi.data().grind().level(lv);
                readyLine.append(Component.literal(" ").append(ForgeLook.badge(lv)));
                if (lv >= WeaponData.MAX_LEVEL) {
                    readyLine.append(Component.translatable("hud.lastbastion_core.forge.ready_max").withStyle(ChatFormatting.RED));
                } else if (row != null) {
                    boolean ok = be.feeOk(row);
                    readyLine.append(Component.translatable("hud.lastbastion_core.forge.ready_fee", ForgeTableBlockEntity.feeText(row)).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
            }
            // the hint goes on its own line (like MF): one line with the fee ran off small screens
            Component hint = Component.translatable("hud.lastbastion_core.forge.ready_hint").withStyle(ChatFormatting.GRAY);
            int w = Math.max(font.width(readyLine), font.width(hint)) + 20;
            int x0 = centerX - w / 2;
            drawBeveledAnvilPlate(g, x0, readyY - 4, w, 27, ForgeLook.RARE, false);
            g.drawString(font, readyLine, centerX - font.width(readyLine) / 2, readyY, applyAlpha(0xFFFFFF), true);
            g.drawString(font, hint, centerX - font.width(hint) / 2, readyY + 11, applyAlpha(0xFFFFFF), true);
        } else {
            int panelW = 218;
            int panelH = 48;
            int panelX = centerX - panelW / 2;
            int panelY = screenHeight - 124;
            ItemStack held = mc.player.getMainHandItem();
            HammerTier previewTier = held.getItem() instanceof ForgeHammerItem h ? h.tier() : HammerTier.IRON;
            ForgeCalc.Stone stone = ForgeCalc.Stone.of(mc.player.getOffhandItem());
            int lv = be.getForgeLevel();
            int look = ForgeLook.of(lv);
            int enh = be.getEnhancement();
            GearData.WeaponClass wc = GearApi.weaponClass(preview);
            int multPct = (int) Math.round(wc == null ? 0 : wc.percentAt(lv));
            int cracks = be.getCracks();
            int maxCracks = be.getMaxCracksAllowed();
            int quenchLeft = Math.max(0, be.getMaxQuenchLimit() - be.getQuenchCount());
            ForgeCalc.Odds dist = ForgeCalc.odds(GearApi.data().grind(), lv, enh, previewTier, be.isQuenchedBuffActive(), stone);
            smoothEnh = Mth.lerp(0.22F, smoothEnh, (float) enh);
            drawBeveledAnvilPlate(g, panelX, panelY, panelW, panelH, look, enh >= 85);
            int iconBoxX = panelX + 6;
            int iconBoxY = panelY + (panelH - 22) / 2;
            drawRecessedItemSlot(g, iconBoxX, iconBoxY, 22, look);
            g.renderItem(preview, iconBoxX + 3, iconBoxY + 3);
            int contentX = panelX + 33;
            int contentW = panelW - 40;
            MutableComponent badge = look == ForgeLook.UNKNOWN ? ForgeLook.shimmer(ForgeLook.badge(lv).getString(), true) : ForgeLook.badge(lv);
            MutableComponent leftHeader = badge.append(Component.literal(" +" + multPct + "%").withStyle(ChatFormatting.GOLD));
            if (stone == ForgeCalc.Stone.ICE) leftHeader.append(Component.translatable("hud.lastbastion_core.forge.ice_stone_tag").withStyle(ChatFormatting.AQUA));
            else if (stone == ForgeCalc.Stone.FIRE) leftHeader.append(Component.translatable("hud.lastbastion_core.forge.fire_stone_tag").withStyle(ChatFormatting.GOLD));
            g.drawString(font, leftHeader, contentX, panelY + 5, applyAlpha(0xFFFFFF), true);
            drawGraphicalIcons(g, panelX + panelW - 7, panelY + 5, cracks, maxCracks, quenchLeft, be.getMaxQuenchLimit(), be.isQuenchedBuffActive());
            drawCylindricalProgressBar(g, font, contentX, panelY + 16, contentW, 9, enh, smoothEnh);
            MutableComponent bottomLine;
            if (lv >= WeaponData.MAX_LEVEL) {
                bottomLine = Component.translatable("hud.lastbastion_core.forge.max_finalize").withStyle(ChatFormatting.GOLD);
            } else {
                int crackPct = (int) Math.round(dist.crack() * 100.0);
                bottomLine = Component.translatable("hud.lastbastion_core.forge.prob_great", Math.round(dist.great() * 100.0)).withStyle(ChatFormatting.GOLD)
                        .append(Component.translatable("hud.lastbastion_core.forge.prob_success", Math.round(dist.up() * 100.0)).withStyle(ChatFormatting.GREEN))
                        .append(Component.translatable("hud.lastbastion_core.forge.prob_maintain", Math.round(dist.hold() * 100.0)).withStyle(ChatFormatting.GRAY))
                        .append(Component.translatable("hud.lastbastion_core.forge.prob_loss", Math.round(dist.down() * 100.0)).withStyle(ChatFormatting.GOLD))
                        .append(Component.translatable("hud.lastbastion_core.forge.prob_crack", crackPct).withStyle(crackPct == 0 ? ChatFormatting.AQUA : ChatFormatting.RED));
            }
            g.pose().pushPose();
            g.pose().translate(contentX + contentW / 2.0F, panelY + 29.0F, 0.0F);
            g.pose().scale(0.76F, 0.76F, 1.0F);
            g.drawString(font, bottomLine, -font.width(bottomLine) / 2, 0, applyAlpha(0xFFFFFF), true);
            g.pose().popPose();
            // the fee of the current level: paid once per session, the first time the session reaches that level
            if (lv < WeaponData.MAX_LEVEL) {
                MutableComponent feeLine = feeLine(be, lv);
                g.pose().pushPose();
                g.pose().translate(contentX + contentW / 2.0F, panelY + 38.0F, 0.0F);
                g.pose().scale(0.76F, 0.76F, 1.0F);
                g.drawString(font, feeLine, -font.width(feeLine) / 2, 0, applyAlpha(0xFFFFFF), true);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** "Fee +N: 6 x Ring 2 material" in green (paid), yellow (on the table, paid at the next strike) or red (missing, strikes blocked). */
    private static MutableComponent feeLine(ForgeTableBlockEntity be, int lv) {
        int due = be.getPaidLevel() + 1;
        if (lv < due) {
            GearData.Level row = GearApi.data().grind().level(lv);
            if (row == null || row.fee().isEmpty()) return Component.translatable("hud.lastbastion_core.forge.fee_none", lv).withStyle(ChatFormatting.GRAY);
            return Component.translatable("hud.lastbastion_core.forge.fee_paid", lv, ForgeTableBlockEntity.feeText(row)).withStyle(ChatFormatting.GREEN);
        }
        GearData.Level row = GearApi.data().grind().level(due);
        if (row == null || row.fee().isEmpty()) return Component.translatable("hud.lastbastion_core.forge.fee_none", due).withStyle(ChatFormatting.GRAY);
        boolean ok = be.feeOk(row);
        return Component.translatable(ok ? "hud.lastbastion_core.forge.fee_ready" : "hud.lastbastion_core.forge.fee_missing", due, ForgeTableBlockEntity.feeText(row))
                .withStyle(ok ? ChatFormatting.YELLOW : ChatFormatting.RED);
    }

    private void drawCylindricalProgressBar(GuiGraphics g, Font font, int x, int y, int w, int h, int enh, float smoothVal) {
        g.fill(x - 1, y - 1, x + w + 1, y, applyAlpha(-16316663));
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, applyAlpha(-13356740));
        g.fill(x - 1, y, x, y + h, applyAlpha(-16316663));
        g.fill(x + w, y, x + w + 1, y + h, applyAlpha(-13356740));
        g.fillGradient(x, y, x + w, y + h, applyAlpha(-15987953), applyAlpha(-15396070));
        int fillW = Mth.clamp(Math.round(smoothVal / 100.0F * w), 0, w);
        if (fillW > 0) {
            int hi;
            int core;
            int shadow;
            if (enh >= 82) {
                hi = -30091;
                core = -2541527;
                shadow = -8578800;
            } else if (enh >= 55) {
                hi = -8315;
                core = -2060007;
                shadow = -7909880;
            } else {
                hi = -8591195;
                core = -14112677;
                shadow = -15509202;
            }
            g.fill(x, y, x + fillW, y + 1, applyAlpha(core));
            g.fill(x, y + 1, x + fillW, y + 3, applyAlpha(hi));
            g.fill(x, y + 3, x + fillW, y + h - 2, applyAlpha(core));
            g.fill(x, y + h - 2, x + fillW, y + h, applyAlpha(shadow));
        }
        for (int mark : new int[]{25, 50, 75, 85}) {
            int mx = x + mark * w / 100;
            g.fill(mx, y + 1, mx + 1, y + h - 1, applyAlpha(mark == 85 ? -1996532395 : 822083583));
        }
        int cursorX = Mth.clamp(x + fillW, x, x + w - 1);
        g.fill(cursorX - 1, y - 1, cursorX + 2, y + h + 1, applyAlpha(-1442840576));
        g.fill(cursorX, y - 1, cursorX + 1, y + h + 1, applyAlpha(-3132));
        String enhText = Component.translatable("hud.lastbastion_core.forge.enhancement", enh).getString();
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0F, y + 1.5F, 0.0F);
        g.pose().scale(0.74F, 0.74F, 1.0F);
        g.drawString(font, enhText, -font.width(enhText) / 2, 0, applyAlpha(16119285), true);
        g.pose().popPose();
    }

    private void drawBeveledAnvilPlate(GuiGraphics g, int x, int y, int w, int h, int look, boolean highHeat) {
        long ms = Util.getMillis();
        int gemColor = 0xFF000000 | ForgeLook.rgb(look);
        int frameLight;
        int frameMid;
        int frameDark;
        if (look <= 1) {
            frameLight = -8749691;
            frameMid = -11512999;
            frameDark = -13816013;
        } else if (look <= 3) {
            frameLight = -2508692;
            frameMid = -6390986;
            frameDark = -11058919;
        } else {
            frameLight = -664436;
            frameMid = -3696334;
            frameDark = -9548014;
        }
        if (look == ForgeLook.UNKNOWN) {
            float pulse = 0.5F + 0.5F * Mth.sin(ms / 240.0F);
            gemColor = lerpArgb(-55221, -8336, pulse);
        }
        g.fill(x - 2, y - 1, x + w + 2, y + h + 2, applyAlpha(1426063360));
        g.fill(x - 1, y - 2, x + w + 1, y + h + 1, applyAlpha(1963263240));
        int plateTop = -333833953;
        int plateBot = -334426091;
        if (look >= 3) plateTop = lerpArgb(plateTop, -335544320 | ForgeLook.rgb(look), 0.12F);
        if (highHeat && ms / 260L % 2L == 0L) plateBot = lerpArgb(plateBot, -330690030, 0.35F);
        g.fillGradient(x, y, x + w, y + h, applyAlpha(plateTop), applyAlpha(plateBot));
        g.fill(x + 1, y + 1, x + w - 1, y + 2, applyAlpha(1157627903));
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, applyAlpha(1711276032));
        g.fill(x, y - 1, x + w, y, applyAlpha(frameLight));
        g.fill(x, y + h, x + w, y + h + 1, applyAlpha(frameDark));
        g.fill(x - 1, y, x, y + h, applyAlpha(frameMid));
        g.fill(x + w, y, x + w + 1, y + h, applyAlpha(frameMid));
        int cornerLen = look >= 4 ? 5 : 4;
        g.fill(x - 1, y - 1, x + cornerLen, y, applyAlpha(frameLight));
        g.fill(x - 1, y - 1, x, y + cornerLen, applyAlpha(frameLight));
        g.fill(x, y, x + 2, y + 2, applyAlpha(gemColor));
        g.fill(x + w - cornerLen, y - 1, x + w + 1, y, applyAlpha(frameLight));
        g.fill(x + w, y - 1, x + w + 1, y + cornerLen, applyAlpha(frameLight));
        g.fill(x + w - 2, y, x + w, y + 2, applyAlpha(gemColor));
        g.fill(x - 1, y + h, x + cornerLen, y + h + 1, applyAlpha(frameDark));
        g.fill(x - 1, y + h - cornerLen, x, y + h + 1, applyAlpha(frameMid));
        g.fill(x, y + h - 2, x + 2, y + h, applyAlpha(gemColor));
        g.fill(x + w - cornerLen, y + h, x + w + 1, y + h + 1, applyAlpha(frameDark));
        g.fill(x + w, y + h - cornerLen, x + w + 1, y + h + 1, applyAlpha(frameMid));
        g.fill(x + w - 2, y + h - 2, x + w, y + h, applyAlpha(gemColor));
        if (look >= 4) {
            int midY = y + h / 2;
            g.fill(x - 2, midY - 3, x, midY + 3, applyAlpha(frameMid));
            g.fill(x - 1, midY - 1, x, midY + 1, applyAlpha(gemColor));
            g.fill(x + w, midY - 3, x + w + 2, midY + 3, applyAlpha(frameMid));
            g.fill(x + w, midY - 1, x + w + 1, midY + 1, applyAlpha(gemColor));
        }
    }

    private void drawRecessedItemSlot(GuiGraphics g, int x, int y, int size, int look) {
        g.fill(x, y, x + size, y + 1, applyAlpha(-16251126));
        g.fill(x, y, x + 1, y + size, applyAlpha(-16251126));
        g.fill(x, y + size - 1, x + size, y + size, applyAlpha(-13093824));
        g.fill(x + size - 1, y, x + size, y + size, applyAlpha(-13093824));
        int tint = lerpArgb(-15593449, 0xFF000000 | ForgeLook.rgb(look), 0.2F);
        g.fillGradient(x + 1, y + 1, x + size - 1, y + size - 1, applyAlpha(-15922160), applyAlpha(tint));
    }

    private void drawGraphicalIcons(GuiGraphics g, int rightEdgeX, int y, int cracks, int maxCracks, int quenchLeft, int maxQuench, boolean quenchBuff) {
        int curX = rightEdgeX;
        int displayMaxQuench = Math.min(maxQuench, 8);
        for (int i = 0; i < displayMaxQuench; i++) {
            curX -= 5;
            boolean active = displayMaxQuench - 1 - i < quenchLeft;
            int col = active ? (quenchBuff ? -9373441 : -14116648) : -14276048;
            g.fill(curX + 1, y + 1, curX + 3, y + 3, applyAlpha(col));
            g.fill(curX, y + 3, curX + 4, y + 7, applyAlpha(col));
            if (active) g.fill(curX + 1, y + 3, curX + 2, y + 5, applyAlpha(-1426063361));
        }
        curX -= 5;
        int displayMaxCracks = Math.min(maxCracks, 4);
        for (int i = 0; i < displayMaxCracks; i++) {
            curX -= 7;
            boolean cracked = displayMaxCracks - 1 - i < cracks;
            g.fill(curX, y, curX + 6, y + 7, applyAlpha(cracked ? -1754827 : -11506088));
            g.fill(curX + 1, y + 1, curX + 5, y + 6, applyAlpha(cracked ? -10743792 : -13738952));
            if (cracked) {
                g.fill(curX + 2, y + 1, curX + 3, y + 4, applyAlpha(-12846));
                g.fill(curX + 3, y + 4, curX + 4, y + 6, applyAlpha(-12846));
            }
        }
    }

    private int applyAlpha(int argb) {
        int baseA = argb >>> 24 & 255;
        if (baseA == 0) baseA = 255;
        int outA = Mth.clamp(Math.round(baseA * hudAlpha), 4, 255);
        return outA << 24 | argb & 0xFFFFFF;
    }

    private static int lerpArgb(int c1, int c2, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        int a = (int) ((c1 >>> 24 & 255) + ((c2 >>> 24 & 255) - (c1 >>> 24 & 255)) * t);
        int r = (int) ((c1 >>> 16 & 255) + ((c2 >>> 16 & 255) - (c1 >>> 16 & 255)) * t);
        int g = (int) ((c1 >>> 8 & 255) + ((c2 >>> 8 & 255) - (c1 >>> 8 & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }
}
