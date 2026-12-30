package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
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

        if (tag.contains(WeaponSheathItem.STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(tag.getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
            if (stored.isEmpty()) {
                tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
                handler.setEquippedCurio(context.identifier(), context.index(),
                    disposable ? ItemStack.EMPTY : replacement);
                player.sendSystemMessage(Component.literal("Повреждённая запись оружия удалена из ножен."));
                return 0;
            }
            if (!held.isEmpty()) {
                player.sendSystemMessage(Component.literal(
                    "Освободи основную руку перед тем, как доставать оружие из ножен."));
                return 0;
            }
            tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stored);
            if (disposable) {
                // Mark the live Curios stack so canUnequip permits this intentional one-time consumption.
                ItemStack equippedPaper = result.stack();
                equippedPaper.getOrCreateTag().remove(WeaponSheathItem.STORED_WEAPON_TAG);
                equippedPaper.getOrCreateTag().putBoolean(WeaponSheathItem.FORCE_REMOVE_TAG, true);
            }
            handler.setEquippedCurio(context.identifier(), context.index(),
                disposable ? ItemStack.EMPTY : replacement);
            player.sendSystemMessage(Component.literal(
                "Ты достал из ножен: " + stored.getHoverName().getString() + "."));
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
