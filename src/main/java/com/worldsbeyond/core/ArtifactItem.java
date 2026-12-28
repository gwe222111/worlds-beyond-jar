package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.List;

/** Lore-rich milestone artifact. The tooltip describes its intended passive power and origin. */
public final class ArtifactItem extends Item {
    private final String id;

    public ArtifactItem(String id) {
        super(new Item.Properties().stacksTo(1));
        this.id = id;
    }



    @Override
    public Rarity getRarity(ItemStack stack) {
        if (DivineArtifactCatalog.byRelicItemId(id) == null) return super.getRarity(stack);
        int tier = DivineArtifactSystem.getItemTier(stack);
        if (tier >= 6) return Rarity.EPIC;
        if (tier >= 3) return Rarity.RARE;
        if (tier >= 1) return Rarity.UNCOMMON;
        return Rarity.COMMON;
    }

    /** The eighth-rank true form carries a visible enchantment shimmer. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return (DivineArtifactCatalog.byRelicItemId(id) != null
            && DivineArtifactSystem.getItemTier(stack) >= 8) || super.isFoil(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        DivineArtifactCatalog.Artifact artifact = DivineArtifactCatalog.byRelicItemId(id);
        if (artifact == null) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!(player instanceof ServerPlayer serverPlayer)
            || !DivineProgress.hasPatron(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!artifact.deityId().equals(DivineProgress.getPatron(serverPlayer))) {
            serverPlayer.sendSystemMessage(Component.literal(
                "Эта реликвия принадлежит другому божеству и не отвечает тебе."));
            return InteractionResultHolder.fail(stack);
        }
        int tier = DivineArtifactSystem.synchronizeHeldStack(serverPlayer, stack);
        if (tier <= 0) {
            serverPlayer.sendSystemMessage(Component.literal(
                "Артефакт ещё не пробуждён. Первый ранг открывается на 5-м уровне Божественного пути."));
            return InteractionResultHolder.fail(stack);
        }
        if (!DivineSkillTree.hasActivePatronAbility(serverPlayer)) {
            serverPlayer.sendSystemMessage(Component.literal(
                "Открой узел patron_awakening в Атласе, чтобы пробудить способность артефакта."));
            return InteractionResultHolder.fail(stack);
        }
        if (!DivineSkillIntegrations.invokePatronAbility(serverPlayer, tier)) {
            serverPlayer.sendSystemMessage(Component.literal(
                "Сила артефакта ещё восстанавливается после прошлого применения."));
            return InteractionResultHolder.fail(stack);
        }
        serverPlayer.sendSystemMessage(Component.literal(
            artifact.abilityName() + " — сила артефакта " + tier + "/8."));
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DivineArtifactCatalog.Artifact divineArtifact =
            DivineArtifactCatalog.byRelicItemId(id);
        if (divineArtifact != null) {
            int tier = DivineArtifactSystem.getItemTier(stack);
            tooltip.add(Component.literal(divineArtifact.name())
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            tooltip.add(Component.literal(divineArtifact.origin()).withStyle(ChatFormatting.GRAY));
            DivineArtifactPowerCatalog.Power passive = DivineArtifactPowerCatalog.byDeityId(divineArtifact.deityId());
            if (passive != null) {
                tooltip.add(Component.literal("Пассивная сила: " + passive.name())
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                tooltip.add(Component.literal(passive.description()).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.literal(DivineArtifactPowerCatalog.triggerDescription(divineArtifact.deityId()))
                    .withStyle(ChatFormatting.DARK_AQUA));
            }
            tooltip.add(Component.literal("Пробуждение: " + divineArtifact.abilityName())
                .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal(divineArtifact.abilityDescription())
                .withStyle(ChatFormatting.GRAY));
            String rankStatus = tier >= 8
                ? "Ранг 8/8 • ИСТИННАЯ ФОРМА ПРОБУЖДЕНА"
                : (tier > 0
                    ? "Ранг " + tier + "/8 • следующий рубеж: уровень " + DivineArtifactSystem.nextTierLevel(tier)
                    : "Не пробуждён • первый ранг: уровень 5");
            tooltip.add(Component.literal(rankStatus).withStyle(
                tier >= 8 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.literal("Правый щелчок: применить силу артефакта")
                .withStyle(ChatFormatting.YELLOW));
            return;
        }
        String[] lines = switch (id) {
            case "zeus_relic" -> new String[]{"Уникальная священная реликвия Зевс.", "Воплощает силу и наследие божества Зевс.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "athena_relic" -> new String[]{"Уникальная священная реликвия Афина.", "Воплощает силу и наследие божества Афина.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "ares_relic" -> new String[]{"Уникальная священная реликвия Арес.", "Воплощает силу и наследие божества Арес.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "poseidon_relic" -> new String[]{"Уникальная священная реликвия Посейдон.", "Воплощает силу и наследие божества Посейдон.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "apollo_relic" -> new String[]{"Уникальная священная реликвия Аполлон.", "Воплощает силу и наследие божества Аполлон.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hephaestus_relic" -> new String[]{"Уникальная священная реликвия Гефест.", "Воплощает силу и наследие божества Гефест.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hermes_relic" -> new String[]{"Уникальная священная реликвия Гермес.", "Воплощает силу и наследие божества Гермес.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hades_relic" -> new String[]{"Уникальная священная реликвия Аид.", "Воплощает силу и наследие божества Аид.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hecate_relic" -> new String[]{"Уникальная священная реликвия Геката.", "Воплощает силу и наследие божества Геката.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "odin_relic" -> new String[]{"Уникальная священная реликвия Один.", "Воплощает силу и наследие божества Один.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "thor_relic" -> new String[]{"Уникальная священная реликвия Тор.", "Воплощает силу и наследие божества Тор.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "freya_relic" -> new String[]{"Уникальная священная реликвия Фрейя.", "Воплощает силу и наследие божества Фрейя.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tyr_relic" -> new String[]{"Уникальная священная реликвия Тюр.", "Воплощает силу и наследие божества Тюр.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "heimdall_relic" -> new String[]{"Уникальная священная реликвия Хеймдалль.", "Воплощает силу и наследие божества Хеймдалль.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "loki_relic" -> new String[]{"Уникальная священная реликвия Локи.", "Воплощает силу и наследие божества Локи.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "baldr_relic" -> new String[]{"Уникальная священная реликвия Бальдр.", "Воплощает силу и наследие божества Бальдр.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hel_relic" -> new String[]{"Уникальная священная реликвия Хель.", "Воплощает силу и наследие божества Хель.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "ra_relic" -> new String[]{"Уникальная священная реликвия Ра.", "Воплощает силу и наследие божества Ра.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "anubis_relic" -> new String[]{"Уникальная священная реликвия Анубис.", "Воплощает силу и наследие божества Анубис.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "isis_relic" -> new String[]{"Уникальная священная реликвия Исида.", "Воплощает силу и наследие божества Исида.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "set_relic" -> new String[]{"Уникальная священная реликвия Сет.", "Воплощает силу и наследие божества Сет.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "horus_relic" -> new String[]{"Уникальная священная реликвия Гор.", "Воплощает силу и наследие божества Гор.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "thoth_relic" -> new String[]{"Уникальная священная реликвия Тот.", "Воплощает силу и наследие божества Тот.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "hathor_relic" -> new String[]{"Уникальная священная реликвия Хатхор.", "Воплощает силу и наследие божества Хатхор.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "sobek_relic" -> new String[]{"Уникальная священная реликвия Собек.", "Воплощает силу и наследие божества Собек.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "amaterasu_relic" -> new String[]{"Уникальная священная реликвия Аматэрасу.", "Воплощает силу и наследие божества Аматэрасу.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "susanoo_relic" -> new String[]{"Уникальная священная реликвия Сусаноо.", "Воплощает силу и наследие божества Сусаноо.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tsukuyomi_relic" -> new String[]{"Уникальная священная реликвия Цукуёми.", "Воплощает силу и наследие божества Цукуёми.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "izanagi_relic" -> new String[]{"Уникальная священная реликвия Идзанаги.", "Воплощает силу и наследие божества Идзанаги.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "izanami_relic" -> new String[]{"Уникальная священная реликвия Идзанами.", "Воплощает силу и наследие божества Идзанами.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "inari_relic" -> new String[]{"Уникальная священная реликвия Инари.", "Воплощает силу и наследие божества Инари.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "raijin_relic" -> new String[]{"Уникальная священная реликвия Райдзин.", "Воплощает силу и наследие божества Райдзин.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "fuujin_relic" -> new String[]{"Уникальная священная реликвия Фудзин.", "Воплощает силу и наследие божества Фудзин.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "perun_relic" -> new String[]{"Уникальная священная реликвия Перун.", "Воплощает силу и наследие божества Перун.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "veles_relic" -> new String[]{"Уникальная священная реликвия Велес.", "Воплощает силу и наследие божества Велес.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "mokosh_relic" -> new String[]{"Уникальная священная реликвия Мокошь.", "Воплощает силу и наследие божества Мокошь.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "svarog_relic" -> new String[]{"Уникальная священная реликвия Сварог.", "Воплощает силу и наследие божества Сварог.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "dazhbog_relic" -> new String[]{"Уникальная священная реликвия Даждьбог.", "Воплощает силу и наследие божества Даждьбог.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "stribog_relic" -> new String[]{"Уникальная священная реликвия Стрибог.", "Воплощает силу и наследие божества Стрибог.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "mara_relic" -> new String[]{"Уникальная священная реликвия Мара.", "Воплощает силу и наследие божества Мара.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "yarilo_relic" -> new String[]{"Уникальная священная реликвия Ярило.", "Воплощает силу и наследие божества Ярило.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "dagda_relic" -> new String[]{"Уникальная священная реликвия Дагда.", "Воплощает силу и наследие божества Дагда.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "morrigan_relic" -> new String[]{"Уникальная священная реликвия Морриган.", "Воплощает силу и наследие божества Морриган.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "lugh_relic" -> new String[]{"Уникальная священная реликвия Луг.", "Воплощает силу и наследие божества Луг.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "cernunnos_relic" -> new String[]{"Уникальная священная реликвия Цернунн.", "Воплощает силу и наследие божества Цернунн.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "jade_emperor_relic" -> new String[]{"Уникальная священная реликвия Нефритовый император.", "Воплощает силу и наследие божества Нефритовый император.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "nezha_relic" -> new String[]{"Уникальная священная реликвия Нэчжа.", "Воплощает силу и наследие божества Нэчжа.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "dragon_king_relic" -> new String[]{"Уникальная священная реликвия Король драконов.", "Воплощает силу и наследие божества Король драконов.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "sun_wukong_relic" -> new String[]{"Уникальная священная реликвия Сунь Укун.", "Воплощает силу и наследие божества Сунь Укун.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "shiva_relic" -> new String[]{"Уникальная священная реликвия Шива.", "Воплощает силу и наследие божества Шива.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "vishnu_relic" -> new String[]{"Уникальная священная реликвия Вишну.", "Воплощает силу и наследие божества Вишну.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "durga_relic" -> new String[]{"Уникальная священная реликвия Дурга.", "Воплощает силу и наследие божества Дурга.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "ganesha_relic" -> new String[]{"Уникальная священная реликвия Ганеша.", "Воплощает силу и наследие божества Ганеша.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "quetzalcoatl_relic" -> new String[]{"Уникальная священная реликвия Кетцалькоатль.", "Воплощает силу и наследие божества Кетцалькоатль.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "huitzilopochtli_relic" -> new String[]{"Уникальная священная реликвия Уицилопочтли.", "Воплощает силу и наследие божества Уицилопочтли.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tezcatlipoca_relic" -> new String[]{"Уникальная священная реликвия Тескатлипока.", "Воплощает силу и наследие божества Тескатлипока.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tlaloc_relic" -> new String[]{"Уникальная священная реликвия Тлалок.", "Воплощает силу и наследие божества Тлалок.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "marduk_relic" -> new String[]{"Уникальная священная реликвия Мардук.", "Воплощает силу и наследие божества Мардук.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "ishtar_relic" -> new String[]{"Уникальная священная реликвия Иштар.", "Воплощает силу и наследие божества Иштар.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "enki_relic" -> new String[]{"Уникальная священная реликвия Энки.", "Воплощает силу и наследие божества Энки.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "shamash_relic" -> new String[]{"Уникальная священная реликвия Шамаш.", "Воплощает силу и наследие божества Шамаш.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "maui_relic" -> new String[]{"Уникальная священная реликвия Мауи.", "Воплощает силу и наследие божества Мауи.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "pele_relic" -> new String[]{"Уникальная священная реликвия Пеле.", "Воплощает силу и наследие божества Пеле.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tangaroa_relic" -> new String[]{"Уникальная священная реликвия Тангароа.", "Воплощает силу и наследие божества Тангароа.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            case "tane_relic" -> new String[]{"Уникальная священная реликвия Тане.", "Воплощает силу и наследие божества Тане.", "Квестовый предмет для испытаний и историй его пантеона; не экипируется."};
            
            
            
            case "forest_heart" -> new String[]{"Осколок жизненной силы древнего леса.",
                "Пассивно ускоряет восстановление здоровья;",
                "эффект усиливается, когда владелец ранен.",
                "Получение: эссенция Стража Древнего Леса, этаж 10."};
            case "desert_seal" -> new String[]{"Печать царя, погребённого под песками.",
                "Защищает от жара и огня; иногда поднимает песчаный щит.",
                "Получение: эссенция Погребённого Царя, этаж 20."};
            case "ice_core" -> new String[]{"Сердце вечной стужи, не тающее даже в пламени.",
                "Удары накапливают холод, замедляя и ненадолго сковывая врагов.",
                "Получение: эссенция Ледяного Сердца, этаж 30."};
            case "life_seed" -> new String[]{"Семя, найденное в корнях древней чащи.",
                "Иногда опутывает противника корнями; убийства возвращают здоровье.",
                "Получение: эссенция Владыки Зарослей, этаж 40."};
            case "executioner_medallion" -> new String[]{"Медальон последнего приговора.",
                "Усиливает атаки по ослабленным врагам; победа над целью лечит владельца.",
                "Получение: эссенция Палача Культа, этаж 50."};
            case "deep_heart" -> new String[]{"Кристалл, закалённый давлением подземного мира.",
                "Снижает входящий урон и сопротивляется отбрасыванию.",
                "Получение: эссенция Глубинного Колосса, этаж 60."};
            case "ash_shard" -> new String[]{"Осколок пепельной бури.",
                "Иногда поджигает цель; после тяжёлого удара может вызвать огненный взрыв.",
                "Получение: эссенция Буревестника Пепла, этаж 70."};
            case "rift_shard" -> new String[]{"Фрагмент пространства, которое больше не существует.",
                "Пассивно уклоняет владельца от части атак коротким скачком.",
                "Получение: эссенция Разломщика, этаж 80."};
            case "archon_crown" -> new String[]{"Корона судьи девяностого рубежа.",
                "При критическом здоровье временно повышает урон и защиту.",
                "Получение: эссенция Архонта Ста Этажей, этаж 90."};
            case "architect_heart" -> new String[]{"Первозданное ядро, оставленное создателем Башни.",
                "Дарует комплексную защиту, очищение и спасение при смертельной опасности.",
                "Получение: эссенция Первого Архитектора, этаж 100."};
            default -> new String[]{"Древний артефакт Worlds Beyond.", "Его свойства ещё не раскрыты."};
        };
        String title = switch (id) {
            case "zeus_relic" -> "Реликвия: Зевс";
            case "athena_relic" -> "Реликвия: Афина";
            case "ares_relic" -> "Реликвия: Арес";
            case "poseidon_relic" -> "Реликвия: Посейдон";
            case "apollo_relic" -> "Реликвия: Аполлон";
            case "hephaestus_relic" -> "Реликвия: Гефест";
            case "hermes_relic" -> "Реликвия: Гермес";
            case "hades_relic" -> "Реликвия: Аид";
            case "hecate_relic" -> "Реликвия: Геката";
            case "odin_relic" -> "Реликвия: Один";
            case "thor_relic" -> "Реликвия: Тор";
            case "freya_relic" -> "Реликвия: Фрейя";
            case "tyr_relic" -> "Реликвия: Тюр";
            case "heimdall_relic" -> "Реликвия: Хеймдалль";
            case "loki_relic" -> "Реликвия: Локи";
            case "baldr_relic" -> "Реликвия: Бальдр";
            case "hel_relic" -> "Реликвия: Хель";
            case "ra_relic" -> "Реликвия: Ра";
            case "anubis_relic" -> "Реликвия: Анубис";
            case "isis_relic" -> "Реликвия: Исида";
            case "set_relic" -> "Реликвия: Сет";
            case "horus_relic" -> "Реликвия: Гор";
            case "thoth_relic" -> "Реликвия: Тот";
            case "hathor_relic" -> "Реликвия: Хатхор";
            case "sobek_relic" -> "Реликвия: Собек";
            case "amaterasu_relic" -> "Реликвия: Аматэрасу";
            case "susanoo_relic" -> "Реликвия: Сусаноо";
            case "tsukuyomi_relic" -> "Реликвия: Цукуёми";
            case "izanagi_relic" -> "Реликвия: Идзанаги";
            case "izanami_relic" -> "Реликвия: Идзанами";
            case "inari_relic" -> "Реликвия: Инари";
            case "raijin_relic" -> "Реликвия: Райдзин";
            case "fuujin_relic" -> "Реликвия: Фудзин";
            case "perun_relic" -> "Реликвия: Перун";
            case "veles_relic" -> "Реликвия: Велес";
            case "mokosh_relic" -> "Реликвия: Мокошь";
            case "svarog_relic" -> "Реликвия: Сварог";
            case "dazhbog_relic" -> "Реликвия: Даждьбог";
            case "stribog_relic" -> "Реликвия: Стрибог";
            case "mara_relic" -> "Реликвия: Мара";
            case "yarilo_relic" -> "Реликвия: Ярило";
            case "dagda_relic" -> "Реликвия: Дагда";
            case "morrigan_relic" -> "Реликвия: Морриган";
            case "lugh_relic" -> "Реликвия: Луг";
            case "cernunnos_relic" -> "Реликвия: Цернунн";
            case "jade_emperor_relic" -> "Реликвия: Нефритовый император";
            case "nezha_relic" -> "Реликвия: Нэчжа";
            case "dragon_king_relic" -> "Реликвия: Король драконов";
            case "sun_wukong_relic" -> "Реликвия: Сунь Укун";
            case "shiva_relic" -> "Реликвия: Шива";
            case "vishnu_relic" -> "Реликвия: Вишну";
            case "durga_relic" -> "Реликвия: Дурга";
            case "ganesha_relic" -> "Реликвия: Ганеша";
            case "quetzalcoatl_relic" -> "Реликвия: Кетцалькоатль";
            case "huitzilopochtli_relic" -> "Реликвия: Уицилопочтли";
            case "tezcatlipoca_relic" -> "Реликвия: Тескатлипока";
            case "tlaloc_relic" -> "Реликвия: Тлалок";
            case "marduk_relic" -> "Реликвия: Мардук";
            case "ishtar_relic" -> "Реликвия: Иштар";
            case "enki_relic" -> "Реликвия: Энки";
            case "shamash_relic" -> "Реликвия: Шамаш";
            case "maui_relic" -> "Реликвия: Мауи";
            case "pele_relic" -> "Реликвия: Пеле";
            case "tangaroa_relic" -> "Реликвия: Тангароа";
            case "tane_relic" -> "Реликвия: Тане";
            default -> "Реликвия рубежа";
        };
        tooltip.add(Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (String line : lines) tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Квестовый предмет • не экипируется")
            .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
