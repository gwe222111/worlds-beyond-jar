package com.worldsbeyond.client;

import com.worldsbeyond.core.WeaponDurabilitySystem;
import com.worldsbeyond.core.WeaponSheathItem;
import com.worldsbeyond.core.WeaponSheathService;
import com.worldsbeyond.core.WorldsBeyond;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.Optional;

/** Live sheath condition, potion, ammunition and weapon-wear indicators above the hotbar. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class WeaponSheathHudOverlay {
    private static final int PANEL_WIDTH = 236;
    private static final int PANEL_HEIGHT = 42;

    private WeaponSheathHudOverlay() {}

    @SubscribeEvent
    public static void renderHotbarStatus(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null) return;

        ItemStack sheath = findEquippedSheath(player);
        if (sheath.isEmpty()) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = minecraft.font;
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int left = (screenWidth - PANEL_WIDTH) / 2;
        int top = screenHeight - 88;

        // A dark leather backing keeps the parchment-toned HUD legible over every biome.
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xD51A1712);
        graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xD6B6A17A);
        graphics.fill(left + 4, top + 4, left + 98, top + 27, 0xC84A3A2D);

        ListTag potionCells = sheath.hasTag()
            ? sheath.getTag().getList(WeaponSheathItem.POTION_SLOTS_TAG, Tag.TAG_COMPOUND)
            : new ListTag();
        for (int cell = 0; cell < 4; cell++) {
            int x = left + 6 + cell * 22;
            int y = top + 7;
            graphics.fill(x, y, x + 20, y + 20, 0xFF403225);
            graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xFF8F7A59);
            if (cell >= potionCells.size()) continue;

            ItemStack potion = ItemStack.of(potionCells.getCompound(cell).copy());
            if (potion.isEmpty()) continue;
            graphics.renderItem(potion, x + 2, y + 2);
            if (potion.getCount() > 1) {
                graphics.renderItemDecorations(font, potion, x + 2, y + 2);
            }
        }

        ItemStack weapon = storedWeapon(sheath);
        if (weapon.isEmpty() && WeaponSheathService.isWeapon(player.getMainHandItem())) {
            weapon = player.getMainHandItem();
        }

        int arrows = countArrows(player);
        int loadedProjectiles = weapon.getItem() instanceof CrossbowItem
            ? weapon.hasTag() ? weapon.getTag().getList("ChargedProjectiles", Tag.TAG_COMPOUND).size() : 0
            : -1;
        int reloadSeconds = WeaponSheathService.reloadRemainingSeconds(weapon);
        int weaponDirt = WeaponDurabilitySystem.getWeaponDirt(weapon);
        int weaponWear = weapon.isDamageableItem() && weapon.getMaxDamage() > 0
            ? Math.round(100.0F * weapon.getDamageValue() / weapon.getMaxDamage()) : -1;
        int fabricDirt = WeaponSheathItem.fabricDirt(sheath);
        int fabricQuality = WeaponSheathItem.fabricQuality(sheath);

        String arrowStatus = "Стрелы: " + arrows
            + (loadedProjectiles >= 0 ? "  •  заряжено: " + loadedProjectiles : "");
        graphics.drawString(font, arrowStatus, left + 104, top + 7, 0xFFFFFFFF, true);
        String wearText = weaponWear < 0 ? "Износ: —" : "Износ " + weaponWear + "%";
        String reloadText = reloadSeconds > 0 ? " • перезарядка " + reloadSeconds + "с" : "";
        String weaponStatus = wearText + "  •  грязь " + weaponDirt + reloadText;
        int wearColor = weaponWear >= 80 || weaponDirt >= 80 ? 0xFFFF5555
            : weaponWear >= 50 || weaponDirt >= 50 ? 0xFFFFD166 : 0xFFFFFFFF;
        graphics.drawString(font, weaponStatus, left + 104, top + 18, wearColor, true);

        graphics.drawString(font, "Ткань " + fabricDirt + "/100  •  качество " + fabricQuality + "/10",
            left + 5, top + 30, fabricDirt >= 90 ? 0xFFFF5555
                : fabricDirt >= 65 ? 0xFFFFD166 : 0xFFFFFFFF, true);

        // A small grime bar makes it possible to spot a saturated insert at a glance.
        int barLeft = left + 153;
        int barTop = top + 31;
        graphics.fill(barLeft, barTop, barLeft + 76, barTop + 5, 0xFF34271E);
        int filled = Math.round(76.0F * fabricDirt / 100.0F);
        int barColor = fabricDirt >= 90 ? 0xFFB32D25
            : fabricDirt >= 65 ? 0xFFD19A33 : 0xFF568B57;
        if (filled > 0) graphics.fill(barLeft, barTop, barLeft + filled, barTop + 5, barColor);

    }

    private static ItemStack findEquippedSheath(LocalPlayer player) {
        var handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return ItemStack.EMPTY;
        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable());
        return found.map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    private static ItemStack storedWeapon(ItemStack sheath) {
        if (sheath.isEmpty() || !sheath.hasTag()
            || !sheath.getTag().contains(WeaponSheathItem.STORED_WEAPON_TAG, Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(sheath.getTag().getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
    }

    private static int countArrows(LocalPlayer player) {
        long count = 0L;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            boolean arrow = stack.getItem() instanceof ArrowItem || stack.is(Items.SPECTRAL_ARROW);
            var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (!arrow && id != null && "eternal_tales".equals(id.getNamespace())) {
                String path = id.getPath();
                arrow = path.contains("arrow") || path.contains("bolt");
            }
            if (arrow) count += stack.getCount();
        }
        return (int) Math.min(32767L, count);
    }
}
