package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/** Server-authoritative, instant storage/draw operations for the Curios back-slot sheath. */
public final class WeaponSheathService {
    private WeaponSheathService() {}

    /** Opens the four potion compartments for the exact equipped back-slot sheath. */
    public static int openMenu(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) {
            player.sendSystemMessage(Component.literal("Инвентарь Curios недоступен."));
            return 0;
        }
        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable());
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.literal("Сначала надень материальные ножны в слот спины."));
            return 0;
        }
        SlotContext context = found.get().slotContext();
        NetworkHooks.openScreen(player,
            new SimpleMenuProvider((containerId, inventory, user) ->
                new WeaponSheathMenu(containerId, inventory,
                    context.identifier(), context.index()),
                Component.literal("Ножны • снаряжение")),
            buffer -> {
                buffer.writeUtf(context.identifier(), 64);
                buffer.writeVarInt(context.index());
            });
        return 1;
    }

    /** Counts vanilla and Eternal Tales arrow/bolt stacks currently carried by the player. */
    public static int countArrows(ServerPlayer player) {
        long total = 0L;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            boolean arrow = stack.getItem() instanceof ArrowItem
                || stack.is(Items.SPECTRAL_ARROW);
            var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (!arrow && id != null && "eternal_tales".equals(id.getNamespace())) {
                String path = id.getPath();
                arrow = path.contains("arrow") || path.contains("bolt");
            }
            if (arrow) total += stack.getCount();
        }
        return (int) Math.min(32767L, total);
    }

    /**
     * External ranged weapons keep reload state in their original ItemStack NBT.
     * These common remaining-tick keys are read without a compile-time dependency.
     * Returns -1 when the item uses no timed reload.
     */
    public static int reloadRemainingSeconds(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty() || !weapon.hasTag()) return -1;
        CompoundTag tag = weapon.getTag();
        String[] keys = {
            "ReloadRemainingTicks", "reloadRemainingTicks", "ReloadTicksRemaining",
            "reloadTicksRemaining", "ReloadTimeRemaining", "reloadTimeRemaining"
        };
        for (String key : keys) {
            if (tag.contains(key, net.minecraft.nbt.Tag.TAG_ANY_NUMERIC)) {
                long ticks = Math.max(0L, tag.getLong(key));
                return (int) Math.min(32767L, (ticks + 19L) / 20L);
            }
        }
        return -1;
    }

    public static int toggle(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) {
            player.sendSystemMessage(Component.literal("Не удалось получить инвентарь Curios."));
            return 0;
        }

        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem);
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.literal(
                "Сначала надень ножны в слот спины Curios."));
            return 0;
        }

        SlotResult result = found.get();
        SlotContext context = result.slotContext();
        ItemStack replacement = result.stack().copy();
        WeaponSheathItem sheath = (WeaponSheathItem) replacement.getItem();
        boolean disposable = sheath.isDisposable();
        CompoundTag tag = replacement.getOrCreateTag();
        ItemStack held = player.getMainHandItem();
        // Clear only malformed/empty markers; a valid serialized stack remains protected.
        if (!WeaponSheathItem.hasStoredWeaponData(tag, WeaponSheathItem.STORED_WEAPON_TAG)) {
            tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
        }
        if (!WeaponSheathItem.hasStoredWeaponData(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG)) {
            tag.remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
        }
        ItemStack primary = readStoredWeapon(tag, WeaponSheathItem.STORED_WEAPON_TAG);
        ItemStack secondary = readStoredWeapon(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
        boolean hasStoredWeapon = WeaponSheathItem.hasStoredWeaponData(
                tag, WeaponSheathItem.STORED_WEAPON_TAG)
            || WeaponSheathItem.hasStoredWeaponData(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);

        if (hasStoredWeapon) {
            // A paired mount is a second loop for compact blades, not a second general-purpose storage slot.
            if (!held.isEmpty()) {
                if (!disposable && WeaponSheathItem.hasPairedWeaponMount(replacement)
                    && !primary.isEmpty() && secondary.isEmpty()
                    && sheath.acceptsWeapon(held)
                    && WeaponSheathPairing.canStoreTogether(primary, held)) {
                    ItemStack storedSecondary = held.copy();
                    boolean cleaned = WeaponDurabilitySystem.cleanWeaponWithFabric(storedSecondary, replacement);
                    tag.put(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG,
                        storedSecondary.save(new CompoundTag()));
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    handler.setEquippedCurio(context.identifier(), context.index(), replacement);
                    player.sendSystemMessage(Component.literal(
                        "Второй компактный клинок закреплён в парных ножнах: "
                            + held.getHoverName().getString() + "."));
                    if (cleaned) player.sendSystemMessage(Component.literal(
                        "Ткань ножен очистила второй клинок. Загрязнение ткани: "
                            + WeaponSheathItem.fabricDirt(replacement) + "/100."));
                    return 1;
                }

                player.sendSystemMessage(Component.literal(
                    "Освободи основную руку перед извлечением оружия. Для второго клинка нужны парное крепление и два компактных клинка."));
                return 0;
            }

            if (primary.isEmpty() && secondary.isEmpty()) {
                tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
                tag.remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
                handler.setEquippedCurio(context.identifier(), context.index(),
                    disposable ? ItemStack.EMPTY : replacement);
                player.sendSystemMessage(Component.literal("Повреждённая запись оружия удалена из ножен."));
                return 0;
            }

            ItemStack toMainHand = !primary.isEmpty() ? primary : secondary;
            if (!primary.isEmpty()) tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
            else tag.remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, toMainHand);

            boolean drewOffhand = false;
            if (!primary.isEmpty() && !secondary.isEmpty() && player.getOffhandItem().isEmpty()) {
                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, secondary);
                tag.remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
                drewOffhand = true;
            }

            if (disposable) {
                // Mark the live Curios stack so canUnequip permits this intentional one-time consumption.
                ItemStack equippedPaper = result.stack();
                equippedPaper.getOrCreateTag().remove(WeaponSheathItem.STORED_WEAPON_TAG);
                equippedPaper.getOrCreateTag().remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
                equippedPaper.getOrCreateTag().putBoolean(WeaponSheathItem.FORCE_REMOVE_TAG, true);
            }
            handler.setEquippedCurio(context.identifier(), context.index(),
                disposable ? ItemStack.EMPTY : replacement);
            player.sendSystemMessage(Component.literal(
                "Ты достал из ножен: " + toMainHand.getHoverName().getString() + "."));
            if (drewOffhand) player.sendSystemMessage(Component.literal(
                "Второй клинок оказался во второй руке: " + secondary.getHoverName().getString() + "."));
            else if (!primary.isEmpty() && !secondary.isEmpty()
                && tag.contains(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG)) {
                player.sendSystemMessage(Component.literal("Второй клинок остался в ножнах: вторая рука занята."));
            }
            if (disposable) {
                player.sendSystemMessage(Component.literal("Бумажные ножны порвались и исчезли.")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            return 1;
        }

        if (!isWeapon(held)) {
            player.sendSystemMessage(Component.literal(
                "Возьми оружие в основную руку, чтобы убрать его в ножны."));
            return 0;
        }
        if (!sheath.acceptsWeapon(held)) {
            player.sendSystemMessage(Component.literal(
                "Эти ножны сделаны под другую категорию оружия. Подбери подходящий размер."));
            return 0;
        }

        ItemStack storedWeapon = held.copy();
        boolean cleaned = !disposable
            && WeaponDurabilitySystem.cleanWeaponWithFabric(storedWeapon, replacement);
        tag.put(WeaponSheathItem.STORED_WEAPON_TAG, storedWeapon.save(new CompoundTag()));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        handler.setEquippedCurio(context.identifier(), context.index(), replacement);
        player.sendSystemMessage(Component.literal(
            disposable ? "Ты обернул оружие одноразовой бумагой: "
                + held.getHoverName().getString() + "."
                : "Ты убрал в ножны: " + held.getHoverName().getString() + "."));
        if (cleaned && WeaponSheathItem.specialType(replacement).equals("runic")) {
            player.sendSystemMessage(Component.literal(
                "Руны ножен очистили оружие и запечатали его от новой грязи.")
                .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        } else if (cleaned) {
            player.sendSystemMessage(Component.literal(
                "Ткань ножен очистила оружие. Загрязнение ткани: "
                    + WeaponSheathItem.fabricDirt(replacement) + "/100."));
        } else if (disposable) {
            player.sendSystemMessage(Component.literal(
                "Бумага только закрывает оружие от внешней среды и не очищает его.")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        } else if (WeaponDurabilitySystem.getWeaponDirt(storedWeapon) > 0) {
            player.sendSystemMessage(Component.literal(
                "Оружие осталось грязным: ткань ножен полностью загрязнена. Замени её тканью Weavers Paradise."));
        }
        return 1;
    }

    /**
     * Automatically stores held weapons in an equipped durable sheath after Epic Fight is disabled.
     * This is intentionally one-way: an existing weapon is never drawn as a side effect.
     * The paired loop is used only when its normal compact-weapon compatibility rules pass.
     */
    public static int autoStowHeldWeapons(ServerPlayer player) {
        if (player == null) return 0;
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return 0;

        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable());
        if (found.isEmpty()) return 0;

        SlotResult result = found.get();
        SlotContext context = result.slotContext();
        ItemStack replacement = result.stack().copy();
        WeaponSheathItem sheath = (WeaponSheathItem) replacement.getItem();
        CompoundTag tag = replacement.getOrCreateTag();

        // Ignore malformed/empty markers but preserve every valid serialized weapon stack.
        if (!WeaponSheathItem.hasStoredWeaponData(tag, WeaponSheathItem.STORED_WEAPON_TAG)) {
            tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
        }
        if (!WeaponSheathItem.hasStoredWeaponData(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG)) {
            tag.remove(WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
        }

        int stored = 0;
        if (autoStoreHeldWeapon(player, replacement, sheath, InteractionHand.MAIN_HAND)) stored++;
        if (autoStoreHeldWeapon(player, replacement, sheath, InteractionHand.OFF_HAND)) stored++;

        if (stored > 0) {
            handler.setEquippedCurio(context.identifier(), context.index(), replacement);
            player.sendSystemMessage(Component.translatable(
                "message.worldsbeyond.sheath.auto_stowed", stored));
        }
        return stored;
    }

    private static boolean autoStoreHeldWeapon(ServerPlayer player, ItemStack replacement,
                                                WeaponSheathItem sheath, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isWeapon(held) || !sheath.acceptsWeapon(held)) return false;

        CompoundTag tag = replacement.getOrCreateTag();
        ItemStack primary = readStoredWeapon(tag, WeaponSheathItem.STORED_WEAPON_TAG);
        ItemStack secondary = readStoredWeapon(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
        String targetSlot;
        if (primary.isEmpty()) {
            targetSlot = WeaponSheathItem.STORED_WEAPON_TAG;
        } else if (secondary.isEmpty()
            && WeaponSheathItem.hasPairedWeaponMount(replacement)
            && WeaponSheathPairing.canStoreTogether(primary, held)) {
            targetSlot = WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG;
        } else {
            return false;
        }

        ItemStack storedWeapon = held.copy();
        WeaponDurabilitySystem.cleanWeaponWithFabric(storedWeapon, replacement);
        tag.put(targetSlot, storedWeapon.save(new CompoundTag()));
        player.setItemInHand(hand, ItemStack.EMPTY);
        return true;
    }

    private static ItemStack readStoredWeapon(CompoundTag tag, String key) {
        if (!WeaponSheathItem.hasStoredWeaponData(tag, key)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound(key).copy());
    }

    /** Accept vanilla and modded weapons using their item class or actual main-hand attack attributes. */
    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof SwordItem
            || stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof BowItem
            || stack.getItem() instanceof CrossbowItem
            || stack.getItem() instanceof TridentItem) {
            return true;
        }
        return !stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
            .get(Attributes.ATTACK_DAMAGE).isEmpty();
    }
}
