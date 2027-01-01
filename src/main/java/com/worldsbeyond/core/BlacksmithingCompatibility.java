package com.worldsbeyond.core;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Optional-mod discovery for the combined Worlds Beyond blacksmithing profile.
 *
 * No third-party classes are linked here. This keeps Worlds Beyond loadable when either
 * optional mod is absent and avoids hard crashes when their APIs change between releases.
 */
@Mod.EventBusSubscriber(modid = "worldsbeyond", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BlacksmithingCompatibility {
    public static final String OVERGEARED_MOD_ID = "overgeared";

    private BlacksmithingCompatibility() {
    }

    private static Optional<IModInfo> findRealForgingMod() {
        return ModList.get().getMods().stream()
            .filter(info -> {
                String id = info.getModId().toLowerCase(Locale.ROOT);
                String name = info.getDisplayName().toLowerCase(Locale.ROOT);
                return id.equals("realforging")
                    || id.equals("real_forging")
                    || (name.contains("real") && name.contains("forg"));
            })
            .findFirst();
    }

    public static boolean isRealForgingLoaded() {
        return findRealForgingMod().isPresent();
    }

    /** Accept both known legacy namespaces and the exact namespace of the installed release. */
    public static boolean ownsRealForgingNamespace(String namespace) {
        if (namespace == null) return false;
        return namespace.equals("realforging") || namespace.equals("real_forging")
            || findRealForgingMod().map(info -> namespace.equals(info.getModId())).orElse(false);
    }

    public static boolean isOvergearedLoaded() {
        return ModList.get().isLoaded(OVERGEARED_MOD_ID);
    }

    private static boolean isRelevantForgingId(String path) {
        String id = path.toLowerCase(Locale.ROOT);
        return id.contains("heat") || id.contains("ingot") || id.contains("billet")
            || id.contains("steel") || id.contains("iron") || id.contains("bronze")
            || id.contains("copper") || id.contains("tin") || id.contains("blade")
            || id.contains("sword") || id.contains("plate") || id.contains("armor")
            || id.contains("armour") || id.contains("tongs") || id.contains("hammer")
            || id.contains("forge") || id.contains("anvil") || id.contains("quench")
            || id.contains("crucible") || id.contains("flux");
    }

    private static List<String> findItemIds(String namespace) {
        List<String> ids = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key != null && namespace.equals(key.getNamespace())
                && isRelevantForgingId(key.getPath())) {
                ids.add(key.toString());
            }
        }
        return ids;
    }

    private static List<String> findBlockIds(String namespace) {
        List<String> ids = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
            if (key != null && namespace.equals(key.getNamespace())
                && isRelevantForgingId(key.getPath())) {
                ids.add(key.toString());
            }
        }
        return ids;
    }

    private static void sendLines(CommandSourceStack source, String heading, List<String> values, int limit) {
        source.sendSuccess(() -> Component.literal(heading + " (" + values.size() + "):"), false);
        if (values.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  Подходящие записи не найдены."), false);
            return;
        }

        values.stream().limit(limit).forEach(value ->
            source.sendSuccess(() -> Component.literal("  " + value), false)
        );
        if (values.size() > limit) {
            source.sendSuccess(() -> Component.literal("  ... и ещё " + (values.size() - limit)), false);
        }
    }

    private static int inspect(CommandSourceStack source) {
        Optional<IModInfo> realForging = findRealForgingMod();
        if (realForging.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                "Real Forging не найден. Проверь, что JAR установлен в папке mods и игра была перезапущена."
            ), false);
            ModList.get().getMods().stream()
                .filter(info -> {
                    String id = info.getModId().toLowerCase(Locale.ROOT);
                    String name = info.getDisplayName().toLowerCase(Locale.ROOT);
                    return id.contains("real") || name.contains("real") || id.contains("forg");
                })
                .limit(12)
                .forEach(info -> source.sendSuccess(() -> Component.literal(
                    "  Кандидат: " + info.getModId() + " | " + info.getDisplayName()
                        + " | " + info.getVersion()
                ), false));
            return 0;
        }

        IModInfo info = realForging.get();
        String modId = info.getModId();
        source.sendSuccess(() -> Component.literal(
            "Найден Real Forging: " + info.getDisplayName() + " (" + modId + "), версия " + info.getVersion()
        ), false);

        List<String> items = findItemIds(modId);
        List<String> blocks = findBlockIds(modId);
        sendLines(source, "Предметы Real Forging — кандидаты для рецептов", items, 30);
        sendLines(source, "Блоки Real Forging — кандидаты для интеграции", blocks, 20);
        source.sendSuccess(() -> Component.literal(
            "Эти данные нужны для точных связующих рецептов. Нагрев/NBT не изменяется командой."
        ), false);
        return 1;
    }

    private static int inspectHeldItem(CommandSourceStack source)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Возьми выкованный предмет в основную руку."));
            return 0;
        }

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        source.sendSuccess(() -> Component.literal(
            "Предмет в руке: " + (itemId == null ? "unknown" : itemId)
                + " ×" + stack.getCount()
        ), false);

        var tag = stack.getTag();
        if (tag == null || tag.isEmpty()) {
            source.sendSuccess(() -> Component.literal("У предмета нет NBT-данных."), false);
            return 1;
        }

        List<String> keys = new ArrayList<>(tag.getAllKeys());
        keys.sort(String::compareTo);
        source.sendSuccess(() -> Component.literal("NBT (" + keys.size() + " полей):"), false);
        for (String key : keys) {
            String value = String.valueOf(tag.get(key));
            source.sendSuccess(() -> Component.literal("  " + key + " = " + value), false);
        }
        return 1;
    }

    /**
     * Overgeared's shapeless blade-to-weapon recipe intentionally rebuilds its own quality
     * fields, but does not copy unrelated third-party NBT. Restore the Real Forging payload
     * from the Overgeared blade after that recipe crafts the final sword.
     */
    public static void preserveRealForgingData(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!isRealForgingLoaded() || !isOvergearedLoaded()) return;

        ItemStack crafted = event.getCrafting();
        if (crafted.isEmpty()) return;
        ResourceLocation outputId = ForgeRegistries.ITEMS.getKey(crafted.getItem());
        if (outputId == null) return;

        String outputPath = outputId.getPath();
        boolean overgearedTool = OVERGEARED_MOD_ID.equals(outputId.getNamespace())
            && (outputPath.endsWith("_sword") || outputPath.endsWith("_axe")
                || outputPath.endsWith("_pickaxe") || outputPath.endsWith("_shovel")
                || outputPath.endsWith("_hoe"));
        boolean vanillaTool = "minecraft".equals(outputId.getNamespace())
            && Set.of("iron_sword", "golden_sword", "iron_axe", "golden_axe",
                "iron_pickaxe", "golden_pickaxe", "iron_shovel", "golden_shovel",
                "iron_hoe", "golden_hoe").contains(outputPath);
        if (!overgearedTool && !vanillaTool) return;

        CompoundTag outputTag = crafted.getOrCreateTag();
        boolean changed = false;
        var inventory = event.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack ingredient = inventory.getItem(slot);
            if (ingredient.isEmpty()) continue;
            ResourceLocation ingredientId = ForgeRegistries.ITEMS.getKey(ingredient.getItem());
            if (ingredientId == null || !OVERGEARED_MOD_ID.equals(ingredientId.getNamespace())) {
                continue;
            }
            String ingredientPath = ingredientId.getPath();
            if (!ingredientPath.endsWith("_sword_blade") && !ingredientPath.endsWith("_head")) {
                continue;
            }

            CompoundTag sourceTag = ingredient.getTag();
            if (sourceTag == null || sourceTag.isEmpty()) continue;

            for (String key : sourceTag.getAllKeys()) {
                // These are controlled by Overgeared's own craft/quality pipeline.
                if (key.equals("ForgingQuality") || key.equals("Creator")
                    || key.equals("Heated") || key.equals("Polished")
                    || key.equals("Damage")) {
                    continue;
                }

                Tag sourceValue = sourceTag.get(key);
                Tag existingValue = outputTag.get(key);
                if (sourceValue == null) continue;
                if (existingValue instanceof CompoundTag existingCompound
                    && sourceValue instanceof CompoundTag sourceCompound) {
                    mergeCompound(existingCompound, sourceCompound);
                } else {
                    outputTag.put(key, sourceValue.copy());
                }
                changed = true;
            }
        }

        if (changed) {
            crafted.setTag(outputTag);
        }
    }

    private static void mergeCompound(CompoundTag target, CompoundTag source) {
        for (String key : source.getAllKeys()) {
            Tag sourceValue = source.get(key);
            Tag existingValue = target.get(key);
            if (sourceValue == null) continue;
            if (existingValue instanceof CompoundTag existingCompound
                && sourceValue instanceof CompoundTag sourceCompound) {
                mergeCompound(existingCompound, sourceCompound);
            } else {
                target.put(key, sourceValue.copy());
            }
        }
    }

    /**
     * Adds diagnostics without linking against either third-party Java API.
     * Cross-mod item/NBT transfer remains disabled until registry IDs and heat data
     * have been read from the exact installed Real Forging release.
     */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("worldsbeyond")
                .then(Commands.literal("forge")
                    .then(Commands.literal("status")
                        .executes(context -> {
                            boolean realForging = isRealForgingLoaded();
                            boolean overgeared = isOvergearedLoaded();

                            context.getSource().sendSuccess(
                                () -> Component.literal("Кузнечное дело Worlds Beyond:"),
                                false
                            );
                            context.getSource().sendSuccess(
                                () -> Component.literal("Real Forging: "
                                    + (realForging ? "обнаружен" : "не найден")),
                                false
                            );
                            context.getSource().sendSuccess(
                                () -> Component.literal("Overgeared: "
                                    + (overgeared ? "обнаружен" : "не найден")),
                                false
                            );

                            String mode;
                            if (realForging && overgeared) {
                                mode = "Оба мода загружены. Выполни /worldsbeyond forge inspect, "
                                    + "чтобы получить реальные ID предметов и блоков Real Forging.";
                            } else if (realForging || overgeared) {
                                mode = "Для объединённого профиля нужны оба мода. "
                                    + "Сейчас загружен только один из них.";
                            } else {
                                mode = "Поставь оба необязательных мода в папку mods и перезапусти игру.";
                            }

                            context.getSource().sendSuccess(
                                () -> Component.literal(mode),
                                false
                            );
                            return 1;
                        })
                    )
                    .then(Commands.literal("inspect")
                        .executes(context -> inspect(context.getSource()))
                        .then(Commands.literal("held")
                            .executes(context -> inspectHeldItem(context.getSource()))
                        )
                    )
                )
        );
    }
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerCrafted(PlayerEvent.ItemCraftedEvent event) {
        preserveRealForgingData(event);
        ForgingQualitySystem.onCrafted(event);
    }
}
