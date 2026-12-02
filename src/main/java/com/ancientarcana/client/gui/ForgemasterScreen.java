package com.ancientarcana.client.gui;

import com.ancientarcana.AncientArcana;
import com.ancientarcana.forgemaster.ForgemasterMenu;
import com.ancientarcana.forgemaster.ForgemasterNetwork;
import com.ancientarcana.forgemaster.StartForgePacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * HD 222x252 Ancient Forgemaster Screen:
 * - Sculpted HD stone altar, antique gold trim, dual pedestals, central magic circle & wooden inventory tray
 * - Counter-rotating transparent HD rune rings + animated cyan/gold conduit sparks
 * - Editable custom-name parchment scroll (no ugly vanilla border)
 * - ESC-only manual close (inventory key 'E' blocked); removing the completed scroll from the center slot force-closes
 */
public class ForgemasterScreen extends AbstractContainerScreen<ForgemasterMenu> {
    private static final ResourceLocation FORGE_BG = AncientArcana.id("textures/gui/ancient_forgemaster.png");
    private static final ResourceLocation RING_OUTER = AncientArcana.id("textures/gui/ancient_forgemaster_ring_outer.png");
    private static final ResourceLocation RING_INNER = AncientArcana.id("textures/gui/ancient_forgemaster_ring_inner.png");

    private static final int CIRCLE_CENTER_X = 111;
    private static final int CIRCLE_CENTER_Y = 85;
    private static final int BTN_X = 86;
    private static final int BTN_Y = 125;
    private static final int BTN_W = 50;
    private static final int BTN_H = 13;

    private EditBox nameBox;
    private Button forgeButton;
    private float animTicks = 0.0F;

    public ForgemasterScreen(ForgemasterMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 222;
        this.imageHeight = 252;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        // Clean borderless EditBox sitting directly inside the unrolled parchment banner
        this.nameBox = new EditBox(this.font, x + 62, y + 35, 98, 10, Component.translatable("gui.ancient_arcana.forgemaster.name_hint"));
        this.nameBox.setMaxLength(36);
        this.nameBox.setBordered(false);
        this.nameBox.setTextColor(0x2A1A0E);
        this.nameBox.setTextColorUneditable(0x5E4832);
        this.nameBox.setHint(Component.translatable("gui.ancient_arcana.forgemaster.name_hint"));
        this.addRenderableWidget(this.nameBox);

        // Transparent hitbox button positioned directly over the painted ruby-flanked Forge plaque
        this.forgeButton = new StyledForgeButton(x + BTN_X, y + BTN_Y, BTN_W, BTN_H);
        this.addRenderableWidget(this.forgeButton);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ONLY Escape (256) closes the Forgemaster GUI manually
        if (keyCode == 256) {
            this.onClose();
            return true;
        }
        if (this.nameBox.isFocused()) {
            return this.nameBox.keyPressed(keyCode, scanCode, modifiers);
        }
        // Block the inventory key ('E') from closing the Forgemaster screen
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.nameBox.tick();
        this.nameBox.setEditable(this.menu.isIdle());
        if (this.forgeButton != null) {
            this.forgeButton.active = this.menu.canStartForge();
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        boolean canStart = this.menu.canStartForge();
        boolean forging = this.menu.isForging();
        boolean ready = this.menu.isReadyToClaim();

        float speed = forging ? 2.6F : (ready ? 1.8F : (canStart ? 1.35F : 0.45F));
        this.animTicks += partialTick * speed;

        // 1. Sculpted HD Ancient Forgemaster backdrop (transparent exterior)
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(FORGE_BG, x, y, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        // 2. Counter-rotating HD magic circle overlays centered on the altar ring (111, 85)
        float ringAlpha = forging ? 0.92F : (ready ? 0.85F : (canStart ? 0.72F : 0.34F));
        renderRotatingRing(graphics, RING_OUTER, x + CIRCLE_CENTER_X, y + CIRCLE_CENTER_Y, 68, this.animTicks * 1.15F, ringAlpha);
        renderRotatingRing(graphics, RING_INNER, x + CIRCLE_CENTER_X, y + CIRCLE_CENTER_Y, 52, -this.animTicks * 1.65F, ringAlpha * 0.92F);

        // 3. Flowing cyan (left) & gold (right) energy sparks pulsing along conduits when ready or forging
        if (canStart || forging || ready) {
            renderConduitPulse(graphics, x, y, forging || ready);
        }

        // 4. Live diagonal split icon preview inside the center socket (only before the real output scroll appears)
        if (!ready) {
            AbstractSpell first = this.menu.getFirstSpell();
            AbstractSpell second = this.menu.getSecondSpell();
            if (first != null && second != null && !first.equals(second)) {
                ClientSplitIconRenderer.renderSplitSpellIcon(
                        graphics,
                        first.getSpellIconResource(),
                        second.getSpellIconResource(),
                        x + 102,
                        y + 76,
                        18,
                        18
                );
            }
        }

        // 5. While forging, draw a subtle glowing golden progress bar across the lower stats plaque
        if (forging) {
            float progress = Mth.clamp(
                    1.0F - (this.menu.getForgeTicksRemaining() / (float) this.menu.getForgeTotalTicks()),
                    0.0F, 1.0F
            );
            int barX = x + 69;
            int barY = y + 148;
            int barW = 84;
            int fillW = Math.round(barW * progress);
            if (fillW > 0) {
                graphics.fill(barX, barY, barX + fillW, barY + 8, 0x55D4AF37);
                graphics.fill(barX, barY, barX + fillW, barY + 2, 0x9967E8F9);
            }
        }

        RenderSystem.disableBlend();
    }

    private void renderRotatingRing(
            GuiGraphics graphics, ResourceLocation tex, int centerX, int centerY, int size, float angleDeg, float alpha) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angleDeg));
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        graphics.blit(tex, -size / 2, -size / 2, 0, 0, size, size, size, size);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }

    private void renderConduitPulse(GuiGraphics graphics, int x, int y, boolean intense) {
        float phase = (this.animTicks * 0.06F) % 1.0F;
        // Left pedestal -> circle cyan spark
        int lx = x + 55 + Math.round(phase * 18.0F);
        int ly = y + 85;
        int alpha = intense ? 0xEE : 0xAA;
        graphics.fill(lx - 2, ly - 1, lx + 2, ly + 1, (alpha << 24) | 0x67E8F9);

        // Right pedestal -> circle fiery-gold spark
        int rx = x + 167 - Math.round(phase * 18.0F);
        graphics.fill(rx - 2, ly - 1, rx + 2, ly + 1, (alpha << 24) | 0xF7C948);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Title ("Ancient Forgemaster") is sculpted directly on the HD header plaque.
        // Render live stats / timer / claim prompt neatly inside the lower stats bar (center = 111, y = 148).
        if (this.menu.isForging()) {
            int secs = (int) Math.ceil(this.menu.getForgeTicksRemaining() / 20.0D);
            String timer = String.format("Forging... %d:%02d", secs / 60, secs % 60);
            graphics.drawCenteredString(this.font, timer, 111, 148, 0xF4D57A);
        } else if (this.menu.isReadyToClaim()) {
            graphics.drawCenteredString(this.font, Component.translatable("gui.ancient_arcana.forgemaster.claim_hint"), 111, 148, 0x67E8F9);
        } else {
            AbstractSpell first = this.menu.getFirstSpell();
            AbstractSpell second = this.menu.getSecondSpell();
            if (first != null && second != null && !first.equals(second)) {
                int maxA = Math.max(1, first.getMaxLevel());
                int maxB = Math.max(1, second.getMaxLevel());
                int totalMana = first.getManaCost(maxA) + second.getManaCost(maxB);
                int totalCd = first.getSpellCooldown() + second.getSpellCooldown();
                String stats = totalMana + " MP | " + Utils.timeFromTicks(totalCd, 1);
                graphics.drawCenteredString(this.font, stats, 111, 148, 0x67E8F9);
            } else {
                graphics.drawCenteredString(this.font, Component.translatable("gui.ancient_arcana.forgemaster.place_scrolls"), 111, 148, 0x9FA8DA);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private class StyledForgeButton extends Button {
        public StyledForgeButton(int x, int y, int width, int height) {
            super(x, y, width, height, Component.translatable("gui.ancient_arcana.forgemaster.button"),
                    btn -> {
                        if (menu.canStartForge()) {
                            ForgemasterNetwork.sendToServer(new StartForgePacket(nameBox.getValue()));
                        }
                    },
                    DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean ready = menu.isReadyToClaim();
            boolean forging = menu.isForging();
            boolean activeReady = this.active && !forging && !ready;

            // Subtle hover / active highlight directly over the painted ruby-flanked Forge plaque
            if (activeReady && this.isHoveredOrFocused()) {
                graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, 0x38F4D57A);
            } else if (forging) {
                graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, 0x3067E8F9);
            }

            Component label;
            int textColor;
            if (forging) {
                int secs = (int) Math.ceil(menu.getForgeTicksRemaining() / 20.0D);
                label = Component.literal(String.format("%d:%02d", secs / 60, secs % 60));
                textColor = 0x67E8F9;
            } else if (ready) {
                label = Component.translatable("gui.ancient_arcana.forgemaster.ready");
                textColor = 0xFFE680;
            } else {
                label = Component.translatable("gui.ancient_arcana.forgemaster.button");
                textColor = activeReady ? (this.isHoveredOrFocused() ? 0xFFF3B0 : 0xF4D57A) : 0x7A7D96;
            }
            graphics.drawCenteredString(font, label, this.getX() + this.width / 2, this.getY() + 3, textColor);
        }
    }
}
