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

/** A sewn fabric lining applied to a Capes & Cloaks garment held in the other hand. */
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
        ItemStack cloakStack = player.getItemInHand(
            hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        if (cloakStack.isEmpty() || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(cloakStack)) {
            if (!level.isClientSide()) player.displayClientMessage(
                Component.translatable("message.worldsbeyond.lining.hold_cloak").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(liningStack);
        }
        if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(liningStack, true);

        CompoundTag root = cloakStack.getOrCreateTag();
        CompoundTag old = root.getCompound(NBT_KEY);
        int oldTier = old.getInt("Tier");
        float oldQuality = old.getFloat("Quality");
        float newQuality = CloakLiningQuality.readStoredQuality(liningStack);
        if (old.contains("Tier") && (oldTier > tier.ordinal()
            || (oldTier == tier.ordinal() && oldQuality >= newQuality))) {
            player.displayClientMessage(Component.translatable("message.worldsbeyond.lining.not_better")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(liningStack);
        }

        CompoundTag data = new CompoundTag();
        data.putInt("Tier", tier.ordinal());
        data.putFloat("Quality", newQuality);
        data.putString("Item", tier.itemId());
        root.put(NBT_KEY, data);

        if (!player.getAbilities().instabuild) liningStack.shrink(1);
        player.displayClientMessage(Component.translatable("message.worldsbeyond.lining.applied",
            Component.translatable(getDescriptionId()), Math.round(newQuality * 100.0F),
            Component.translatable(CloakLiningQuality.gradeKey(newQuality)))
            .withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.sidedSuccess(liningStack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        float quality = CloakLiningQuality.readStoredQuality(stack);
        double multiplier = CloakLiningData.qualityMultiplier(quality);

        tooltip.add(Component.translatable("tooltip.worldsbeyond.lining.use").withStyle(ChatFormatting.GRAY));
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
        BOTANIA("botania_cloak_lining", 0.060D, 0.045D, 0.30D, 0.85D, 0.15D),
        // ExtraBotany endgame weave: stronger mixed resistance and a little more toughness.
        EXTRABOTANY("extrabotany_cloak_lining", 0.070D, 0.070D, 0.70D, 0.95D, 0.30D);

        private final String itemId;
        private final double coldBonus;
        private final double heatBonus;
        private final double damageBonus;
        private final double armorBonus;
        private final double toughnessBonus;

        Tier(String itemId, double coldBonus, double heatBonus,
             double damageBonus, double armorBonus, double toughnessBonus) {
            this.itemId = itemId;
            this.coldBonus = coldBonus;
            this.heatBonus = heatBonus;
            this.damageBonus = damageBonus;
            this.armorBonus = armorBonus;
            this.toughnessBonus = toughnessBonus;
        }

        public String itemId() { return itemId; }
        public double coldBonus() { return coldBonus; }
        public double heatBonus() { return heatBonus; }
        public double damageBonus() { return damageBonus; }
        public double armorBonus() { return armorBonus; }
        public double toughnessBonus() { return toughnessBonus; }

        public static Tier byOrdinal(int ordinal) {
            Tier[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
        }
    }
}
