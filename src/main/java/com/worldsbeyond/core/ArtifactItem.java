package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        String[] lines = switch (id) {
            case "zeus_relic" -> new String[]{"Знак верховной власти Зевса, выкованный из небесного грома.",
                "Квестовая реликвия бога молний; служит ключом к испытаниям Олимпа.",
                "Не является оружием и не занимает слот экипировки."};
            case "athena_relic" -> new String[]{"Эгида мудрости — символ защиты и стратегического разума Афины.",
                "Квестовая реликвия, открывающая древние испытания и тайники Афины.",
                "Не является щитом для экипировки и не занимает слот экипировки."};
            case "ares_relic" -> new String[]{"Печать войны Ареса, пропитанная яростью древних сражений.",
                "Квестовая реликвия, подтверждающая право пройти боевые испытания Ареса.",
                "Не является оружием и не занимает слот экипировки."};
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
            case "zeus_relic" -> "Реликвия Зевса";
            case "athena_relic" -> "Реликвия Афины";
            case "ares_relic" -> "Реликвия Ареса";
            default -> "Реликвия рубежа";
        };
        tooltip.add(Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (String line : lines) tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Пассивный эффект • не расходуется при ношении")
            .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
