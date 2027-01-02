package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class WorldsBeyondNetwork {
    private static final String VERSION = "12";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "main"),
        () -> VERSION, VERSION::equals, VERSION::equals
    );
    private static int packetId = 0;
    private static final Map<UUID, Long> LAST_TERRAIN_REFRESH = new HashMap<>();
    private static final Map<UUID, Long> LAST_ATLAS_REQUEST = new HashMap<>();
    private static final Map<UUID, Long> LAST_STORY_START = new HashMap<>();
    private static final Map<UUID, Long> LAST_DIVINE_TREE_REQUEST = new HashMap<>();
    private static final Map<UUID, Long> LAST_CLOAK_WARDROBE_REQUEST = new HashMap<>();
    private static final Map<UUID, Long> LAST_CLOAK_HOOD_TOGGLE = new HashMap<>();
    private static final Map<UUID, Long> LAST_PROGRESSION_SELECTION = new HashMap<>();

    private WorldsBeyondNetwork() {}

    private static boolean allowRequest(Map<UUID, Long> timestamps, ServerPlayer player, long cooldownMillis) {
        if (player == null) return false;
        long now = System.currentTimeMillis();
        UUID playerId = player.getUUID();
        Long previous = timestamps.get(playerId);
        if (previous != null && now >= previous && now - previous < cooldownMillis) return false;
        timestamps.put(playerId, now);
        if (timestamps.size() > 512) {
            timestamps.entrySet().removeIf(entry -> now < entry.getValue()
                || now - entry.getValue() > 600_000L);
        }
        return true;
    }

    public static void clearPlayerRateLimits(UUID playerId) {
        if (playerId == null) return;
        LAST_TERRAIN_REFRESH.remove(playerId);
        LAST_ATLAS_REQUEST.remove(playerId);
        LAST_STORY_START.remove(playerId);
        LAST_DIVINE_TREE_REQUEST.remove(playerId);
        LAST_CLOAK_WARDROBE_REQUEST.remove(playerId);
        LAST_CLOAK_HOOD_TOGGLE.remove(playerId);
        LAST_PROGRESSION_SELECTION.remove(playerId);
    }

    public static void clearRateLimits() {
        LAST_TERRAIN_REFRESH.clear();
        LAST_ATLAS_REQUEST.clear();
        LAST_STORY_START.clear();
        LAST_DIVINE_TREE_REQUEST.clear();
        LAST_CLOAK_WARDROBE_REQUEST.clear();
        LAST_CLOAK_HOOD_TOGGLE.clear();
        LAST_PROGRESSION_SELECTION.clear();
    }

    public static void register() {
        CHANNEL.messageBuilder(RequestAtlas.class, packetId++)
            .encoder((msg, buf) -> buf.writeVarInt(msg.floor()))
            .decoder(buf -> new RequestAtlas(buf.readVarInt()))
            .consumerMainThread(RequestAtlas::handle).add();
        CHANNEL.messageBuilder(AtlasData.class, packetId++)
            .encoder(AtlasData::encode).decoder(AtlasData::decode)
            .consumerMainThread(AtlasData::handle).add();
        CHANNEL.messageBuilder(RequestAtlasTerrain.class, packetId++)
            .encoder((msg, buf) -> buf.writeVarInt(msg.floor()))
            .decoder(buf -> new RequestAtlasTerrain(buf.readVarInt()))
            .consumerMainThread(RequestAtlasTerrain::handle).add();
        CHANNEL.messageBuilder(AtlasTerrainData.class, packetId++)
            .encoder(AtlasTerrainData::encode).decoder(AtlasTerrainData::decode)
            .consumerMainThread(AtlasTerrainData::handle).add();
        CHANNEL.messageBuilder(StartAdditionalStory.class, packetId++)
            .encoder(StartAdditionalStory::encode).decoder(StartAdditionalStory::decode)
            .consumerMainThread(StartAdditionalStory::handle).add();
        CHANNEL.messageBuilder(AtlasAnimation.class, packetId++)
            .encoder((msg, buf) -> buf.writeVarInt(msg.action()))
            .decoder(buf -> new AtlasAnimation(buf.readVarInt()))
            .consumerMainThread(AtlasAnimation::handle).add();
        CHANNEL.messageBuilder(RequestDivineTreeState.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new RequestDivineTreeState())
            .consumerMainThread(RequestDivineTreeState::handle).add();
        CHANNEL.messageBuilder(DivineTreeState.class, packetId++)
            .encoder(DivineTreeState::encode)
            .decoder(DivineTreeState::decode)
            .consumerMainThread(DivineTreeState::handle).add();

        CHANNEL.messageBuilder(RequestTitles.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new RequestTitles())
            .consumerMainThread(RequestTitles::handle).add();
        CHANNEL.messageBuilder(SetActiveTitleRequest.class, packetId++)
            .encoder(SetActiveTitleRequest::encode)
            .decoder(SetActiveTitleRequest::decode)
            .consumerMainThread(SetActiveTitleRequest::handle).add();
        CHANNEL.messageBuilder(TitlesData.class, packetId++)
            .encoder(TitlesData::encode)
            .decoder(TitlesData::decode)
            .consumerMainThread(TitlesData::handle).add();

        CHANNEL.messageBuilder(RequestCloakWardrobe.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new RequestCloakWardrobe())
            .consumerMainThread(RequestCloakWardrobe::handle).add();
        CHANNEL.messageBuilder(RequestCloakHoodToggle.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new RequestCloakHoodToggle())
            .consumerMainThread(RequestCloakHoodToggle::handle).add();
        CHANNEL.messageBuilder(SetCloakAppearance.class, packetId++)
            .encoder(SetCloakAppearance::encode)
            .decoder(SetCloakAppearance::decode)
            .consumerMainThread(SetCloakAppearance::handle).add();
        CHANNEL.messageBuilder(CloakWardrobeData.class, packetId++)
            .encoder(CloakWardrobeData::encode)
            .decoder(CloakWardrobeData::decode)
            .consumerMainThread(CloakWardrobeData::handle).add();

        CHANNEL.messageBuilder(OpenRaceSelection.class, packetId++)
            .encoder(OpenRaceSelection::encode).decoder(OpenRaceSelection::decode)
            .consumerMainThread(OpenRaceSelection::handle).add();
        CHANNEL.messageBuilder(OpenDeitySelection.class, packetId++)
            .encoder(OpenDeitySelection::encode).decoder(OpenDeitySelection::decode)
            .consumerMainThread(OpenDeitySelection::handle).add();
        CHANNEL.messageBuilder(OpenEvolutionSelection.class, packetId++)
            .encoder(OpenEvolutionSelection::encode).decoder(OpenEvolutionSelection::decode)
            .consumerMainThread(OpenEvolutionSelection::handle).add();
        CHANNEL.messageBuilder(ChooseRace.class, packetId++)
            .encoder(ChooseRace::encode).decoder(ChooseRace::decode)
            .consumerMainThread(ChooseRace::handle).add();
        CHANNEL.messageBuilder(ChooseDeity.class, packetId++)
            .encoder(ChooseDeity::encode).decoder(ChooseDeity::decode)
            .consumerMainThread(ChooseDeity::handle).add();
        CHANNEL.messageBuilder(ChooseEvolution.class, packetId++)
            .encoder(ChooseEvolution::encode).decoder(ChooseEvolution::decode)
            .consumerMainThread(ChooseEvolution::handle).add();
    }

    public static void requestAtlas() { CHANNEL.sendToServer(new RequestAtlas(-1)); }

    /** Open the server-authoritative cloak wardrobe. */
    public static void requestCloakWardrobe() {
        CHANNEL.sendToServer(new RequestCloakWardrobe());
    }

    /** Synchronize Worlds Beyond's cloak state with Capes & Cloaks' native H-key action. */
    public static void requestCloakHoodToggle() {
        CHANNEL.sendToServer(new RequestCloakHoodToggle());
    }

    /** Ask the server to equip a cloak already owned by the player; empty clears the look. */
    public static void setCloakAppearance(String itemId) {
        CHANNEL.sendToServer(new SetCloakAppearance(itemId == null ? "" : itemId));
    }

    public static void syncCloakWardrobe(ServerPlayer player, List<String> itemIds,
                                         String currentAppearanceId) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new CloakWardrobeData(List.copyOf(itemIds), currentAppearanceId == null ? "" : currentAppearanceId));
    }

    public static void requestTitles() {
        CHANNEL.sendToServer(new RequestTitles());
    }

    public static void setActiveTitle(String titleId) {
        CHANNEL.sendToServer(new SetActiveTitleRequest(titleId == null ? "" : titleId));
    }

    /** Push the current unlocked/equipped title snapshot to one player. */
    public static void syncTitles(ServerPlayer player) {
        if (player == null) return;
        TitleProgress.refreshUnlocks(player);
        List<TitleProgressView> progress = TitleCatalog.all().stream().map(title -> {
            TitleCatalog.Progress value = TitleCatalog.progress(player, title);
            return new TitleProgressView(title.id(), value.current(), value.target());
        }).toList();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new TitlesData(TitleProgress.unlockedIds(player), TitleProgress.activeId(player), progress));
    }
    public static void requestDivineSkillTreeState() {
        CHANNEL.sendToServer(new RequestDivineTreeState());
    }

    /** Push the authoritative progression snapshot to the player's open skill-tree screen. */
    public static void syncDivineSkillTree(ServerPlayer player) {
        if (player == null) return;
        String patronId = DivineProgress.getPatron(player);
        DivineCatalog.Deity patron = DivineCatalog.byId(patronId);
        String patronName = patron == null ? "" : patron.name();
        List<String> unlocked = DivineSkillTree.nodes().stream()
            .filter(node -> DivineSkillTree.hasNode(player, node.id()))
            .map(DivineSkillTree.Node::id).toList();
        List<String> available = DivineSkillTree.nodes().stream()
            .filter(node -> DivineSkillTree.canUnlock(player, node.id()))
            .map(DivineSkillTree.Node::id).toList();
        List<Integer> attributeValues = new ArrayList<>();
        List<Integer> attributeCosts = new ArrayList<>();
        for (DivineProgress.Attribute attribute : DivineProgress.Attribute.values()) {
            attributeValues.add(DivineProgress.getAttributeValue(player, attribute));
            attributeCosts.add(DivineProgress.getAttributeTrainingCost(player, attribute));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new DivineTreeState(DivineProgress.getPathLevel(player), DivineProgress.getPoints(player),
                patronId, patronName, unlocked, available,
                DivineProgress.getTrainingXP(player), DivineProgress.getPathProgressXP(player),
                DivineProgress.getXPForNextPathLevel(player), DivineProgress.getSkillRefunds(player),
                List.copyOf(attributeValues), List.copyOf(attributeCosts)));
    }
    public static void requestAtlasFloor(int floor) {
        requestAtlasPageTurnAnimation();
        CHANNEL.sendToServer(new RequestAtlas(Math.max(1, Math.min(100, floor))));
    }
    public static void requestAtlasTerrainRefresh(int floor) {
        CHANNEL.sendToServer(new RequestAtlasTerrain(Math.max(1, Math.min(100, floor))));
    }
    public static void requestAtlasCloseAnimation() {
        CHANNEL.sendToServer(new AtlasAnimation(0));
    }
    public static void requestAtlasPageTurnAnimation() {
        CHANNEL.sendToServer(new AtlasAnimation(1));
    }
    private static void sendAtlas(ServerPlayer player, int requestedFloor) {
        int viewedFloor = requestedFloor < 1 ? FloorProgress.get(player)
            : Math.max(1, Math.min(100, requestedFloor));
        int highestUnlockedFloor = FloorProgress.getHighestUnlocked(player);
        viewedFloor = Math.min(viewedFloor, highestUnlockedFloor);
        final int atlasFloor = viewedFloor;
        List<AtlasDiscovery.Marker> markers = AtlasDiscovery.discovered(player).stream()
            .filter(marker -> marker.floor() == atlasFloor).toList();
        String patron = DivineProgress.getPatron(player);
        DivineCatalog.Deity deity = DivineCatalog.byId(patron);
        ServerLevel atlasLevel = player.getServer().getLevel(FloorOneDimension.keyForFloor(viewedFloor));
        BlockPos mapCenter = atlasLevel == null ? BlockPos.ZERO
            : atlasLevel.getSharedSpawnPos();
        int mapCenterX = player.serverLevel().dimension().location().equals(
            FloorOneDimension.keyForFloor(viewedFloor).location())
            ? (int) Math.floor(player.getX()) : mapCenter.getX();
        int mapCenterZ = player.serverLevel().dimension().location().equals(
            FloorOneDimension.keyForFloor(viewedFloor).location())
            ? (int) Math.floor(player.getZ()) : mapCenter.getZ();
        // Always request a small map preview around the viewed floor's center.
        // AtlasTerrainMap uses centerX/centerZ, so this also works when viewing
        // another floor while the player remains in their current dimension.
        AtlasTerrainMap.Snapshot terrain = atlasLevel == null
            ? AtlasTerrainMap.empty() : AtlasTerrainMap.sample(player, atlasLevel, viewedFloor,
                mapCenterX, mapCenterZ, true);
        int explorationPercent = atlasLevel == null ? 0
            : AtlasTerrainMap.exploredPercent(player, atlasLevel, viewedFloor);
        List<AdditionalStoryCatalog.Story> stories =
            AdditionalStoryCatalog.forFloor(viewedFloor);
        List<AdditionalStoryProgress.State> states = stories.stream()
            .map(story -> AdditionalStoryProgress.get(player, story.id())).toList();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new AtlasData(markers, deity == null ? "" : deity.name(),
                DivineProgress.getFavor(player), DivineProgress.getPoints(player),
                DivineProgress.getPathLevel(player),
                viewedFloor, mapCenterX, mapCenterZ, highestUnlockedFloor, explorationPercent,
                terrain.biomes(), terrain.heights(), stories, states));
    }
    private static void sendAtlasTerrain(ServerPlayer player, int requestedFloor) {
        int floor = Math.max(1, Math.min(100, requestedFloor));
        if (floor > FloorProgress.getHighestUnlocked(player)) return;
        ServerLevel level = player.getServer().getLevel(FloorOneDimension.keyForFloor(floor));
        if (level == null) return;
        BlockPos spawn = level.getSharedSpawnPos();
        boolean viewingCurrentDimension = player.serverLevel().dimension().location()
            .equals(FloorOneDimension.keyForFloor(floor).location());
        int centerX = viewingCurrentDimension ? (int) Math.floor(player.getX()) : spawn.getX();
        int centerZ = viewingCurrentDimension ? (int) Math.floor(player.getZ()) : spawn.getZ();
        AtlasTerrainMap.Snapshot terrain = AtlasTerrainMap.sample(player, level, floor,
            centerX, centerZ, false);
        int percent = AtlasTerrainMap.exploredPercent(player, level, floor);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new AtlasTerrainData(floor, percent, terrain.biomes(), terrain.heights()));
    }

    /** Open the server-filtered race chooser, preserving compatibility with a saved legacy patron. */
    public static void openRaceSelection(ServerPlayer player) {
        if (player == null) return;
        List<String> allowed = DivineProgress.hasPatron(player)
            ? RacePatronCompatibility.compatibleRaceIds(DivineProgress.getPatron(player))
            : RacePatronCompatibility.allRaceIds();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new OpenRaceSelection(List.copyOf(allowed)));
    }

    /** Open the native deity catalogue, filtered to the player's selected race. */
    public static void openDeitySelection(ServerPlayer player) {
        if (player == null || DivineProgress.hasPatron(player)) return;
        String raceId = RaceEvolutionProgress.getRaceId(player);
        if (!RaceEvolutionProgress.isKnownRace(raceId)) {
            openRaceSelection(player);
            return;
        }
        List<String> allowed = RacePatronCompatibility.compatibleDeities(raceId).stream()
            .map(DivineCatalog.Deity::id).toList();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new OpenDeitySelection(List.copyOf(allowed)));
    }

    public static void openRaceEvolution(ServerPlayer player, int phase, String previousPath) {
        if (player == null || !RaceEvolutionProgress.isKnownRace(RaceEvolutionProgress.getRaceId(player))) return;
        String raceId = RaceEvolutionProgress.getRaceId(player);
        DivineCatalog.Deity patron = DivineCatalog.byId(DivineProgress.getPatron(player));
        boolean specialBranchAvailable = DivineProgress.hasPatron(player)
            && RacePatronCompatibility.isCompatible(raceId, patron);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new OpenEvolutionSelection(false, phase, previousPath == null ? "" : previousPath,
                "", specialBranchAvailable));
    }

    public static void openDivineEvolution(ServerPlayer player, int phase, String previousPath) {
        if (player == null || !DivineProgress.hasPatron(player)) return;
        DivineCatalog.Deity deity = DivineCatalog.byId(DivineProgress.getPatron(player));
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
            new OpenEvolutionSelection(true, phase, previousPath == null ? "" : previousPath,
                deity == null ? "" : deity.name(), false));
    }

    public static void submitRaceChoice(String raceId) {
        CHANNEL.sendToServer(new ChooseRace(raceId == null ? "" : raceId));
    }

    public static void submitDeityChoice(String deityId) {
        CHANNEL.sendToServer(new ChooseDeity(deityId == null ? "" : deityId));
    }

    public static void submitEvolutionChoice(boolean divine, int phase, String path) {
        CHANNEL.sendToServer(new ChooseEvolution(divine, phase, path == null ? "" : path));
    }

    public static void startAdditionalStory(String id) {
        CHANNEL.sendToServer(new StartAdditionalStory(id));
    }

    private record RequestAtlasTerrain(int floor) {
        private static void handle(RequestAtlasTerrain message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_TERRAIN_REFRESH, player, 1500L)) {
                sendAtlasTerrain(player, message.floor());
            }
            context.setPacketHandled(true);
        }
    }

    private record RequestAtlas(int floor) {
        private static void handle(RequestAtlas message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_ATLAS_REQUEST, player, 250L)) {
                sendAtlas(player, message.floor());
            }
            context.setPacketHandled(true);
        }
    }

    private record RequestDivineTreeState() {
        private static void handle(RequestDivineTreeState message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_DIVINE_TREE_REQUEST, player, 350L)) {
                syncDivineSkillTree(player);
            }
            context.setPacketHandled(true);
        }
    }

    private record DivineTreeState(int pathLevel, int points, String patronId, String patronName,
                                   List<String> unlocked, List<String> available,
                                   int trainingXp, int levelProgressXp, int levelRequiredXp,
                                   int skillRefunds, List<Integer> attributeValues,
                                   List<Integer> attributeCosts) {
        private static void encode(DivineTreeState message, FriendlyByteBuf buf) {
            buf.writeVarInt(message.pathLevel());
            buf.writeVarInt(message.points());
            buf.writeUtf(message.patronId(), 64);
            buf.writeUtf(message.patronName(), 128);
            buf.writeVarInt(message.unlocked().size());
            for (String id : message.unlocked()) buf.writeUtf(id, 64);
            buf.writeVarInt(message.available().size());
            for (String id : message.available()) buf.writeUtf(id, 64);
            buf.writeVarInt(message.trainingXp());
            buf.writeVarInt(message.levelProgressXp());
            buf.writeVarInt(message.levelRequiredXp());
            buf.writeVarInt(message.skillRefunds());
            for (int i = 0; i < DivineProgress.Attribute.values().length; i++) {
                buf.writeVarInt(message.attributeValues().get(i));
                buf.writeVarInt(message.attributeCosts().get(i));
            }
        }

        private static DivineTreeState decode(FriendlyByteBuf buf) {
            int pathLevel = Math.max(1, Math.min(DivineProgress.MAX_LEVEL, buf.readVarInt()));
            int points = Math.max(0, Math.min(DivineProgress.MAX_UPGRADE_POINTS, buf.readVarInt()));
            String patronId = buf.readUtf(64);
            String patronName = buf.readUtf(128);
            int unlockedCount = Math.max(0, Math.min(256, buf.readVarInt()));
            List<String> unlocked = new ArrayList<>();
            for (int i = 0; i < unlockedCount; i++) unlocked.add(buf.readUtf(64));
            int availableCount = Math.max(0, Math.min(256, buf.readVarInt()));
            List<String> available = new ArrayList<>();
            for (int i = 0; i < availableCount; i++) available.add(buf.readUtf(64));
            int trainingXp = Math.max(0, Math.min(250_000_000, buf.readVarInt()));
            int levelProgressXp = Math.max(0, Math.min(10000000, buf.readVarInt()));
            int levelRequiredXp = Math.max(0, Math.min(10000000, buf.readVarInt()));
            int skillRefunds = Math.max(0, Math.min(1000, buf.readVarInt()));
            List<Integer> attributeValues = new ArrayList<>();
            List<Integer> attributeCosts = new ArrayList<>();
            for (int i = 0; i < DivineProgress.Attribute.values().length; i++) {
                attributeValues.add(Math.max(0, Math.min(DivineProgress.MAX_ATTRIBUTE, buf.readVarInt())));
                attributeCosts.add(Math.max(0, Math.min(10000000, buf.readVarInt())));
            }
            return new DivineTreeState(pathLevel, points, patronId, patronName,
                List.copyOf(unlocked), List.copyOf(available), trainingXp, levelProgressXp,
                levelRequiredXp, skillRefunds, List.copyOf(attributeValues), List.copyOf(attributeCosts));
        }

        private static void handle(DivineTreeState message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.DivineSkillTreeScreen.updateServerState(
                    message.pathLevel(), message.points(), message.patronId(), message.patronName(),
                    message.unlocked(), message.available(), message.trainingXp(),
                    message.levelProgressXp(), message.levelRequiredXp(), message.skillRefunds(),
                    message.attributeValues(), message.attributeCosts())));
            context.setPacketHandled(true);
        }
    }

    private record StartAdditionalStory(String id) {
        private static void encode(StartAdditionalStory message, FriendlyByteBuf buf) {
            buf.writeUtf(message.id(), 96);
        }
        private static StartAdditionalStory decode(FriendlyByteBuf buf) {
            return new StartAdditionalStory(buf.readUtf(96));
        }
        private static void handle(StartAdditionalStory message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_STORY_START, player, 1500L)) {
                AdditionalStoryCatalog.Story story = AdditionalStoryCatalog.byId(message.id());
                if (story == null || story.floor() != FloorProgress.get(player)) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Эта история недоступна на текущем этаже."));
                } else if (AdditionalStoryProgress.get(player, message.id())
                    == AdditionalStoryProgress.State.ACTIVE) {
                    BlockPos existingSite = AdditionalStorySite.create(player, story);
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        existingSite == null ? "Не удалось найти безопасное место для начала истории."
                            : "История уже начата. Место начала отмечено в Атласе: "
                                + existingSite.getX() + ", " + existingSite.getY() + ", " + existingSite.getZ()));
                } else if (AdditionalStoryProgress.get(player, message.id())
                    == AdditionalStoryProgress.State.COMPLETED) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Эта история уже завершена."));
                } else {
                    BlockPos site = AdditionalStorySite.create(player, story);
                    if (site != null && AdditionalStoryProgress.start(player, message.id())) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "История начата: " + story.title() + ". Найди отмеченную в Атласе случайно размещённую точку "
                                + "и взаимодействуй с кафедрой. " + story.objective()
                                + " Координаты: " + site.getX() + ", " + site.getY() + ", " + site.getZ()));
                    } else {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "Не удалось разместить начало истории в безопасном месте. Попробуй ещё раз."));
                    }
                }
                sendAtlas(player, FloorProgress.get(player));
            }
            context.setPacketHandled(true);
        }
    }


    /** Client requests a synchronized close/page-turn animation on the held Atlas item. */
    private record AtlasAnimation(int action) {
        private static void handle(AtlasAnimation message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                ItemStack stack = player.getMainHandItem();
                if (!(stack.getItem() instanceof ExplorerAtlasItem)) stack = player.getOffhandItem();
                if (stack.getItem() instanceof ExplorerAtlasItem atlas) {
                    long instanceId = GeoItem.getOrAssignId(stack, player.serverLevel());
                    atlas.triggerAnim(player, instanceId, "AtlasActions",
                        message.action() == 1 ? "page_turn" : "close");
                }
            }
            context.setPacketHandled(true);
        }
    }

    private record AtlasTerrainData(int floor, int explorationPercent,
                                    byte[] terrainBiomes, byte[] terrainHeights) {
        private static void encode(AtlasTerrainData message, FriendlyByteBuf buf) {
            buf.writeVarInt(message.floor());
            buf.writeVarInt(message.explorationPercent());
            buf.writeByteArray(message.terrainBiomes());
            buf.writeByteArray(message.terrainHeights());
        }

        private static AtlasTerrainData decode(FriendlyByteBuf buf) {
            return new AtlasTerrainData(buf.readVarInt(), buf.readVarInt(),
                buf.readByteArray(2048), buf.readByteArray(2048));
        }

        private static void handle(AtlasTerrainData message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.AtlasScreen.updateTerrain(message.floor(),
                    message.explorationPercent(), message.terrainBiomes(), message.terrainHeights())));
            context.setPacketHandled(true);
        }
    }

    public record AtlasData(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points, int pathLevel, int floor, int playerX, int playerZ,
                            int highestUnlockedFloor, int explorationPercent,
                            byte[] terrainBiomes, byte[] terrainHeights,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        private static void encode(AtlasData message, FriendlyByteBuf buf) {
            buf.writeVarInt(message.markers().size());
            for (AtlasDiscovery.Marker marker : message.markers()) {
                buf.writeUtf(marker.id()); buf.writeUtf(marker.name()); buf.writeVarInt(marker.floor());
                buf.writeUtf(marker.dimension()); buf.writeInt(marker.x()); buf.writeInt(marker.y());
                buf.writeInt(marker.z()); buf.writeUtf(marker.kind());
            }
            buf.writeUtf(message.patronName(), 128);
            buf.writeVarInt(message.favor()); buf.writeVarInt(message.points());
            buf.writeVarInt(message.pathLevel());
            buf.writeVarInt(message.floor());
            buf.writeInt(message.playerX()); buf.writeInt(message.playerZ());
            buf.writeVarInt(message.highestUnlockedFloor());
            buf.writeVarInt(message.explorationPercent());
            buf.writeByteArray(message.terrainBiomes());
            buf.writeByteArray(message.terrainHeights());
            buf.writeVarInt(message.stories().size());
            for (int i = 0; i < message.stories().size(); i++) {
                AdditionalStoryCatalog.Story story = message.stories().get(i);
                buf.writeUtf(story.id(), 96); buf.writeVarInt(story.floor());
                buf.writeVarInt(story.difficulty().ordinal()); buf.writeVarInt(story.type().ordinal());
                buf.writeUtf(story.title(), 128);
                buf.writeUtf(story.description(), 256); buf.writeUtf(story.objective(), 256);
                buf.writeUtf(story.reward(), 256);
                buf.writeVarInt(message.storyStates().get(i).ordinal());
            }
        }

        private static AtlasData decode(FriendlyByteBuf buf) {
            int count = Math.min(buf.readVarInt(), 512);
            List<AtlasDiscovery.Marker> markers = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                markers.add(new AtlasDiscovery.Marker(buf.readUtf(128), buf.readUtf(256),
                    buf.readVarInt(), buf.readUtf(256), buf.readInt(), buf.readInt(),
                    buf.readInt(), buf.readUtf(64)));
            }
            String patron = buf.readUtf(128);
            int favor = buf.readVarInt(), points = buf.readVarInt();
            int pathLevel = Math.max(1, Math.min(DivineProgress.MAX_LEVEL, buf.readVarInt()));
            int floor = buf.readVarInt();
            int playerX = buf.readInt(), playerZ = buf.readInt();
            int highestUnlockedFloor = Math.max(1, Math.min(100, buf.readVarInt()));
            int explorationPercent = Math.max(0, Math.min(100, buf.readVarInt()));
            byte[] terrainBiomes = buf.readByteArray(2048);
            byte[] terrainHeights = buf.readByteArray(2048);
            int storyCount = Math.min(buf.readVarInt(), 5);
            List<AdditionalStoryCatalog.Story> stories = new ArrayList<>();
            List<AdditionalStoryProgress.State> states = new ArrayList<>();
            for (int i = 0; i < storyCount; i++) {
                String id = buf.readUtf(96); int storyFloor = buf.readVarInt();
                int difficulty = Math.max(0, Math.min(3, buf.readVarInt()));
                int type = Math.max(0, Math.min(5, buf.readVarInt()));
                stories.add(new AdditionalStoryCatalog.Story(id, storyFloor,
                    AdditionalStoryCatalog.Difficulty.values()[difficulty],
                    AdditionalStoryCatalog.StoryType.values()[type], buf.readUtf(128),
                    buf.readUtf(256), buf.readUtf(256), buf.readUtf(256)));
                int state = Math.max(0, Math.min(2, buf.readVarInt()));
                states.add(AdditionalStoryProgress.State.values()[state]);
            }
            return new AtlasData(List.copyOf(markers), patron, favor, points, pathLevel, floor, playerX, playerZ,
                highestUnlockedFloor, explorationPercent, terrainBiomes, terrainHeights,
                List.copyOf(stories), List.copyOf(states));
        }

        private static void handle(AtlasData message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.AtlasScreen.open(message.markers(),
                    message.patronName(), message.favor(), message.points(), message.pathLevel(), message.floor(),
                    message.playerX(), message.playerZ(), message.highestUnlockedFloor(),
                    message.explorationPercent(), message.terrainBiomes(), message.terrainHeights(),
                    message.stories(), message.storyStates())));
            context.setPacketHandled(true);
        }
    }
    private record RequestTitles() {
        private static void handle(RequestTitles message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) syncTitles(player);
            context.setPacketHandled(true);
        }
    }

    private record SetActiveTitleRequest(String id) {
        private static void encode(SetActiveTitleRequest message, FriendlyByteBuf buf) {
            buf.writeUtf(message.id(), 64);
        }

        private static SetActiveTitleRequest decode(FriendlyByteBuf buf) {
            return new SetActiveTitleRequest(buf.readUtf(64));
        }

        private static void handle(SetActiveTitleRequest message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                TitleProgress.refreshUnlocks(player);
                if (!TitleProgress.setActive(player, message.id())) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Этот титул ещё не открыт или больше не существует."));
                }
                syncTitles(player);
            }
            context.setPacketHandled(true);
        }
    }

    private record TitleProgressView(String id, int current, int target) {}

    private record TitlesData(List<String> unlocked, String activeId,
                              List<TitleProgressView> progress) {
        private static void encode(TitlesData message, FriendlyByteBuf buf) {
            buf.writeVarInt(message.unlocked().size());
            for (String id : message.unlocked()) buf.writeUtf(id, 64);
            buf.writeUtf(message.activeId(), 64);
            buf.writeVarInt(message.progress().size());
            for (TitleProgressView entry : message.progress()) {
                buf.writeUtf(entry.id(), 64);
                buf.writeVarInt(entry.current());
                buf.writeVarInt(entry.target());
            }
        }

        private static TitlesData decode(FriendlyByteBuf buf) {
            int count = Math.max(0, Math.min(128, buf.readVarInt()));
            List<String> unlocked = new ArrayList<>();
            for (int i = 0; i < count; i++) unlocked.add(buf.readUtf(64));
            String activeId = buf.readUtf(64);
            int progressCount = Math.max(0, Math.min(128, buf.readVarInt()));
            List<TitleProgressView> progress = new ArrayList<>();
            for (int i = 0; i < progressCount; i++) {
                progress.add(new TitleProgressView(buf.readUtf(64),
                    Math.max(0, buf.readVarInt()), Math.max(1, buf.readVarInt())));
            }
            return new TitlesData(List.copyOf(unlocked), activeId, List.copyOf(progress));
        }

        private static void handle(TitlesData message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                Map<String, TitleCatalog.Progress> progress = new HashMap<>();
                for (TitleProgressView entry : message.progress()) {
                    progress.put(entry.id(), new TitleCatalog.Progress(entry.current(), entry.target()));
                }
                com.worldsbeyond.client.TitleClientState.update(
                    new java.util.HashSet<>(message.unlocked()), message.activeId(), progress);
            }));
            context.setPacketHandled(true);
        }
    }


    private record RequestCloakHoodToggle() {
        private static void handle(RequestCloakHoodToggle message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_CLOAK_HOOD_TOGGLE, player, 250L)) {
                switch (CloakConditionSystem.toggleHood(player)) {
                    case NO_CLOAK -> player.displayClientMessage(
                        Component.translatable("message.worldsbeyond.cloak_hood.no_cloak"), true);
                    case RAISED -> player.displayClientMessage(
                        Component.translatable("message.worldsbeyond.cloak_hood.raised"), true);
                    case LOWERED -> player.displayClientMessage(
                        Component.translatable("message.worldsbeyond.cloak_hood.lowered"), true);
                    case NO_HOOD -> { /* Capes & Cloaks may use H for another cloak ability. */ }
                }
            }
            context.setPacketHandled(true);
        }
    }

    private record RequestCloakWardrobe() {
        private static void handle(RequestCloakWardrobe message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_CLOAK_WARDROBE_REQUEST, player, 350L)) {
                CloakWardrobeService.open(player);
            }
            context.setPacketHandled(true);
        }
    }

    private record SetCloakAppearance(String itemId) {
        private static void encode(SetCloakAppearance message, FriendlyByteBuf buf) {
            buf.writeUtf(message.itemId(), 128);
        }

        private static SetCloakAppearance decode(FriendlyByteBuf buf) {
            return new SetCloakAppearance(buf.readUtf(128));
        }

        private static void handle(SetCloakAppearance message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_CLOAK_WARDROBE_REQUEST, player, 250L)) {
                CloakWardrobeService.setAppearance(player, message.itemId());
            }
            context.setPacketHandled(true);
        }
    }

    private record CloakWardrobeData(List<String> itemIds, String currentAppearanceId) {
        private static void encode(CloakWardrobeData message, FriendlyByteBuf buf) {
            buf.writeVarInt(Math.min(64, message.itemIds().size()));
            for (int i = 0; i < Math.min(64, message.itemIds().size()); i++) {
                buf.writeUtf(message.itemIds().get(i), 128);
            }
            buf.writeUtf(message.currentAppearanceId(), 128);
        }

        private static CloakWardrobeData decode(FriendlyByteBuf buf) {
            int count = Math.max(0, Math.min(64, buf.readVarInt()));
            List<String> itemIds = new ArrayList<>();
            for (int i = 0; i < count; i++) itemIds.add(buf.readUtf(128));
            return new CloakWardrobeData(List.copyOf(itemIds), buf.readUtf(128));
        }

        private static void handle(CloakWardrobeData message,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.CloakWardrobeScreen.open(
                    message.itemIds(), message.currentAppearanceId())));
            context.setPacketHandled(true);
        }
    }


    private record OpenRaceSelection(List<String> allowedRaceIds) {
        private static void encode(OpenRaceSelection message, FriendlyByteBuf buf) {
            buf.writeVarInt(Math.min(32, message.allowedRaceIds().size()));
            for (int i = 0; i < Math.min(32, message.allowedRaceIds().size()); i++) {
                buf.writeUtf(message.allowedRaceIds().get(i), 64);
            }
        }
        private static OpenRaceSelection decode(FriendlyByteBuf buf) {
            int count = Math.max(0, Math.min(32, buf.readVarInt()));
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < count; i++) ids.add(buf.readUtf(64));
            return new OpenRaceSelection(List.copyOf(ids));
        }
        private static void handle(OpenRaceSelection message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.RaceClientScreens.open(message.allowedRaceIds())));
            context.setPacketHandled(true);
        }
    }

    private record OpenDeitySelection(List<String> allowedDeityIds) {
        private static void encode(OpenDeitySelection message, FriendlyByteBuf buf) {
            buf.writeVarInt(Math.min(128, message.allowedDeityIds().size()));
            for (int i = 0; i < Math.min(128, message.allowedDeityIds().size()); i++) {
                buf.writeUtf(message.allowedDeityIds().get(i), 64);
            }
        }
        private static OpenDeitySelection decode(FriendlyByteBuf buf) {
            int count = Math.max(0, Math.min(128, buf.readVarInt()));
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < count; i++) ids.add(buf.readUtf(64));
            return new OpenDeitySelection(List.copyOf(ids));
        }
        private static void handle(OpenDeitySelection message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.DivineClientScreens.openSelection(message.allowedDeityIds())));
            context.setPacketHandled(true);
        }
    }

    private record OpenEvolutionSelection(boolean divine, int phase, String previousPath,
                                           String subject, boolean specialBranchAvailable) {
        private static void encode(OpenEvolutionSelection message, FriendlyByteBuf buf) {
            buf.writeBoolean(message.divine());
            buf.writeVarInt(message.phase());
            buf.writeUtf(message.previousPath(), 8);
            buf.writeUtf(message.subject(), 128);
            buf.writeBoolean(message.specialBranchAvailable());
        }
        private static OpenEvolutionSelection decode(FriendlyByteBuf buf) {
            boolean divine = buf.readBoolean();
            int phase = Math.max(1, Math.min(4, buf.readVarInt()));
            String previous = buf.readUtf(8);
            String subject = buf.readUtf(128);
            boolean special = buf.readBoolean();
            return new OpenEvolutionSelection(divine, phase, previous, subject, special);
        }
        private static void handle(OpenEvolutionSelection message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.EvolutionSelectionScreen.open(
                    message.divine(), message.phase(), message.previousPath(), message.subject(),
                    message.specialBranchAvailable())));
            context.setPacketHandled(true);
        }
    }

    private record ChooseRace(String raceId) {
        private static void encode(ChooseRace message, FriendlyByteBuf buf) { buf.writeUtf(message.raceId(), 64); }
        private static ChooseRace decode(FriendlyByteBuf buf) { return new ChooseRace(buf.readUtf(64)); }
        private static void handle(ChooseRace message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_PROGRESSION_SELECTION, player, 500L)) {
                if (RaceEvolutionProgress.chooseRace(player, message.raceId())) {
                    if (!DivineProgress.hasPatron(player)) openDeitySelection(player);
                } else {
                    player.sendSystemMessage(Component.literal("Не удалось выбрать эту расу. Возможно, выбор уже закреплён или раса несовместима с покровителем."));
                }
            }
            context.setPacketHandled(true);
        }
    }

    private record ChooseDeity(String deityId) {
        private static void encode(ChooseDeity message, FriendlyByteBuf buf) { buf.writeUtf(message.deityId(), 64); }
        private static ChooseDeity decode(FriendlyByteBuf buf) { return new ChooseDeity(buf.readUtf(64)); }
        private static void handle(ChooseDeity message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_PROGRESSION_SELECTION, player, 500L)) {
                if (!DivineProgress.choosePatron(player, message.deityId())) {
                    player.sendSystemMessage(Component.literal("Бог недоступен для выбранной расы или покровитель уже закреплён."));
                }
            }
            context.setPacketHandled(true);
        }
    }

    private record ChooseEvolution(boolean divine, int phase, String path) {
        private static void encode(ChooseEvolution message, FriendlyByteBuf buf) {
            buf.writeBoolean(message.divine());
            buf.writeVarInt(message.phase());
            buf.writeUtf(message.path(), 8);
        }
        private static ChooseEvolution decode(FriendlyByteBuf buf) {
            boolean divine = buf.readBoolean();
            int phase = Math.max(1, Math.min(4, buf.readVarInt()));
            return new ChooseEvolution(divine, phase, buf.readUtf(8));
        }
        private static void handle(ChooseEvolution message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && allowRequest(LAST_PROGRESSION_SELECTION, player, 500L)) {
                boolean accepted = message.divine()
                    ? DivineEvolutionProgress.markChosen(player, message.phase(), message.path(),
                        DivineProgress.getPatron(player))
                    : RaceEvolutionProgress.markChosen(player, RaceEvolutionProgress.getRaceId(player),
                        message.phase(), message.path());
                if (!accepted) player.sendSystemMessage(Component.literal(
                    "Эта ветвь сейчас недоступна, уже закреплена или не продолжает предыдущую эволюцию."));
            }
            context.setPacketHandled(true);
        }
    }

}
