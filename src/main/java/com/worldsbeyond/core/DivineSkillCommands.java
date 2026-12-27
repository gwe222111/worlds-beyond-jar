package com.worldsbeyond.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Commands for inspecting and spending Divine Path skill-tree points. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineSkillCommands {
    private DivineSkillCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("worldsbeyond")
            .then(Commands.literal("divine")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("max").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineProgress.hasPatron(player)) {
                        context.getSource().sendFailure(Component.literal(
                            "Сначала выбери бога-покровителя, затем используй эту команду."));
                        return 0;
                    }
                    DivineProgress.setMaxProgress(player);
                    WorldsBeyondNetwork.syncDivineSkillTree(player);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Божественный путь повышен до максимального уровня 40. Благосклонность: 10000, очки навыков: 10000."),
                        false);
                    return 1;
                })))
            .then(Commands.literal("skills")
                .then(Commands.literal("list").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineProgress.hasPatron(player)) {
                        context.getSource().sendFailure(Component.literal("Сначала выбери бога-покровителя."));
                        return 0;
                    }
                    DivineAbilityCatalog.Ability ability =
                        DivineAbilityCatalog.byDeityId(DivineProgress.getPatron(player));
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Древо покровителя — уровень пути " + DivineProgress.getPathLevel(player)
                            + ", очки навыков: " + DivineProgress.getPoints(player)
                            + ", открыто узлов: " + DivineSkillTree.unlockedCount(player) + "/"
                            + DivineSkillTree.nodes().size()
                            + ", ранг божественного умения: " + DivineSkillTree.abilityRank(player) + "/4"),
                        false);
                    if (ability != null) {
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Уникальное умение: " + ability.name() + " — " + ability.description()), false);
                    }
                    for (DivineSkillTree.Node node : DivineSkillTree.nodes()) {
                        boolean open = DivineSkillTree.hasNode(player, node.id());
                        context.getSource().sendSuccess(() -> Component.literal(
                            (open ? "§a[ОТКРЫТО] " : "§7[ЗАКРЫТО] ") + node.id() + " — "
                                + node.name() + " | " + node.description() + " | цена "
                                + node.cost() + ", уровень " + node.requiredLevel()
                                + (node.prerequisite().isBlank() ? "" : ", нужно: " + node.prerequisite())),
                            false);
                    }
                    return 1;
                }))
                .then(Commands.literal("unlock")
                    .then(Commands.argument("node", StringArgumentType.word()).executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        String id = StringArgumentType.getString(context, "node");
                        if (DivineSkillTree.unlock(player, id)) {
                            context.getSource().sendSuccess(() -> Component.literal(
                                "Навык открыт: " + id + ". Осталось очков: " + DivineProgress.getPoints(player)), false);
                            WorldsBeyondNetwork.syncDivineSkillTree(player);
                            return 1;
                        }
                        context.getSource().sendFailure(Component.literal(
                            "Не удалось открыть узел. Проверь покровителя, очки, уровень пути и предыдущие узлы: /worldsbeyond skills list"));
                        WorldsBeyondNetwork.syncDivineSkillTree(player);
                        return 0;
                    })))
                .then(Commands.literal("invoke").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineSkillTree.hasActivePatronAbility(player)) {
                        context.getSource().sendFailure(Component.literal(
                            "Сначала открой узел patron_awakening в древе навыков."));
                        return 0;
                    }
                    if (!DivineSkillIntegrations.invokePatronAbility(player)) {
                        context.getSource().sendFailure(Component.literal(
                            "Способность ещё перезаряжается или покровитель не выбран."));
                        return 0;
                    }
                    DivineAbilityCatalog.Ability ability =
                        DivineAbilityCatalog.byDeityId(DivineProgress.getPatron(player));
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Применено божественное умение: " + (ability == null ? "Покровитель" : ability.name())
                            + ". Ранг усиления: " + DivineSkillTree.abilityRank(player) + "/4."), false);
                    return 1;
                }))
            ));
    }
}
