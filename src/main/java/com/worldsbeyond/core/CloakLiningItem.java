package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/** A fabric lining that is sewn onto a Capes & Cloaks garment at the shared station. */
public final class CloakLiningItem extends Item {
    public static final String NBT_KEY = "WorldsBeyondCloakLining";
    private final Tier tier;

    public CloakLiningItem(Properties properties, Tier tier) {
        super(properties);
        this.tier = tier;
    }

    public Tier tier() { return tier; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack liningStack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("message.worldsbeyond.lining.use_station")
                .withStyle(ChatFormatting.YELLOW), true);
        }
        // Linings are deliberately sewn through the shared station crafting grid,
        // never applied directly from the hand.
        return InteractionResultHolder.fail(liningStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        float quality = CloakLiningQuality.readStoredQuality(stack);
        double multiplier = CloakLiningData.qualityMultiplier(quality);

        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.remove").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.stage",
            tier.ordinal() + 1, Tier.values().length).withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable(tier.specializationKey()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.quality",
            Math.round(quality * 100.0F)).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(CloakLiningQuality.starString(quality))
            .append(Component.literal("  "))
            .append(Component.translatable(CloakLiningQuality.gradeKey(quality)))
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(CloakLiningQuality.sourceKey(stack))
            .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.quality_multiplier",
            String.format(Locale.ROOT, "%.0f", multiplier * 100.0D)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.bonus",
            Math.round(tier.coldBonus() * multiplier * 100.0D),
            Math.round(tier.heatBonus() * multiplier * 100.0D)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.combat_bonus",
            decimal(tier.damageBonus() * multiplier),
            decimal(tier.armorBonus() * multiplier),
            decimal(tier.toughnessBonus() * multiplier)).withStyle(ChatFormatting.RED));
        if (tier.hasMagicBonus()) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.magic_bonus",
                Math.round(tier.maxManaBonus() * multiplier),
                decimal(tier.manaRegenBonus() * multiplier),
                decimal(tier.spellPowerBonus() * multiplier * 100.0D))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    public enum Tier {
        COTTON("cotton_cloak_lining", 0.015D, 0.010D, 0.05D, 0.30D, 0.00D),
        WOOL("wool_cloak_lining", 0.055D, 0.000D, 0.00D, 0.75D, 0.00D),
        SILK("silk_cloak_lining", 0.025D, 0.035D, 0.35D, 0.10D, 0.00D),
        CURSED("cursed_cloak_lining", 0.035D, 0.065D, 0.55D, 0.25D, 0.00D),
        TIDAL("tidal_cloak_lining", 0.075D, 0.020D, 0.15D, 0.70D, 0.10D),
        STORM("storm_cloak_lining", 0.050D, 0.055D, 0.40D, 0.35D, 0.05D),
        VERDANT("verdant_cloak_lining", 0.055D, 0.025D, 0.10D, 0.75D, 0.15D),
        ICHOR("ichor_cloak_lining", 0.080D, 0.075D, 0.65D, 0.65D, 0.20D),
        // Mana-infused botanical weave: balanced elemental protection and defence.
        BOTANIA("botania_cloak_lining", 0.060D, 0.045D, 0.30D, 0.85D, 0.15D, 35.0D, 0.10D, 0.05D),
        // ExtraBotany endgame weave: stronger mixed resistance and a little more toughness.
        EXTRABOTANY("extrabotany_cloak_lining", 0.070D, 0.070D, 0.70D, 0.95D, 0.30D, 50.0D, 0.14D, 0.08D),
        // Arcane Cloth from Iron's Spells adds a balanced magical insulation layer.
        ARCANE("arcane_cloak_lining", 0.045D, 0.080D, 0.50D, 0.75D, 0.10D, 40.0D, 0.08D, 0.10D),
        // Dungeons & Combat blood-metal weave: aggressive offence with a crimson heat barrier.
        CRIMSON("crimson_cloak_lining", 0.025D, 0.075D, 0.95D, 0.35D, 0.05D),
        // Ebony soulweave: heavy protection with a modest offensive edge.
        EBONY("ebony_cloak_lining", 0.060D, 0.020D, 0.60D, 1.00D, 0.35D),
        // Eternal Tales pyronzyte weave: high heat resistance and offensive power.
        PYRONZYTE("pyronzyte_cloak_lining", 0.015D, 0.095D, 0.90D, 0.60D, 0.18D),
        // Gaia Spirit weave: defensive endgame lining with balanced temperature protection.
        GAIA("gaia_cloak_lining", 0.080D, 0.055D, 0.35D, 1.05D, 0.40D, 65.0D, 0.15D, 0.10D),
        // Blood rune weave: hybrid arcane offence and protection.
        SANGUINE("sanguine_cloak_lining", 0.045D, 0.080D, 0.85D, 0.60D, 0.20D, 25.0D, 0.06D, 0.10D),
        // Iron's Spells ice-school weave: exceptional insulation and dependable defence.
        FROSTBOUND("frostbound_cloak_lining", 0.110D, 0.015D, 0.25D, 0.90D, 0.28D, 30.0D, 0.05D, 0.08D),
        // Iron's Spells fire-school weave: offensive heat channel and controlled protection.
        PYREBOUND("pyrebound_cloak_lining", 0.015D, 0.120D, 0.95D, 0.55D, 0.18D, 25.0D, 0.05D, 0.10D),
        // Eldritch manuscripts bind a void-resistant cloth with balanced high-tier stats.
        ELDRITCH("eldritch_cloak_lining", 0.065D, 0.080D, 1.15D, 0.80D, 0.25D, 70.0D, 0.12D, 0.15D),
        // Botania Elementium and Dragonstone create a resilient living-metal textile.
        ELEMENTIUM("elementium_cloak_lining", 0.055D, 0.055D, 0.45D, 1.15D, 0.30D, 55.0D, 0.11D, 0.08D),
        // ExtraBotany Shadowium weave trades a little warmth for powerful mixed combat traits.
        SHADOWIUM("shadowium_cloak_lining", 0.060D, 0.040D, 1.05D, 0.80D, 0.35D, 60.0D, 0.12D, 0.12D),
        DRAGON_RED("dragon_red_cloak_lining", 0.02D, 0.13D, 0.8D, 0.55D, 0.15D),
        DRAGON_BRONZE("dragon_bronze_cloak_lining", 0.04D, 0.1D, 0.65D, 0.75D, 0.22D),
        DRAGON_GRAY("dragon_gray_cloak_lining", 0.08D, 0.04D, 0.45D, 0.95D, 0.3D),
        DRAGON_GREEN("dragon_green_cloak_lining", 0.05D, 0.06D, 0.65D, 0.85D, 0.25D),
        DRAGON_BLUE("dragon_blue_cloak_lining", 0.12D, 0.02D, 0.55D, 0.8D, 0.22D),
        DRAGON_WHITE("dragon_white_cloak_lining", 0.14D, 0.01D, 0.45D, 0.95D, 0.3D),
        DRAGON_SAPPHIRE("dragon_sapphire_cloak_lining", 0.12D, 0.03D, 0.7D, 0.9D, 0.28D),
        DRAGON_SILVER("dragon_silver_cloak_lining", 0.13D, 0.02D, 0.55D, 1.0D, 0.35D),
        DRAGON_ELECTRIC("dragon_electric_cloak_lining", 0.03D, 0.1D, 0.95D, 0.65D, 0.2D),
        DRAGON_AMETHYST("dragon_amethyst_cloak_lining", 0.08D, 0.08D, 0.85D, 0.8D, 0.3D),
        DRAGON_COPPER("dragon_copper_cloak_lining", 0.06D, 0.08D, 0.7D, 0.85D, 0.25D),
        DRAGON_BLACK("dragon_black_cloak_lining", 0.02D, 0.14D, 1.1D, 0.8D, 0.32D);

        private final String itemId;
        private final double coldBonus;
        private final double heatBonus;
        private final double damageBonus;
        private final double armorBonus;
        private final double toughnessBonus;
        private final double maxManaBonus;
        private final double manaRegenBonus;
        private final double spellPowerBonus;

        Tier(String itemId, double coldBonus, double heatBonus,
             double damageBonus, double armorBonus, double toughnessBonus) {
            this(itemId, coldBonus, heatBonus, damageBonus, armorBonus, toughnessBonus,
                0.0D, 0.0D, 0.0D);
        }

        Tier(String itemId, double coldBonus, double heatBonus,
             double damageBonus, double armorBonus, double toughnessBonus,
             double maxManaBonus, double manaRegenBonus, double spellPowerBonus) {
            this.itemId = itemId;
            this.coldBonus = coldBonus;
            this.heatBonus = heatBonus;
            this.damageBonus = damageBonus;
            this.armorBonus = armorBonus;
            this.toughnessBonus = toughnessBonus;
            this.maxManaBonus = maxManaBonus;
            this.manaRegenBonus = manaRegenBonus;
            this.spellPowerBonus = spellPowerBonus;
        }

        public String itemId() { return itemId; }
        public int progressionRank() { return ordinal() + 1; }
        public String specializationKey() {
            String shortId = itemId.endsWith("_cloak_lining")
                ? itemId.substring(0, itemId.length() - "_cloak_lining".length())
                : itemId;
            return "tooltip.worldsbeyond.lining.specialization." + shortId;
        }
        public static Tier byId(String itemId) {
            if (itemId == null || itemId.isBlank()) return null;
            for (Tier tier : values()) if (tier.itemId.equals(itemId)) return tier;
            return null;
        }
        public double coldBonus() { return coldBonus; }
        public double heatBonus() { return heatBonus; }
        public double damageBonus() { return damageBonus; }
        public double armorBonus() { return armorBonus; }
        public double toughnessBonus() { return toughnessBonus; }
        public double maxManaBonus() { return maxManaBonus; }
        public double manaRegenBonus() { return manaRegenBonus; }
        public double spellPowerBonus() { return spellPowerBonus; }
        public boolean hasMagicBonus() {
            return maxManaBonus > 0.0D || manaRegenBonus > 0.0D || spellPowerBonus > 0.0D;
        }

        public static Tier byOrdinal(int ordinal) {
            Tier[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
        }
    }
}
