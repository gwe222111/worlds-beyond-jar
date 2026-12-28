package com.worldsbeyond.core;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Player-facing commands for recovering and inspecting the bound divine artifact. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineArtifactCommands {
    private DivineArtifactCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("worldsbeyond")
            .then(Commands.literal("artifact")
                .then(Commands.literal("status").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineProgress.hasPatron(player)) {
                        context.getSource().sendFailure(Component.literal("Сначала выбери бога-покровителя."));
                        return 0;
                    }
                    String deityId = DivineProgress.getPatron(player);
                    DivineCatalog.Deity deity = DivineCatalog.byId(deityId);
                    DivineArtifactCatalog.Artifact artifact = DivineArtifactCatalog.byDeityId(deityId);
                    int level = DivineProgress.getPathLevel(player);
                    int tier = DivineArtifactSystem.getGrantedTier(player);
                    int next = DivineArtifactSystem.nextTierLevel(tier);
                    String state = tier > 0 ? "Ранг " + tier + "/8" : "Ещё не пробуждён";
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Артефакт " + (deity == null ? deityId : deity.name()) + ": " + state
                            + " | уровень пути " + level + "/" + DivineProgress.MAX_LEVEL
                            + (tier >= 8 ? " | истинная форма открыта" : " | следующий рубеж: уровень " + next)
                            + " | в инвентаре: "
                            + (DivineArtifactSystem.hasArtifactInInventory(player) ? "да" : "нет")),
                        false);
                    if (artifact != null) {
                        context.getSource().sendSuccess(() -> Component.literal(
                            artifact.name() + " — способность: " + artifact.abilityName()), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("claim").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineProgress.hasPatron(player)) {
                        context.getSource().sendFailure(Component.literal("Сначала выбери бога-покровителя."));
                        return 0;
                    }
                    if (!DivineArtifactSystem.claim(player)) {
                        context.getSource().sendFailure(Component.literal(
                            "Артефакт пока не пробуждён. Первый ранг открывается на 5-м уровне Божественного пути."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Твой божественный артефакт возвращён или обновлён до ранга "
                            + DivineArtifactSystem.getGrantedTier(player) + "/8."),
                        false);
                    return 1;
                }))));
    }
}
