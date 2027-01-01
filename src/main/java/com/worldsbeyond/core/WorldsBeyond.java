package com.worldsbeyond.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WorldsBeyond.MOD_ID)
public final class WorldsBeyond {
    public static final String MOD_ID = "worldsbeyond";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static int serverTicksUntilTerrainPrune;

    private static final java.util.Map<ServerLevel, FloorContentTask> PENDING_FLOOR_CONTENT =
        new java.util.HashMap<>();

    private static final class FloorContentTask {
        private final int floor;
        private final java.util.List<AdditionalStoryCatalog.Story> stories;
        private int storyIndex;

        private FloorContentTask(int floor) {
            this.floor = floor;
            this.stories = AdditionalStoryCatalog.forFloor(floor);
        }
    }

    private static void queueFloorContent(ServerLevel level, int floor) {
        PENDING_FLOOR_CONTENT.putIfAbsent(level, new FloorContentTask(floor));
    }

    private static void tickFloorContent(ServerLevel level) {
        FloorContentTask task = PENDING_FLOOR_CONTENT.get(level);
        if (task == null) return;
        if (task.storyIndex < task.stories.size()) {
            AdditionalStorySite.ensureStory(level, task.stories.get(task.storyIndex++));
            return;
        }
        // Boss arena search/build is deliberately isolated to its own tick.
        BossArenaSite.ensureFloor(level, task.floor);
        PENDING_FLOOR_CONTENT.remove(level);
    }

    public WorldsBeyond(FMLJavaModLoadingContext context) {
        WorldsBeyondItems.register(context.getModEventBus());
        WorldsBeyondRecipes.register(context.getModEventBus());
        WorldsBeyondMenus.register(context.getModEventBus());
        CapesAndCloaksCuriosCompat.registerValidator();
        QuiverCuriosCompat.registerValidator();
        PotionBeltCuriosCompat.registerValidator();
        WorldsBeyondParticles.register(context.getModEventBus());
        WorldsBeyondNetwork.register();
        DivineSkillIntegrations.bootstrap();
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        serverTicksUntilTerrainPrune = 0;
        WorldsBeyondNetwork.clearRateLimits();
        AdditionalStorySite.clearCache();
        BossArenaSite.clearCache();
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        serverTicksUntilTerrainPrune = 0;
        WorldsBeyondNetwork.clearRateLimits();
        AdditionalStorySite.clearCache();
        BossArenaSite.clearCache();
        FloorPerimeter.clearPendingBuilds();
        PENDING_FLOOR_CONTENT.clear();
    }

    /** Spread large floor-wall construction over server ticks instead of freezing world entry. */
    @SubscribeEvent
    public void buildPendingFloorPerimeters(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            FloorPerimeter.tickIncremental(level, 64);
            tickFloorContent(level);
        }
    }

    @SubscribeEvent
    public void clearPlayerRateLimitsOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WorldsBeyondNetwork.clearPlayerRateLimits(player.getUUID());
        }
    }

    /** Prefix the normal tab-list name without overwriting names supplied by other mods. */
    @SubscribeEvent
    public void formatTitleInTabList(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        TitleCatalog.Title title = TitleCatalog.byId(TitleProgress.activeId(player));
        if (title == null) return;

        Component base = TitleProgress.originalCustomName(player);
        if (base == null) base = event.getDisplayName();
        if (base == null) base = Component.literal(player.getGameProfile().getName());
        Component decorated = Component.literal("[" + title.name() + "] ")
            .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(
                net.minecraft.network.chat.TextColor.fromRgb(title.rarity().color())))
            .append(base);
        event.setDisplayName(decorated);
    }

    /** Initialize title unlocks and send the player's title book state on login. */
    @SubscribeEvent
    public void syncTitlesOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        TitleProgress.refreshUnlocks(player);
        TitleProgress.applyDisplayName(player);
        TitleProgress.applyActiveTitleBonus(player);
        WorldsBeyondNetwork.syncTitles(player);
    }

    /** Keep title progress when Forge replaces the player entity. */
    @SubscribeEvent
    public void copyTitlesOnClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer original
            && event.getEntity() instanceof ServerPlayer replacement) {
            TitleProgress.copyTo(original, replacement);
            WorldsBeyondNetwork.syncTitles(replacement);
        }
    }

    /** Evaluate long-term milestones periodically without doing catalogue work every tick. */
    @SubscribeEvent
    public void updateTitleUnlocks(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 100 != 0) return;
        if (TitleProgress.refreshUnlocks(player)) {
            WorldsBeyondNetwork.syncTitles(player);
        }
    }

    /** Roll one rare patron contract offer per in-game day for each player. */
    @SubscribeEvent
    public void updateDivineQuestOffers(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player)
            || player.tickCount % 200 != 0 || !DivineProgress.hasPatron(player)) return;

        long dayTime = player.level().getDayTime();
        DivineQuestSystem.expireActiveIfNeeded(player, dayTime);
        long day = Math.floorDiv(dayTime, 24000L);
        DivineQuestSystem.Contract offer = DivineQuestSystem.tryCreateDailyOffer(
            player, dayTime,
            new java.util.Random(player.getUUID().getLeastSignificantBits() ^ day));
        if (offer != null) {
            player.sendSystemMessage(Component.literal(
                "Покровитель предлагает редкое поручение: «" + offer.title() + "». "
                    + offer.objective() + ". Награда: " + offer.favorReward()
                    + " благосклонности и +10% текущего ранга. Принять: /worldsbeyond divinequest accept"));
        }
    }

    /**
     * New worlds start directly on floor 1. This runs once per player/world,
     * so normal reconnects and returning from the Overworld do not reset travel.
     */
    @SubscribeEvent
    public void onFirstWorldJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel currentLevel)
            || !currentLevel.dimension().equals(Level.OVERWORLD)) return;

        CompoundTag playerData = player.getPersistentData();
        if (playerData.getBoolean("WorldsBeyondStartedOnFloorOne")) return;

        int floor = FloorProgress.get(player);
        ServerLevel targetFloor = player.getServer().getLevel(FloorOneDimension.keyForFloor(floor));
        if (targetFloor == null) {
            player.sendSystemMessage(Component.literal(
                "Не удалось открыть первый этаж: измерение не загружено. Используй /worldsbeyond enter после проверки файлов измерений."));
            return;
        }

        FloorTestPlatform.ensure(targetFloor);
        FloorBounds.ensureWorldBorder(targetFloor);
        BlockPos spawn = FloorSpawnSite.ensure(targetFloor);
        FloorPerimeter.beginIncremental(targetFloor);
        player.teleportTo(targetFloor, spawn.getX() + 0.5D, spawn.getY() + 1.0D,
            spawn.getZ() + 0.5D, java.util.Set.of(), 0.0F, 0.0F);

        queueFloorContent(targetFloor, floor);
        playerData.putBoolean("WorldsBeyondStartedOnFloorOne", true);
        player.sendSystemMessage(Component.literal(
            "Добро пожаловать в Worlds Beyond! Ты начинаешь путешествие на этаже 1/100."));
    }

    @SubscribeEvent
    public void keepPlayersInsideFloor(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!player.level().dimension().location().getNamespace().equals(MOD_ID)) return;
        String path = player.level().dimension().location().getPath();
        if (!path.startsWith("floor_")) return;
        final int floor;
        try {
            floor = Integer.parseInt(path.substring("floor_".length()));
        } catch (NumberFormatException ignored) {
            return;
        }
        if (floor < 1 || floor > 100) return;
        if (player.tickCount % 20 == 0) {
            FloorBounds.ensureWorldBorder(player.serverLevel());
            if (!PENDING_FLOOR_CONTENT.containsKey(player.serverLevel())) {
                BossArenaSite.discoverNearby(player);
                AdditionalStorySite.discoverNearby(player);
            }
            // Record the player's newly explored map cells once per second.
            // AtlasTerrainMap samples only chunks already loaded around the player.
            AtlasTerrainMap.discoverAroundPlayer(player, player.serverLevel(), floor);
        }
        ServerLevel level = player.serverLevel();
        BlockPos center = level.getSharedSpawnPos();
        double minX = center.getX() + FloorBounds.MIN_OFFSET + 0.5D;
        double maxX = center.getX() + FloorBounds.MAX_OFFSET + 0.5D;
        double minZ = center.getZ() + FloorBounds.MIN_OFFSET + 0.5D;
        double maxZ = center.getZ() + FloorBounds.MAX_OFFSET + 0.5D;
        double x = Math.max(minX, Math.min(maxX, player.getX()));
        double z = Math.max(minZ, Math.min(maxZ, player.getZ()));
        if (x != player.getX() || z != player.getZ()) {
            player.teleportTo(level, x, player.getY(), z, java.util.Set.of(),
                player.getYRot(), player.getXRot());
            CompoundTag playerData = player.getPersistentData();
            long now = level.getGameTime();
            long lastWarning = playerData.getLong("WorldsBeyondBoundaryWarningTick");
            if (lastWarning <= 0L || now < lastWarning || now - lastWarning >= 100L) {
                playerData.putLong("WorldsBeyondBoundaryWarningTick", now);
                player.sendSystemMessage(Component.literal(
                    "Ты достиг границы этажа 128 × 128 чанков."));
            }
        }
    }

    /** Nether and End are intentionally unavailable in Worlds Beyond progression. */
    @SubscribeEvent
    public void preventVanillaDimensionPortals(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getDimension().equals(Level.NETHER) || event.getDimension().equals(Level.END)) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal(
                "Порталы в Незер и Энд отключены. Продолжай путешествие по этажам Worlds Beyond."));
        }
    }

    @SubscribeEvent
    public void onStorySiteInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (BossArenaSite.visit(player, event.getPos())) {
            event.setCanceled(true);
            return;
        }
        if (AdditionalStorySite.visit(player, event.getPos())) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal(
                "Первая зацепка добавлена в Атлас искателя. Продолжай исследовать этот этаж и следуй подсказкам истории."));
        }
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
                .then(Commands.literal("weapon")
                    .then(Commands.literal("toggle")
                        .executes(ctx -> WeaponSheathService.toggle(
                            ctx.getSource().getPlayerOrException()))
                    )
                    .then(Commands.literal("menu")
                        .executes(ctx -> WeaponSheathService.openMenu(
                            ctx.getSource().getPlayerOrException()))
                    )
                )
                .then(Commands.literal("potionbelt")
                    .then(Commands.literal("menu")
                        .executes(ctx -> PotionBeltService.openMenu(
                            ctx.getSource().getPlayerOrException())))
                    .then(Commands.literal("use")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, PotionBeltItem.POCKET_COUNT))
                            .executes(ctx -> PotionBeltService.usePotion(
                                ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "slot") - 1))))
                )
                .then(Commands.literal("enter")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int floor = FloorProgress.get(player);
                        ServerLevel targetFloor = player.getServer().getLevel(
                            FloorOneDimension.keyForFloor(floor));
                        if (targetFloor == null) {
                            ctx.getSource().sendFailure(Component.literal(
                                "Измерение этажа " + floor + " не загружено. Проверь файлы измерений мода."
                            ));
                            return 0;
                        }

                        FloorTestPlatform.ensure(targetFloor);
                        // Keep each floor's playable area at exactly 128x128 chunks.
                        FloorBounds.ensureWorldBorder(targetFloor);
                        BlockPos safeSpawn = FloorSpawnSite.ensure(targetFloor);
                        FloorPerimeter.ensure(targetFloor);
                        player.teleportTo(targetFloor, safeSpawn.getX() + 0.5D, safeSpawn.getY() + 1.0D,
                            safeSpawn.getZ() + 0.5D, java.util.Set.of(), player.getYRot(), player.getXRot());
                        AdditionalStorySite.ensureFloor(targetFloor, floor);
                        BossArenaSite.ensureFloor(targetFloor, floor);
                        player.sendSystemMessage(Component.literal(
                            "Ты прибыл на этаж " + floor + "/100. " + FloorCatalog.getZone(floor).title()
                                + ". " + FloorCatalog.getZone(floor).terrain()
                        ));
                        return 1;
                    })
                )
                .then(Commands.literal("evolution")
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(
                                () -> Component.literal(RaceEvolutionProgress.describe(player)), false);
                            ctx.getSource().sendSuccess(
                                () -> Component.literal(DivineEvolutionProgress.describe(player)), false);
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("origins_race_selected")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.argument("race", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String race = StringArgumentType.getString(ctx, "race");
                            if (!OriginsProgressSync.onRaceSelected(player, race)) {
                                ctx.getSource().sendFailure(Component.literal(
                                    "Не удалось синхронизировать выбранную расу Origins."));
                                return 0;
                            }
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("race")
                    .then(Commands.literal("evolution_chosen")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("race", StringArgumentType.word())
                            .then(Commands.argument("phase", IntegerArgumentType.integer(1, 4))
                                .then(Commands.argument("path", StringArgumentType.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        String race = StringArgumentType.getString(ctx, "race");
                                        int phase = IntegerArgumentType.getInteger(ctx, "phase");
                                        String path = StringArgumentType.getString(ctx, "path");
                                        if (!RaceEvolutionProgress.markChosen(player, race, phase, path)) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                "Расовая форма не продолжает выбранную ветвь или фаза ещё не разблокирована."));
                                            return 0;
                                        }
                                        return 1;
                                    })
                                )
                            )
                        )
                    )
                )
                .then(Commands.literal("deity")
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String patronId = DivineProgress.getPatron(player);
                            if (!DivineProgress.hasPatron(player)) {
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Покровитель ещё не выбран. Выбери его через Origins: /worldsbeyond deity choose. Каталог: /worldsbeyond deity list"),
                                    false);
                            } else {
                                DivineCatalog.Deity deity = DivineCatalog.byId(patronId);
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Твой покровитель: " + deity.name()
                                        + ". Благосклонность: " + DivineProgress.getFavor(player)
                                        + ". Очки пути: " + DivineProgress.getPoints(player)),
                                    false);
                            }
                            return 1;
                        })
                    )
                    .then(Commands.literal("list")
                        .executes(ctx -> {
                            String list = DivineCatalog.all().stream()
                                .map(deity -> deity.id() + " — " + deity.name()
                                    + " (" + deity.pantheon().name() + ")")
                                .collect(java.util.stream.Collectors.joining(", "));
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("Доступные боги: " + list), false);
                            return 1;
                        })
                    )
                    .then(Commands.literal("choose")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (DivineProgress.hasPatron(player)
                                && !OriginsProgressSync.isPatronMigrationRequired(player)) {
                                ctx.getSource().sendFailure(Component.literal(
                                    "Покровитель уже выбран через Origins."));
                                return 0;
                            }
                            if (!OriginsProgressSync.openPatronSelection(player)) {
                                ctx.getSource().sendFailure(Component.literal(
                                    "Сначала выбери расу Worlds Beyond в Origins или проверь, что Origins загрузился."));
                                return 0;
                            }
                            return 1;
                        })
                    )
                    .then(Commands.literal("prompt_patron")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            OriginsProgressSync.promptPatronIfMissing(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
                    )
                    .then(Commands.literal("origins_sync")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("id", StringArgumentType.word())
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String id = StringArgumentType.getString(ctx, "id");
                                if (!OriginsProgressSync.syncChosenPatron(player, id)) {
                                    ctx.getSource().sendFailure(Component.literal(
                                        "Не удалось синхронизировать покровителя: проверь ID или уже выбранного бога."));
                                    return 0;
                                }
                                return 1;
                            })
                        )
                    )
                    .then(Commands.literal("evolution_chosen")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("phase", IntegerArgumentType.integer(1, 4))
                            .then(Commands.argument("path", StringArgumentType.word())
                                .then(Commands.argument("deity", StringArgumentType.word())
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        int phase = IntegerArgumentType.getInteger(ctx, "phase");
                                        String path = StringArgumentType.getString(ctx, "path");
                                        String deity = StringArgumentType.getString(ctx, "deity");
                                        if (!DivineEvolutionProgress.markChosen(player, phase, path, deity)) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                "Божественная форма не продолжает выбранную ветвь или фаза ещё не разблокирована."));
                                            return 0;
                                        }
                                        return 1;
                                    })
                                )
                            )
                        )
                    )
                )
                .then(Commands.literal("wallet")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(CurrencyWallet.describe(player)), false);
                        return 1;
                    })
                    .then(Commands.literal("deposit")
                        .then(Commands.argument("coin", StringArgumentType.word())
                            .executes(ctx -> transferWalletCoins(
                                ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, "coin"),
                                CurrencyWallet.MAX_COMMAND_TRANSFER, true))
                            .then(Commands.argument("amount", IntegerArgumentType.integer(
                                    1, CurrencyWallet.MAX_COMMAND_TRANSFER))
                                .executes(ctx -> transferWalletCoins(
                                    ctx.getSource().getPlayerOrException(),
                                    StringArgumentType.getString(ctx, "coin"),
                                    IntegerArgumentType.getInteger(ctx, "amount"), true)))
                        )
                    )
                    .then(Commands.literal("withdraw")
                        .then(Commands.argument("coin", StringArgumentType.word())
                            .then(Commands.argument("amount", IntegerArgumentType.integer(
                                    1, CurrencyWallet.MAX_COMMAND_TRANSFER))
                                .executes(ctx -> transferWalletCoins(
                                    ctx.getSource().getPlayerOrException(),
                                    StringArgumentType.getString(ctx, "coin"),
                                    IntegerArgumentType.getInteger(ctx, "amount"), false)))
                        )
                    )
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
                .then(Commands.literal("divinequest")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        DivineQuestSystem.Contract active = DivineQuestSystem.getActive(player);
                        DivineQuestSystem.Contract offer = DivineQuestSystem.getOffer(player);
                        if (active != null) {
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("Активное поручение: «" + active.title() + "». "
                                    + active.objective() + ". Прогресс: "
                                    + DivineQuestSystem.getProgress(player) + "/"
                                    + active.requiredProgress()
                                    + ". Отказ: /worldsbeyond divinequest abandon"),
                                false);
                        } else if (offer != null) {
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("Предложение покровителя: «" + offer.title() + "». "
                                    + offer.objective() + ". Принять: /worldsbeyond divinequest accept"),
                                false);
                        } else {
                            ctx.getSource().sendSuccess(
                                () -> Component.literal(DivineProgress.hasPatron(player)
                                    ? "Активного поручения нет. Новое редкое предложение может появиться в следующий игровой день."
                                    : "Сначала выбери божественного покровителя."),
                                false);
                        }
                        return 1;
                    })
                    .then(Commands.literal("accept")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!DivineQuestSystem.acceptOffer(player)) {
                                ctx.getSource().sendFailure(Component.literal(
                                    "Нет доступного предложения или уже выполняется другое поручение."));
                                return 0;
                            }
                            DivineQuestSystem.Contract active = DivineQuestSystem.getActive(player);
                            player.sendSystemMessage(Component.literal(
                                "Поручение принято: «" + active.title() + "». "
                                    + active.objective() + ". Прогресс: 0/" + active.requiredProgress() + "."));
                            return 1;
                        })
                    )
                    .then(Commands.literal("abandon")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!DivineQuestSystem.failActive(player)) {
                                ctx.getSource().sendFailure(Component.literal(
                                    "У тебя нет активного поручения покровителя."));
                                return 0;
                            }
                            player.sendSystemMessage(Component.literal(
                                "Поручение оставлено. Текущий ранг потерял 10% прогресса шкалы."));
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("rank")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(PlayerQuestProgress.getProgressText(player)), false);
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
                .then(Commands.literal("boss")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int floor = FloorProgress.get(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(BossCatalog.describeFloor(floor)), false);
                        return 1;
                    })
                )
                .then(Commands.literal("bossplan")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int floor = FloorProgress.get(player);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal(BossModPlan.describe(floor)), false);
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
                            "Ты покинул этаж " + FloorProgress.get(player) + ". Прогресс сохранён."
                        ));
                        return 1;
                    })
                )
                .then(Commands.literal("admin")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.literal("setrank")
                        .then(Commands.argument("player", EntityArgument.player())
                            .then(Commands.argument("rank", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    String requestedRank = StringArgumentType.getString(ctx, "rank");
                                    if (!PlayerQuestProgress.setRank(target, requestedRank)) {
                                        ctx.getSource().sendFailure(Component.literal(
                                            "Неизвестный ранг. Доступны: "
                                                + String.join(", ", PlayerQuestProgress.rankNames())
                                        ));
                                        return 0;
                                    }
                                    String rank = PlayerQuestProgress.getRank(target);
                                    ctx.getSource().sendSuccess(
                                        () -> Component.literal("Игроку " + target.getGameProfile().getName()
                                            + " установлен ранг " + rank + "."),
                                        true
                                    );
                                    target.sendSystemMessage(Component.literal(
                                        "Твой ранг Worlds Beyond установлен: "
                                            + PlayerQuestProgress.getProgressText(target)
                                    ));
                                    return 1;
                                })
                            )
                        )
                    )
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
                    .then(Commands.literal("preparebook")
                        .then(Commands.argument("player", EntityArgument.player())
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                PlayerQuestProgress.addProgress(target, 100);
                                PlayerTalentProgress.markStoryChapter(target, "round_table");
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Тест книги подготовлен для "
                                        + target.getGameProfile().getName()
                                        + ": установлен минимум ранга D и отмечена сюжетная глава round_table."),
                                    true);
                                target.sendSystemMessage(Component.literal(
                                    "Теперь можно использовать Книгу талантов Рыцарей Круглого стола."
                                ));
                                return 1;
                            })
                        )
                    )
                )
        );
    }

    /** Transfer physical coin items without changing their denomination. */
    private static int transferWalletCoins(ServerPlayer player, String coinId,
                                           int amount, boolean deposit) {
        CurrencyWallet.Coin coin = CurrencyWallet.Coin.byId(coinId);
        if (coin == null) {
            player.sendSystemMessage(Component.literal(
                "Неизвестная монета. Доступны: bronze, silver, gold."));
            return 0;
        }

        int moved = deposit
            ? CurrencyWallet.depositItems(player, coin, amount)
            : CurrencyWallet.withdrawItems(player, coin, amount);
        if (moved <= 0) {
            player.sendSystemMessage(Component.literal(deposit
                ? "Нет подходящих монет в инвентаре или баланс уже заполнен."
                : "Недостаточно монет в кошельке для снятия."));
            return 0;
        }

        player.sendSystemMessage(Component.literal((deposit ? "Внесено в кошелёк: "
            : "Получено из кошелька: ") + moved + " " + coin.displayName() + " монет."));
        return 1;
    }
}
