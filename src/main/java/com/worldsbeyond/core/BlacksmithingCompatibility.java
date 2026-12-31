package com.worldsbeyond.core;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

/**
 * Optional-mod discovery for the combined Worlds Beyond blacksmithing profile.
 *
 * This class deliberately avoids linking against either third-party mod's Java API.
 * That keeps Worlds Beyond loadable when either optional mod is absent and avoids
 * hard crashes when their APIs change between releases.
 */
public final class BlacksmithingCompatibility {
    public static final String REAL_FORGING_MOD_ID = "realforging";
    public static final String OVERGEARED_MOD_ID = "overgeared";

    private BlacksmithingCompatibility() {
    }

    public static boolean isRealForgingLoaded() {
        return ModList.get().isLoaded(REAL_FORGING_MOD_ID);
    }

    public static boolean isOvergearedLoaded() {
        return ModList.get().isLoaded(OVERGEARED_MOD_ID);
    }

    /**
     * Registers a diagnostics command without adding a mandatory dependency on either mod.
     * The command intentionally reports that cross-mod item/NBT transfer is not enabled yet:
     * that bridge must be validated against the exact Real Forging jar before recipes are added.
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
                                mode = "Оба мода загружены. Сейчас включена безопасная диагностика; "
                                    + "автоматическая передача нагретых заготовок и качества между "
                                    + "модами пока не активирована.";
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
                )
        );
    }
}
