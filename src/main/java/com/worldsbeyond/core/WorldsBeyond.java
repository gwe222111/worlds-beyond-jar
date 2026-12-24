package com.worldsbeyond.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WorldsBeyond.MOD_ID)
public final class WorldsBeyond {
    public static final String MOD_ID = "worldsbeyond";

    public WorldsBeyond() {
        WorldsBeyondItems.register(FMLJavaModLoadingContext.get().getModEventBus());
        WorldsBeyondNetwork.register();
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("worldsbeyond")
                .then(Commands.literal("floor")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int floor = FloorProgress.get(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Worlds Beyond: этаж " + floor + " из 100. " + FloorCatalog.describe(floor)),
                            false
                        );
                        return 1;
                    })
                )
                .then(Commands.literal("enter")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel floorOne = player.getServer().getLevel(FloorOneDimension.FLOOR_ONE);
                        if (floorOne == null) {
                            ctx.getSource().sendFailure(Component.literal(
                                "Измерение первого этажа не загружено. Проверь datapack мода."
                            ));
                            return 0;
                        }

                        FloorOneDimension.prepareSpawn(floorOne);
                        FloorProgress.set(player, 1);
                        player.teleportTo(floorOne, 0.5D, 101.0D, 0.5D,
                            java.util.Set.of(), 0.0F, 0.0F);
                        player.sendSystemMessage(Component.literal(
                            "Ты прибыл на этаж 1/100. Здесь лесная зона с обычной сменой погоды."
                        ));
                        return 1;
                    })
                )
                .then(Commands.literal("wallet")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(CurrencyWallet.describe(player)), false);
                        return 1;
                    })
                )
                .then(Commands.literal("quests")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int floor = FloorProgress.get(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(QuestCatalog.describeAt(floor)), false);
                        return 1;
                    })
                )
                .then(Commands.literal("map")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(AtlasDiscovery.describe(player)), false);
                        return 1;
                    })
                )
                .then(Commands.literal("bosses")
                    .executes(ctx -> {
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(BossCatalog.describe()), false);
                        return 1;
                    })
                )
                .then(Commands.literal("leave")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
                        if (overworld == null) {
                            return 0;
                        }
                        BlockPos spawn = overworld.getSharedSpawnPos();
                        player.teleportTo(overworld, spawn.getX() + 0.5D,
                            spawn.getY() + 1.0D, spawn.getZ() + 0.5D,
                            java.util.Set.of(), player.getYRot(), player.getXRot());
                        player.sendSystemMessage(Component.literal(
                            "Ты покинул этаж 1. Прогресс сохранён."
                        ));
                        return 1;
                    })
                )
                .then(Commands.literal("admin")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.literal("setfloor")
                        .then(Commands.argument("player", EntityArgument.player())
                            .then(Commands.argument("floor", IntegerArgumentType.integer(1, 100))
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    int floor = IntegerArgumentType.getInteger(ctx, "floor");
                                    FloorProgress.set(target, floor);
                                    ctx.getSource().sendSuccess(
                                        () -> Component.literal("Игроку " + target.getGameProfile().getName()
                                            + " установлен этаж " + floor + "."),
                                        true
                                    );
                                    target.sendSystemMessage(Component.literal(
                                        "Твой текущий этаж Worlds Beyond: " + floor + "/100"
                                    ));
                                    return 1;
                                })
                            )
                        )
                    )
                    .then(Commands.literal("revealboss")
                        .then(Commands.argument("player", EntityArgument.player())
                            .then(Commands.argument("id", StringArgumentType.word())
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                    .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                String id = StringArgumentType.getString(ctx, "id");
                                                BossCatalog.Boss boss = BossCatalog.byId(id);
                                                if (boss == null) {
                                                    ctx.getSource().sendFailure(Component.literal("Неизвестный ID босса: " + id));
                                                    return 0;
                                                }
                                                int x = IntegerArgumentType.getInteger(ctx, "x");
                                                int y = IntegerArgumentType.getInteger(ctx, "y");
                                                int z = IntegerArgumentType.getInteger(ctx, "z");
                                                boolean added = AtlasDiscovery.discover(target,
                                                    new AtlasDiscovery.Marker(id, boss.name(), boss.floor(),
                                                        target.level().dimension().location().toString(),
                                                        x, y, z, boss.kind().name()));
                                                ctx.getSource().sendSuccess(
                                                    () -> Component.literal(added
                                                        ? "Метка " + boss.name() + " добавлена в атлас игрока."
                                                        : "Эта босс-локация уже открыта в атласе."),
                                                    true);
                                                return 1;
                                            })
                                        )
                                    )
                                )
                            )
                        )
                    )
                    .then(Commands.literal("reset")
                        .then(Commands.argument("player", EntityArgument.player())
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                FloorProgress.set(target, 1);
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Прогресс " + target.getGameProfile().getName()
                                        + " сброшен на этаж 1."),
                                    true
                                );
                                return 1;
                            })
                        )
                    )
                )
        );
    }
}
