package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adds a small Worlds Beyond quality layer without linking against Real Forging or Overgeared
 * APIs. Their NBT stays intact and is read defensively when it is present.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgingQualitySystem {
    public static final String ITEM_TAG = "WorldsBeyondForging";
    private static final String PLAYER_TAG = "WorldsBeyondForgeProgress";
    private static final int CRAFT_MASTERY_XP = 25;

    private ForgingQualitySystem() {}

    private static CompoundTag playerData(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(PLAYER_TAG, CompoundTag.TAG_COMPOUND)) root.put(PLAYER_TAG, new CompoundTag());
        return root.getCompound(PLAYER_TAG);
    }

    public static int masteryXp(ServerPlayer player) {
        // Mastery has six ranks; keep stored XP bounded and avoid integer overflow.
        return Math.max(0, Math.min(1000, playerData(player).getInt("MasteryXp")));
    }

    public static int masteryLevel(ServerPlayer player) {
        return ForgeQualityRules.masteryLevel(masteryXp(player));
    }

    public static int workshopTier(ServerPlayer player) {
        return Math.max(1, Math.min(5, playerData(player).getInt("WorkshopTier") == 0
            ? 1 : playerData(player).getInt("WorkshopTier")));
    }

    public static CompoundTag qualityData(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return null;
        CompoundTag root = stack.getTag();
        if (!root.contains(ITEM_TAG, CompoundTag.TAG_COMPOUND)) return null;
        return root.getCompound(ITEM_TAG);
    }

    private static double findMetric(CompoundTag compound, String... names) {
        for (String key : compound.getAllKeys()) {
            if (key.equals(ITEM_TAG)) continue;
            Tag value = compound.get(key);
            String normalized = key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
            for (String name : names) {
                if (normalized.equals(name)) {
                    if (value instanceof NumericTag numeric) return numeric.getAsDouble();
                    if (value != null) {
                        try { return Double.parseDouble(value.getAsString()); }
                        catch (NumberFormatException ignored) { }
                    }
                }
            }
            if (value instanceof CompoundTag nested) {
                double found = findMetric(nested, names);
                if (found >= 0.0D) return found;
            }
        }
        return -1.0D;
    }

    private static int score(double value) {
        return ForgeQualityRules.normalizeScore(value);
    }

    private static void writeQuality(ItemStack stack, ServerPlayer player) {
        CompoundTag root = stack.getOrCreateTag();
        int real = score(findMetric(root, "realforgingquality", "forgedquality", "quality"));
        int over = score(findMetric(root, "forgingquality"));
        int quality = ForgeQualityRules.overallQuality(real, over,
            masteryLevel(player), workshopTier(player));
        CompoundTag raceData = player.getPersistentData().getCompound("WorldsBeyondRaceEvolution");
        String raceId = raceData.getString("RaceId");
        String patronId = DivineProgress.hasPatron(player) ? DivineProgress.getPatron(player) : "";
        int racePhases = RaceEvolutionProgress.chosenPhaseCount(player);
        quality = ForgeQualityRules.clampScore(quality
            + ForgeQualityRules.heritageQualityBonus(raceId, patronId, racePhases));
        int sharpness = ForgeQualityRules.derivedRating(
            score(findMetric(root, "sharpness")), quality);
        int durability = ForgeQualityRules.derivedRating(
            score(findMetric(root, "toughness", "hardness", "durability")), quality);
        int balance = ForgeQualityRules.derivedRating(
            score(findMetric(root, "balance", "handling")), quality);

        CompoundTag wb = root.getCompound(ITEM_TAG);
        wb.putInt("Version", 1);
        wb.putInt("Quality", quality);
        wb.putInt("Sharpness", sharpness);
        wb.putInt("Durability", durability);
        wb.putInt("Balance", balance);
        wb.putInt("MasteryLevel", masteryLevel(player));
        wb.putInt("WorkshopTier", workshopTier(player));
        root.put(ITEM_TAG, wb);
        stack.setTag(root);
    }

    private static boolean isForgingIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String namespace = id.getNamespace();
        String path = id.getPath();
        return BlacksmithingCompatibility.ownsRealForgingNamespace(namespace)
            || namespace.equals("overgeared")
            || (namespace.equals(WorldsBeyond.MOD_ID)
                && (path.endsWith("_steel_ingot") || path.endsWith("_metal_ingot")
                    || path.equals("runic_iron_ingot")));
    }

    /** Called after normal recipe output and the Real Forging NBT bridge are applied. */
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        ItemStack result = event.getCrafting();
        if (result.isEmpty()) return;

        boolean forgedInput = false;
        for (int slot = 0; slot < event.getInventory().getContainerSize(); slot++) {
            if (isForgingIngredient(event.getInventory().getItem(slot))) {
                forgedInput = true;
                break;
            }
        }
        if (!forgedInput) return;

        CompoundTag data = playerData(player);
        int oldLevel = masteryLevel(player);
        int xp = Math.min(1000, masteryXp(player) + CRAFT_MASTERY_XP);
        data.putInt("MasteryXp", xp);
        writeQuality(result, player);

        int newLevel = masteryLevel(player);
        if (newLevel > oldLevel) {
            player.sendSystemMessage(Component.literal(
                "Мастерство кузнечного дела повышено до " + newLevel + " уровня.")
                .withStyle(ChatFormatting.GOLD));
        }
    }

    private static int rating(ItemStack stack, String key) {
        CompoundTag tag = qualityData(stack);
        return tag == null ? 0 : Math.max(0, Math.min(100, tag.getInt(key)));
    }

    public static int durabilityRating(ItemStack stack) {
        return rating(stack, "Durability");
    }

    /** Returns the multiplier for extra wear, leaving vanilla item durability untouched. */
    public static float extraWearMultiplier(ItemStack stack) {
        if (qualityData(stack) == null) return 1.0F;
        return ForgeQualityRules.durabilityWearMultiplier(durabilityRating(stack));
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        CompoundTag data = qualityData(stack);
        if (data == null) return;
        event.getToolTip().add(Component.literal("Качество кузни: " + data.getInt("Quality") + "/100")
            .withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.literal("Острота: " + data.getInt("Sharpness")
            + "  •  Баланс: " + data.getInt("Balance"))
            .withStyle(ChatFormatting.GRAY));
        int wearReduction = Math.round((1.0F
            - ForgeQualityRules.durabilityWearMultiplier(data.getInt("Durability"))) * 100.0F);
        event.getToolTip().add(Component.literal("Стойкость материала: " + data.getInt("Durability")
            + "  •  до -" + wearReduction + "% дополнительного износа")
            .withStyle(ChatFormatting.DARK_GRAY));
        if (stack.getItem() instanceof ArmorItem) {
            int armourMitigation = Math.round((1.0F
                - ForgeQualityRules.armorDamageMultiplier(data.getInt("Durability"))) * 100.0F);
            event.getToolTip().add(Component.literal("Кузнечная защита: -" + armourMitigation
                + "% входящего урона от этой брони").withStyle(ChatFormatting.AQUA));
        }
        event.getToolTip().add(Component.literal("Мастерство кузнеца: " + data.getInt("MasteryLevel")
            + "/6  •  Мастерская: " + data.getInt("WorkshopTier") + "/5")
            .withStyle(ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent
    public static void onWeaponDamage(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            if (qualityData(weapon) != null) {
                Item item = weapon.getItem();
                boolean eligibleWeapon = item instanceof SwordItem
                    || item instanceof AxeItem || item instanceof TridentItem;
                if (eligibleWeapon) {
                    event.setAmount(event.getAmount()
                        * ForgeQualityRules.damageMultiplier(rating(weapon, "Sharpness"), true));
                }
            }
        }

        // Forged armour contributes a small, predictable amount of extra protection.
        // Vanilla armour points and enchantments continue to work independently.
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player wearer) {
            int forgedDurability = 0;
            for (ItemStack armour : wearer.getArmorSlots()) {
                if (armour.isEmpty() || !(armour.getItem() instanceof ArmorItem)
                    || qualityData(armour) == null) continue;
                forgedDurability += durabilityRating(armour);
            }
            if (forgedDurability > 0) {
                event.setAmount(event.getAmount()
                    * ForgeQualityRules.armorDamageMultiplier(forgedDurability));
            }
        }
    }

    @SubscribeEvent
    public static void onMiningSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        if (qualityData(tool) == null || !(tool.getItem() instanceof DiggerItem)) return;
        event.setNewSpeed(event.getNewSpeed()
            * ForgeQualityRules.miningMultiplier(rating(tool, "Balance"), true));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("worldsbeyond")
            .then(Commands.literal("forge")
                .then(Commands.literal("mastery").executes(context ->
                    showMastery(context.getSource().getPlayerOrException())))
                .then(Commands.literal("quality").executes(context ->
                    showHeldQuality(context.getSource().getPlayerOrException())))
                .then(Commands.literal("workshop")
                    .then(Commands.literal("status").executes(context ->
                        showWorkshop(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("upgrade").executes(context ->
                        upgradeWorkshop(context.getSource().getPlayerOrException()))))));
    }

    private static int showMastery(ServerPlayer player) {
        int xp = masteryXp(player);
        int level = masteryLevel(player);
        int next = ForgeQualityRules.nextMasteryThreshold(xp);
        String progress = level >= 6 ? "максимум" : xp + "/" + next + " опыта";
        player.sendSystemMessage(Component.literal(
            "Мастерство кузнечного дела: уровень " + level + "/6 — " + progress + "."));
        player.sendSystemMessage(Component.literal(
            "Мастерство повышает качество новых выкованных предметов; отдельной профессии или специализации нет.")
            .withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int showHeldQuality(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        CompoundTag data = qualityData(stack);
        if (stack.isEmpty() || data == null) {
            player.sendSystemMessage(Component.literal(
                "В основной руке нет предмета с данными кузнечного качества.")
                .withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Кузнечное качество: " + stack.getHoverName().getString())
            .withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal(
            "Общее качество: " + data.getInt("Quality") + "/100"
                + " • Острота: " + data.getInt("Sharpness") + "/100"
                + " • Баланс: " + data.getInt("Balance") + "/100"));
        player.sendSystemMessage(Component.literal(
            "Стойкость: " + data.getInt("Durability") + "/100"
                + " • Снижение дополнительного износа: "
                + Math.round((1.0F - extraWearMultiplier(stack)) * 100.0F) + "%"));
        if (stack.getItem() instanceof ArmorItem) {
            player.sendSystemMessage(Component.literal("Дополнительная защита брони: "
                + Math.round((1.0F - ForgeQualityRules.armorDamageMultiplier(data.getInt("Durability")))
                    * 100.0F) + "%"));
        }
        player.sendSystemMessage(Component.literal(
            "Ранг мастерства при изготовлении: " + data.getInt("MasteryLevel") + "/6"
                + " • Уровень мастерской: " + data.getInt("WorkshopTier") + "/5")
            .withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int showWorkshop(ServerPlayer player) {
        player.sendSystemMessage(Component.literal(
            "Уровень мастерской: " + workshopTier(player) + "/5."));
        player.sendSystemMessage(Component.literal(
            "Для улучшения рядом должны находиться наковальня, плавильная печь и кузнечный стол.")
            .withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static boolean hasWorkshopStructure(ServerPlayer player) {
        boolean anvil = false;
        boolean furnace = false;
        boolean smithing = false;
        BlockPos origin = player.blockPosition();
        Level level = player.level();
        for (BlockPos pos : BlockPos.betweenClosed(
            origin.offset(-4, -2, -4), origin.offset(4, 3, 4))) {
            var state = level.getBlockState(pos);
            if (state.is(Blocks.ANVIL) || state.is(Blocks.CHIPPED_ANVIL)
                || state.is(Blocks.DAMAGED_ANVIL)) anvil = true;
            if (state.is(Blocks.BLAST_FURNACE)) furnace = true;
            if (state.is(Blocks.SMITHING_TABLE)) smithing = true;
            if (anvil && furnace && smithing) return true;
        }
        return false;
    }

    private record Cost(Item item, int count) {}

    private static List<Cost> upgradeCost(int nextTier) {
        return switch (nextTier) {
            case 2 -> List.of(new Cost(Items.IRON_BLOCK, 4), new Cost(Items.COPPER_INGOT, 8));
            case 3 -> List.of(new Cost(Items.GOLD_BLOCK, 3), new Cost(Items.DIAMOND, 4));
            case 4 -> List.of(new Cost(Items.NETHERITE_INGOT, 3),
                new Cost(WorldsBeyondItems.ANCIENT_STEEL_INGOT.get(), 2));
            case 5 -> List.of(new Cost(Items.NETHER_STAR, 1),
                new Cost(WorldsBeyondItems.DIVINE_METAL_INGOT.get(), 2));
            default -> List.of();
        };
    }

    private static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void consume(Inventory inventory, Item item, int count) {
        int remaining = count;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.is(item)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        inventory.setChanged();
    }

    private static int upgradeWorkshop(ServerPlayer player) {
        if (!hasWorkshopStructure(player)) {
            player.sendSystemMessage(Component.literal(
                "Рядом нужны наковальня, плавильная печь и кузнечный стол.").withStyle(ChatFormatting.RED));
            return 0;
        }
        int current = workshopTier(player);
        if (current >= 5) {
            player.sendSystemMessage(Component.literal("Мастерская уже достигла легендарного уровня."));
            return 1;
        }
        int next = current + 1;
        List<Cost> costs = upgradeCost(next);
        Inventory inventory = player.getInventory();
        for (Cost cost : costs) {
            if (count(inventory, cost.item()) < cost.count()) {
                player.sendSystemMessage(Component.literal(
                    "Недостаточно материалов для улучшения мастерской до уровня " + next + ".")
                    .withStyle(ChatFormatting.RED));
                return 0;
            }
        }
        for (Cost cost : costs) consume(inventory, cost.item(), cost.count());
        CompoundTag data = playerData(player);
        data.putInt("WorkshopTier", next);
        player.sendSystemMessage(Component.literal(
            "Мастерская улучшена до уровня " + next + "/5. Качество новых изделий повышено.")
            .withStyle(ChatFormatting.GOLD));
        return 1;
    }
}
