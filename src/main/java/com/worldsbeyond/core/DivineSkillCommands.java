package com.worldsbeyond.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Commands for the Dimraeth-style train-to-level Divine Path and connected skill tree. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineSkillCommands {
    private DivineSkillCommands() {}

    private static int invokeActiveSkill(ServerPlayer player, String skillId,
                                         net.minecraft.commands.CommandSourceStack source) {
        if (!DivineSkillTree.nodes().stream().anyMatch(node ->
            node.type() == DivineSkillTree.NodeType.ACTIVE && node.id().equals(skillId))) {
            source.sendFailure(Component.literal(
                "Неизвестный активный навык. Используй: patron_awakening, divine_burst или divine_ward."));
            return 0;
        }
        if (!DivineSkillIntegrations.invokeActiveSkill(player, skillId)) {
            source.sendFailure(Component.literal(
                "Навык недоступен: проверь открытие узла, наличие божественного артефакта в руке и перезарядку."));
            return 0;
        }
        String label = switch (skillId) {
            case "patron_awakening" -> "Умение покровителя";
            case "divine_burst" -> "Божественный всплеск";
            case "divine_ward" -> "Небесный барьер";
            default -> skillId;
        };
        source.sendSuccess(() -> Component.literal("Активирован навык: " + label + "."), false);
        return 1;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("worldsbeyond")
            .then(Commands.literal("divine")
                .then(Commands.literal("max")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        if (!DivineProgress.hasPatron(player)) {
                            context.getSource().sendFailure(Component.literal(
                                "Сначала выбери бога-покровителя, затем используй эту команду."));
                            return 0;
                        }
                        DivineProgress.setMaxProgress(player);
                        WorldsBeyondNetwork.syncDivineSkillTree(player);
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Тестовый максимум: уровень 364, характеристики 99, 729 очков и открыты все 253 узла дерева."),
                            false);
                        return 1;
                    }))
                .then(Commands.literal("train")
                    .then(Commands.argument("attribute", StringArgumentType.word()).executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        if (!DivineProgress.hasPatron(player)) {
                            context.getSource().sendFailure(Component.literal(
                                "Сначала выбери бога-покровителя."));
                            return 0;
                        }
                        String id = StringArgumentType.getString(context, "attribute");
                        DivineProgress.Attribute attribute = DivineProgress.Attribute.byId(id);
                        if (attribute == null) {
                            context.getSource().sendFailure(Component.literal(
                                "Неизвестная характеристика. Доступно: strength, physique, agility, intelligence, memory, charisma, energy, adventure."));
                            return 0;
                        }
                        int cost = DivineProgress.getAttributeTrainingCost(player, attribute);
                        int current = DivineProgress.getAttributeValue(player, attribute);
                        if (!DivineProgress.trainAttribute(player, attribute)) {
                            String reason = current >= DivineProgress.MAX_ATTRIBUTE
                                ? "Характеристика уже достигла максимума 99."
                                : "Не хватает очков прокачки. Нужно " + cost
                                    + ", доступно " + DivineProgress.getPoints(player) + ".";
                            context.getSource().sendFailure(Component.literal(reason));
                            WorldsBeyondNetwork.syncDivineSkillTree(player);
                            return 0;
                        }
                        context.getSource().sendSuccess(() -> Component.literal(
                            attribute.displayName() + " повышена до " + (current + 1)
                                + ". Потрачено " + cost + " очков прокачки. Уровень пути: "
                                + DivineProgress.getPathLevel(player) + "/"
                                + DivineProgress.MAX_LEVEL + ", очки прокачки: "
                                + DivineProgress.getPoints(player) + "."),
                            false);
                        WorldsBeyondNetwork.syncDivineSkillTree(player);
                        return 1;
                    })))
                .then(Commands.literal("stats").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!DivineProgress.hasPatron(player)) {
                        context.getSource().sendFailure(Component.literal("Сначала выбери бога-покровителя."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Божественный путь " + DivineProgress.getPathLevel(player) + "/"
                            + DivineProgress.MAX_LEVEL + " | опыт: "
                            + DivineProgress.getTrainingXP(player) + " XP всего получено, "
                            + DivineProgress.getPathProgressXP(player) + "/"
                            + DivineProgress.getXPForNextPathLevel(player) + " XP до уровня | очки прокачки: "
                            + DivineProgress.getPoints(player) + "/" + DivineProgress.MAX_UPGRADE_POINTS
                            + " (всего заработано " + DivineProgress.getPointsEarned(player)
                            + ") | бесплатные сбросы: "
                            + DivineProgress.getSkillRefunds(player)),
                        false);
                    for (DivineProgress.Attribute attribute : DivineProgress.Attribute.values()) {
                        context.getSource().sendSuccess(() -> Component.literal(
                            attribute.displayName() + ": "
                                + DivineProgress.getAttributeValue(player, attribute) + "/"
                                + DivineProgress.MAX_ATTRIBUTE + " | следующая тренировка: "
                                + DivineProgress.getAttributeTrainingCost(player, attribute) + " очков прокачки"),
                            false);
                    }
                    return 1;
                }))
                .then(Commands.literal("refund_attributes").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (DivineProgress.refundAttributes(player)) {
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Полный сброс Божественного пути: уровень 1, выдано 1 стартовое очко из 729, характеристики и узлы сброшены, артефакт снова запечатан. История полученного XP сохранена. Потрачено 500 золотых монет."),
                            false);
                        WorldsBeyondNetwork.syncDivineSkillTree(player);
                        return 1;
                    }
                    context.getSource().sendFailure(Component.literal(
                        "Сброс невозможен: нужен уже развитый Божественный путь и 500 золотых монет."));
                    return 0;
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
                        "Божественный путь " + DivineProgress.getPathLevel(player) + "/"
                            + DivineProgress.MAX_LEVEL + " | очки "
                            + DivineProgress.getPoints(player) + "/" + DivineProgress.MAX_UPGRADE_POINTS
                            + " | открыто " + DivineSkillTree.unlockedCount(player) + "/253"),
                        false);
                    for (DivineSkillTree.NodeType type : DivineSkillTree.NodeType.values()) {
                        String label = switch (type) {
                            case ACTIVE -> "Активные навыки";
                            case PASSIVE -> "Пассивные навыки";
                            case ATTRIBUTE -> "Узлы характеристик";
                        };
                        int total = (int) DivineSkillTree.nodes().stream()
                            .filter(node -> node.type() == type).count();
                        int opened = DivineSkillTree.unlockedCount(player, type);
                        int available = DivineSkillTree.availableCount(player, type);
                        context.getSource().sendSuccess(() -> Component.literal(
                            label + ": " + opened + "/" + total + " открыто, "
                                + available + " доступно сейчас."), false);
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Стоимость всех узлов: " + DivineSkillTree.totalNodeCost()
                            + " очков; остаётся " + (DivineProgress.MAX_UPGRADE_POINTS
                            - DivineSkillTree.totalNodeCost())
                            + " очков на прямое обучение характеристик при полном бюджете."),
                        false);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Для просмотра всего дерева открой Атлас → Божественный путь. Команды: "
                            + "/worldsbeyond skills unlock <node_id> и "
                            + "/worldsbeyond skills invoke <patron_awakening|divine_burst|divine_ward>."),
                        false);
                    if (ability != null) {
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Способность покровителя: " + ability.name() + " — " + ability.description()), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("unlock")
                    .then(Commands.argument("node", StringArgumentType.word()).executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        String id = StringArgumentType.getString(context, "node");
                        if (DivineSkillTree.unlock(player, id)) {
                            context.getSource().sendSuccess(() -> Component.literal(
                                "Улучшение открыто: " + id + ". Осталось очков: " + DivineProgress.getPoints(player)
                                    + "/" + DivineProgress.MAX_UPGRADE_POINTS), false);
                            WorldsBeyondNetwork.syncDivineSkillTree(player);
                            return 1;
                        }
                        context.getSource().sendFailure(Component.literal(
                            "Не удалось открыть узел. Проверь покровителя, очки, уровень пути и предыдущие узлы: /worldsbeyond skills list"));
                        WorldsBeyondNetwork.syncDivineSkillTree(player);
                        return 0;
                    })))
                .then(Commands.literal("refund").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    int restored = DivineSkillTree.refund(player);
                    if (restored < 0) {
                        context.getSource().sendFailure(Component.literal(
                            "Сброс невозможен: нет открытых узлов или не хватает бесплатного сброса/золотых монет."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Древо сброшено. Возвращено очков: " + restored
                            + ". Доступно очков: " + DivineProgress.getPoints(player)
                            + ". Очки прокачки: " + DivineProgress.getPoints(player) + "/"
                            + DivineProgress.MAX_UPGRADE_POINTS
                            + ". Бесплатных сбросов осталось: " + DivineProgress.getSkillRefunds(player) + "."),
                        false);
                    WorldsBeyondNetwork.syncDivineSkillTree(player);
                    return 1;
                }))
                .then(Commands.literal("invoke")
                    .executes(context -> invokeActiveSkill(context.getSource().getPlayerOrException(), "patron_awakening",
                        context.getSource()))
                    .then(Commands.argument("skill", StringArgumentType.word()).executes(context ->
                        invokeActiveSkill(context.getSource().getPlayerOrException(),
                            StringArgumentType.getString(context, "skill"), context.getSource()))))
            ));
    }
}
