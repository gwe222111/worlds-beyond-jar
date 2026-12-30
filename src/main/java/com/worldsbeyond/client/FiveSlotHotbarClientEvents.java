package com.worldsbeyond.client;

import com.worldsbeyond.core.DisabledHotbarSlot;
import com.worldsbeyond.core.FiveSlotHotbarRules;
import com.worldsbeyond.core.WorldsBeyond;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Replaces the vanilla nine-cell HUD with five active quick-access cells and
 * removes legacy hotbar slots from every container screen on the client.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class FiveSlotHotbarClientEvents {
    private static final int SLOT_SIZE = 20;
    private static final int SLOT_STEP = 22;
    private static final int PANEL_PADDING = 4;
    private static final int PANEL_HEIGHT = 28;
    private static final int PANEL_WIDTH =
        PANEL_PADDING * 2 + FiveSlotHotbarRules.SLOT_COUNT * SLOT_SIZE
            + (FiveSlotHotbarRules.SLOT_COUNT - 1) * (SLOT_STEP - SLOT_SIZE);

    private FiveSlotHotbarClientEvents() {
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null
            || event.getScrollDelta() == 0.0D) {
            return;
        }

        int current = minecraft.player.getInventory().selected;
        int next = FiveSlotHotbarRules.scrollSelectedSlot(current, event.getScrollDelta());
        event.setCanceled(true);
        setSelectedSlot(minecraft, next);
    }

    @SubscribeEvent
    public static void keepSelectionInsideFiveSlots(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            return;
        }

        int current = minecraft.player.getInventory().selected;
        int allowed = FiveSlotHotbarRules.clampSelectedSlot(current);
        if (current != allowed) {
            setSelectedSlot(minecraft, allowed);
        }
    }

    /**
     * The server applies the same wrapper to its active menu. This client-side
     * pass also covers the player's inventory screen and all vanilla/Forge
     * container screens when they are initialized.
     */
    @SubscribeEvent
    public static void hideRemovedSlotsInContainerScreens(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        DisabledHotbarSlot.hideInMenu(screen.getMenu(), minecraft.player.getInventory());
    }

    @SubscribeEvent
    public static void renderFiveSlotHotbar(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }

        // Cancel the vanilla nine-slot overlay, then draw the reduced one.
        event.setCanceled(true);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }

        drawHotbar(event, minecraft);
    }

    private static void setSelectedSlot(Minecraft minecraft, int slot) {
        if (minecraft.player == null) {
            return;
        }

        int allowed = FiveSlotHotbarRules.clampSelectedSlot(slot);
        if (minecraft.player.getInventory().selected == allowed) {
            return;
        }

        minecraft.player.getInventory().selected = allowed;
        if (minecraft.getConnection() != null) {
            minecraft.getConnection().send(new ServerboundSetCarriedItemPacket(allowed));
        }
    }

    private static void drawHotbar(RenderGuiOverlayEvent.Pre event, Minecraft minecraft) {
        var graphics = event.getGuiGraphics();
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();

        int panelLeft = (screenWidth - PANEL_WIDTH) / 2;
        int panelTop = screenHeight - PANEL_HEIGHT - 2;

        // Dark leather rail and thin aged-brass frame.
        graphics.fill(panelLeft - 1, panelTop - 1,
            panelLeft + PANEL_WIDTH + 1, panelTop + PANEL_HEIGHT + 1, 0xE70F0A07);
        graphics.fill(panelLeft, panelTop,
            panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT, 0xE84A2F1B);
        graphics.fill(panelLeft + 1, panelTop + 1,
            panelLeft + PANEL_WIDTH - 1, panelTop + PANEL_HEIGHT - 1, 0xD91D140D);

        int slotTop = panelTop + 4;
        int selected = FiveSlotHotbarRules.clampSelectedSlot(
            minecraft.player.getInventory().selected
        );

        for (int index = 0; index < FiveSlotHotbarRules.SLOT_COUNT; index++) {
            int slotLeft = panelLeft + PANEL_PADDING + index * SLOT_STEP;
            boolean active = index == selected;

            graphics.fill(slotLeft - 1, slotTop - 1,
                slotLeft + SLOT_SIZE + 1, slotTop + SLOT_SIZE + 1,
                active ? 0xFFFFD36B : 0xFF87603A);
            graphics.fill(slotLeft, slotTop,
                slotLeft + SLOT_SIZE, slotTop + SLOT_SIZE,
                active ? 0xFF46301A : 0xFF21170F);

            ItemStack stack = minecraft.player.getInventory().getItem(index);
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, slotLeft + 2, slotTop + 2);
                graphics.renderItemDecorations(minecraft.font, stack, slotLeft + 2, slotTop + 2);
            }
        }

        // Keep the offhand visible, but visually separate from the five
        // numbered quick-access cells.
        int offhandLeft = minecraft.player.getMainArm() == HumanoidArm.RIGHT
            ? panelLeft - SLOT_SIZE - 5
            : panelLeft + PANEL_WIDTH + 5;
        graphics.fill(offhandLeft - 1, slotTop - 1,
            offhandLeft + SLOT_SIZE + 1, slotTop + SLOT_SIZE + 1, 0xFF87603A);
        graphics.fill(offhandLeft, slotTop,
            offhandLeft + SLOT_SIZE, slotTop + SLOT_SIZE, 0xFF21170F);

        ItemStack offhand = minecraft.player.getOffhandItem();
        if (!offhand.isEmpty()) {
            graphics.renderItem(offhand, offhandLeft + 2, slotTop + 2);
            graphics.renderItemDecorations(minecraft.font, offhand, offhandLeft + 2, slotTop + 2);
        }
    }
}
