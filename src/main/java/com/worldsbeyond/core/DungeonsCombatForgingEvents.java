package com.worldsbeyond.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Stage one for blades and pickaxe heads; stage two for handles; assembly is handled by a custom recipe. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DungeonsCombatForgingEvents {
    private static final String HAMMER_ID = "dungeons_and_combat:blacksmith_hammer";
    private static final Set<String> PICKAXE_TARGETS = Set.of(
        "blessed_gold_pickaxe", "copper_pickaxe", "crimson_pickaxe", "ebony_pickaxe",
        "molten_dark_steel_pickaxe", "sandstone_pickaxe", "silver_pickaxe",
        "steel_pickaxe", "titanium_pickaxe"
    );

    private DungeonsCombatForgingEvents() {}

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()
            || !ModList.get().isLoaded("dungeons_and_combat")) return;

        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        boolean bladeTemplate = right.is(WorldsBeyondItems.DUNGEONS_COMBAT_BLADE_TEMPLATE.get());
        boolean pickaxeTemplate = right.is(WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_TEMPLATE.get());
        boolean weaponHandleTemplate =
            right.is(WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLE_TEMPLATE.get());
        boolean pickaxeHandleTemplate =
            right.is(WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HANDLE_TEMPLATE.get());

        if (!(bladeTemplate || pickaxeTemplate || weaponHandleTemplate || pickaxeHandleTemplate)) {
            return;
        }
        if (!hasBlacksmithHammer(player)) return;

        // Stage 1: heated ingot + one-use blade/pickaxe template -> rough forged part.
        if (left.getItem() instanceof HeatedMetalIngotItem heated) {
            ResourceLocation target = resolveTarget(event.getName());
            boolean pickaxe = pickaxeTemplate;
            if (target == null || (bladeTemplate && !isValidTarget(target, false))
                || (pickaxeTemplate && !isValidTarget(target, true))
                || (!bladeTemplate && !pickaxeTemplate)) {
                notifyInvalidTarget(player);
                return;
            }

            ItemStack output = new ItemStack(pickaxe
                ? WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HEAD.get()
                : WorldsBeyondItems.DUNGEONS_COMBAT_BLADE.get());
            DungeonsCombatPartItem.setMaterial(output, heated.sourceMaterialId());
            DungeonsCombatPartItem.setTarget(output, target.toString());
            event.setOutput(output);
            event.setCost(1);
            event.setMaterialCost(1);
            return;
        }

        // Stage 2: wooden shaft + matching handle template -> fitted weapon/pickaxe handle.
        if (!left.is(Items.STICK) || !(weaponHandleTemplate || pickaxeHandleTemplate)) return;

        ResourceLocation target = resolveTarget(event.getName());
        boolean pickaxe = pickaxeHandleTemplate;
        if (target == null || (weaponHandleTemplate && !isValidTarget(target, false))
            || (pickaxeHandleTemplate && !isValidTarget(target, true))) {
            notifyInvalidTarget(player);
            return;
        }

        DungeonsCombatHandleRules.GripSpec magicalGrip =
            weaponHandleTemplate ? DungeonsCombatGripTemplateItem.gripSpec(right) : null;
        Item handleItem;
        String profileId = "";
        if (pickaxe) {
            handleItem = WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HANDLE.get();
        } else {
            profileId = DungeonsCombatHandleRules.profileForTarget(target.toString());
            var profileHandle = WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLES.get(profileId);
            handleItem = profileHandle == null
                ? WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLE.get() : profileHandle.get();
        }
        ItemStack output = new ItemStack(handleItem);
        DungeonsCombatPartItem.setTarget(output, target.toString());
        DungeonsCombatPartItem.setHandleMaterials(output,
            "minecraft:stick", "dungeons_and_combat:linen_cloth");
        DungeonsCombatPartItem.setMagicGrip(output,
            magicalGrip == null ? "" : magicalGrip.id(),
            magicalGrip == null ? "" : magicalGrip.element());
        event.setOutput(output);
        event.setCost(1);
        event.setMaterialCost(1);
    }

    /** Resolve either an exact registry ID, an item path, or its displayed name. */
    private static ResourceLocation resolveTarget(String rawName) {
        if (rawName == null || rawName.isBlank()) return null;
        String raw = rawName.trim();
        ResourceLocation direct = ResourceLocation.tryParse(
            raw.contains(":") ? raw : "dungeons_and_combat:" + raw.toLowerCase(Locale.ROOT));
        if (direct != null && isValidTarget(direct, isPickaxeTarget(direct))) return direct;

        String normalized = raw.toLowerCase(Locale.ROOT);
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !"dungeons_and_combat".equals(id.getNamespace())) continue;
            if (new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT).equals(normalized)
                && isValidTarget(id, isPickaxeTarget(id))) return id;
        }
        return null;
    }

    public static boolean isPickaxeTarget(ResourceLocation id) {
        return id != null && "dungeons_and_combat".equals(id.getNamespace())
            && PICKAXE_TARGETS.contains(id.getPath());
    }

    public static boolean isValidTarget(ResourceLocation id, boolean pickaxe) {
        if (id == null || !"dungeons_and_combat".equals(id.getNamespace())) return false;
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) return false;
        if (pickaxe) return isPickaxeTarget(id);
        String path = id.getPath();
        if (isPickaxeTarget(id) || "blacksmith_hammer".equals(path)
            || path.endsWith("_shovel") || path.endsWith("_hoe")
            || path.endsWith("_shield")) return false;
        ItemStack stack = new ItemStack(item);
        return WeaponSheathService.isWeapon(stack)
            || !stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).isEmpty();
    }

    private static void notifyInvalidTarget(Player player) {
        player.displayClientMessage(Component.translatable(
            "message.worldsbeyond.forging.target_required",
            "/worldsbeyond forge targets"), true);
    }

    private static boolean hasBlacksmithHammer(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (isBlacksmithHammer(player.getInventory().getItem(slot))) return true;
        }
        return isBlacksmithHammer(player.getOffhandItem());
    }

    private static boolean isBlacksmithHammer(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && HAMMER_ID.equals(id.toString());
    }

    @SubscribeEvent
    public static void registerTargetCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("worldsbeyond")
                .then(Commands.literal("forge")
                    .then(Commands.literal("targets")
                        .executes(context -> listTargets(context.getSource(), ""))
                        .then(Commands.argument("filter", StringArgumentType.word())
                            .executes(context -> listTargets(context.getSource(),
                                StringArgumentType.getString(context, "filter")))))
                )
        );
    }

    private static int listTargets(net.minecraft.commands.CommandSourceStack source, String filter) {
        List<Item> targets = new ArrayList<>();
        String search = filter == null ? "" : filter.toLowerCase(Locale.ROOT);
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !"dungeons_and_combat".equals(id.getNamespace())) continue;
            boolean pickaxe = isPickaxeTarget(id);
            if (!pickaxe && !isValidTarget(id, false)) continue;
            if (!search.isEmpty()
                && !id.getPath().toLowerCase(Locale.ROOT).contains(search)
                && !new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(search)) {
                continue;
            }
            targets.add(item);
        }
        targets.sort(Comparator.comparing(item ->
            ForgeRegistries.ITEMS.getKey(item).toString()));

        source.sendSuccess(() -> Component.literal(
            "Dungeons & Combat: найдено целей ковки — " + targets.size() + "."), false);
        int limit = search.isEmpty() ? 50 : 100;
        targets.stream().limit(limit).forEach(item -> {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            source.sendSuccess(() -> Component.literal(
                id.getPath() + " — " + new ItemStack(item).getHoverName().getString()), false);
        });
        if (targets.size() > limit) {
            source.sendSuccess(() -> Component.literal(
                "Показаны первые " + limit + ". Уточни поиск: /worldsbeyond forge targets sword"), false);
        }
        source.sendSuccess(() -> Component.literal(
            "Введи ID из списка в поле имени наковальни при ковке клинка или рукояти."), false);
        return 1;
    }
}
