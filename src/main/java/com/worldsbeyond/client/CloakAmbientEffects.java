package com.worldsbeyond.client;

import com.worldsbeyond.core.CapesAndCloaksCuriosCompat;
import com.worldsbeyond.core.CloakThermalLiningItem;
import com.worldsbeyond.core.CloakLiningItem;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Map;

/** Lightweight cloak-only ambient particles; leaves Capes & Cloaks' cloth renderer untouched. */
@Mod.EventBusSubscriber(modid = "worldsbeyond", value = Dist.CLIENT)
public final class CloakAmbientEffects {
    private CloakAmbientEffects() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || !player.isAlive()
            || player.isInvisible() || player.isSpectator()
            || player.tickCount % 6 != 0) return;

        ItemStack cloak = findVisibleCloak(player);
        if (cloak.isEmpty()) return;

        Vec3 look = player.getLookAngle();
        double x = player.getX() - look.x * 0.28D;
        double y = player.getY() + player.getBbHeight() * 0.58D;
        double z = player.getZ() - look.z * 0.28D;

        // Any thermal lining now gives every supported cloak a subtle, mode-colored glow.
        // This is a lightweight visual aura only; it does not change world light levels.
        spawnLiningGlow(minecraft, player, cloak, x, y, z);

        // A small rear particle cue makes wet and heavily worn fabric readable in motion.
        com.worldsbeyond.core.CloakConditionData.State condition =
            com.worldsbeyond.core.CloakConditionData.read(cloak);
        if (condition.wetness() >= 35 && player.tickCount % 12 == 0) {
            minecraft.level.addParticle(ParticleTypes.DRIPPING_WATER,
                x + (player.getRandom().nextDouble() - 0.5D) * 0.42D,
                y + player.getRandom().nextDouble() * 0.22D,
                z + (player.getRandom().nextDouble() - 0.5D) * 0.25D,
                0.0D, -0.02D, 0.0D);
        }
        if (condition.conditionPercent() <= 30 && player.tickCount % 30 == 0) {
            DustParticleOptions frayedFibers = new DustParticleOptions(
                new Vector3f(0.48F, 0.42F, 0.34F), 0.42F);
            minecraft.level.addParticle(frayedFibers,
                x + (player.getRandom().nextDouble() - 0.5D) * 0.30D,
                y + player.getRandom().nextDouble() * 0.18D,
                z + (player.getRandom().nextDouble() - 0.5D) * 0.20D,
                0.0D, 0.006D, 0.0D);
        }

        BlockPos weatherPos = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight(), player.getZ());
        if (minecraft.level.isRainingAt(weatherPos)) {
            Biome.Precipitation precipitation = minecraft.level.getBiome(weatherPos)
                .value().getPrecipitationAt(weatherPos);
            if (precipitation == Biome.Precipitation.SNOW) {
                minecraft.level.addParticle(ParticleTypes.SNOWFLAKE,
                    x + (player.getRandom().nextDouble() - 0.5D) * 0.55D,
                    y + player.getRandom().nextDouble() * 0.28D,
                    z + (player.getRandom().nextDouble() - 0.5D) * 0.35D,
                    0.0D, -0.015D, 0.0D);
            } else if (precipitation == Biome.Precipitation.RAIN) {
                minecraft.level.addParticle(ParticleTypes.DRIPPING_WATER,
                    x + (player.getRandom().nextDouble() - 0.5D) * 0.38D,
                    y + player.getRandom().nextDouble() * 0.16D,
                    z + (player.getRandom().nextDouble() - 0.5D) * 0.3D,
                    0.0D, -0.01D, 0.0D);
            }
        }

        if (isEnchantedCloak(cloak) && isDark(minecraft.level.getDayTime())
            && minecraft.level.getMaxLocalRawBrightness(weatherPos) <= 7
            && player.tickCount % 12 == 0) {
            minecraft.level.addParticle(ParticleTypes.ENCHANT,
                x + (player.getRandom().nextDouble() - 0.5D) * 0.34D,
                y + player.getRandom().nextDouble() * 0.24D,
                z + (player.getRandom().nextDouble() - 0.5D) * 0.28D,
                0.0D, 0.015D, 0.0D);
        }
    }

    private static ItemStack findVisibleCloak(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(chest)) return chest;
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return ItemStack.EMPTY;

        ItemStack best = ItemStack.EMPTY;
        int bestPriority = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        boolean bestIsCosmetic = true;
        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            int priority = CapesAndCloaksCuriosCompat.SLOT_ID.equals(entry.getKey()) ? 2
                : "body".equals(entry.getKey()) ? 1 : 0;
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack candidate = handler.getStacks().getStackInSlot(slot);
                if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(candidate)) continue;

                boolean cosmetic = com.worldsbeyond.core.CloakWardrobeService.isAppearanceOnly(candidate);
                double score = com.worldsbeyond.core.CloakTemperatureCompat.combinedProfileScore(candidate);
                boolean betterSamePriority = priority == bestPriority && !best.isEmpty()
                    && ((bestIsCosmetic && !cosmetic)
                        || (bestIsCosmetic == cosmetic && score > bestScore));
                if (best.isEmpty() || priority > bestPriority || betterSamePriority) {
                    best = candidate;
                    bestPriority = priority;
                    bestScore = score;
                    bestIsCosmetic = cosmetic;
                }
            }
        }
        return best;
    }


    private static void spawnLiningGlow(Minecraft minecraft, Player player,
                                         ItemStack cloak, double x, double y, double z) {
        CloakThermalLiningItem.Mode thermalMode = com.worldsbeyond.core.CloakThermalLiningData.mode(cloak);
        CloakLiningItem.Tier fabricTier = com.worldsbeyond.core.CloakLiningData.tier(cloak);
        if (thermalMode == null && fabricTier == null) return;

        // Legacy fabric/magic linings also glow; the chosen hue follows their theme.
        if (fabricTier != null) {
            DustParticleOptions fabricGlow = new DustParticleOptions(colorForFabricLining(fabricTier), 0.78F);
            addLiningDust(minecraft, player, fabricGlow, x, y, z, 0.0D);
            if (player.tickCount % 24 == 0) {
                minecraft.level.addParticle(ParticleTypes.END_ROD,
                    x + (player.getRandom().nextDouble() - 0.5D) * 0.24D,
                    y + player.getRandom().nextDouble() * 0.30D,
                    z + (player.getRandom().nextDouble() - 0.5D) * 0.18D,
                    0.0D, 0.01D, 0.0D);
            }
        }

        // Permanent thermal-source linings keep their distinct warm/cool signature.
        if (thermalMode == null) return;
        DustParticleOptions warm = new DustParticleOptions(
            new Vector3f(1.0F, 0.42F, 0.12F), 0.82F);
        DustParticleOptions cool = new DustParticleOptions(
            new Vector3f(0.28F, 0.68F, 1.0F), 0.82F);

        switch (thermalMode) {
            case WARMING -> {
                addLiningDust(minecraft, player, warm, x, y, z, 0.0D);
                if (player.tickCount % 18 == 0) {
                    minecraft.level.addParticle(ParticleTypes.FLAME,
                        x + (player.getRandom().nextDouble() - 0.5D) * 0.24D,
                        y + player.getRandom().nextDouble() * 0.30D,
                        z + (player.getRandom().nextDouble() - 0.5D) * 0.18D,
                        0.0D, 0.012D, 0.0D);
                }
            }
            case COOLING -> {
                addLiningDust(minecraft, player, cool, x, y, z, 0.0D);
                if (player.tickCount % 18 == 0) {
                    minecraft.level.addParticle(ParticleTypes.END_ROD,
                        x + (player.getRandom().nextDouble() - 0.5D) * 0.24D,
                        y + player.getRandom().nextDouble() * 0.30D,
                        z + (player.getRandom().nextDouble() - 0.5D) * 0.18D,
                        0.0D, 0.008D, 0.0D);
                }
            }
            case COMBINED -> {
                addLiningDust(minecraft, player, warm, x, y, z, -0.13D);
                addLiningDust(minecraft, player, cool, x, y, z, 0.13D);
                if (player.tickCount % 12 == 0) {
                    minecraft.level.addParticle(ParticleTypes.END_ROD,
                        x + (player.getRandom().nextDouble() - 0.5D) * 0.30D,
                        y + player.getRandom().nextDouble() * 0.34D,
                        z + (player.getRandom().nextDouble() - 0.5D) * 0.20D,
                        0.0D, 0.012D, 0.0D);
                }
            }
        }
    }

    private static Vector3f colorForFabricLining(CloakLiningItem.Tier tier) {
        return switch (tier) {
            case COTTON -> new Vector3f(1.0F, 0.86F, 0.58F);
            case WOOL -> new Vector3f(1.0F, 0.68F, 0.30F);
            case SILK -> new Vector3f(0.88F, 0.78F, 1.0F);
            case CURSED -> new Vector3f(0.68F, 0.12F, 0.24F);
            case TIDAL -> new Vector3f(0.16F, 0.78F, 1.0F);
            case STORM -> new Vector3f(0.52F, 0.76F, 1.0F);
            case VERDANT -> new Vector3f(0.24F, 0.92F, 0.36F);
            case ICHOR -> new Vector3f(1.0F, 0.82F, 0.22F);
            case BOTANIA -> new Vector3f(0.30F, 1.0F, 0.62F);
            case EXTRABOTANY -> new Vector3f(0.68F, 0.42F, 1.0F);
            case ARCANE -> new Vector3f(0.48F, 0.34F, 1.0F);
            case CRIMSON -> new Vector3f(1.0F, 0.16F, 0.20F);
            case EBONY -> new Vector3f(0.54F, 0.44F, 0.68F);
            case PYRONZYTE, PYREBOUND -> new Vector3f(1.0F, 0.32F, 0.08F);
            case GAIA -> new Vector3f(0.66F, 1.0F, 0.28F);
            case SANGUINE -> new Vector3f(0.96F, 0.08F, 0.34F);
            case FROSTBOUND -> new Vector3f(0.42F, 0.84F, 1.0F);
            case ELDRITCH -> new Vector3f(0.72F, 0.28F, 0.92F);
            case ELEMENTIUM -> new Vector3f(0.30F, 0.92F, 0.74F);
            case SHADOWIUM -> new Vector3f(0.44F, 0.22F, 0.78F);
        };
    }

    private static void addLiningDust(Minecraft minecraft, Player player,
                                      DustParticleOptions dust, double x, double y, double z,
                                      double sideOffset) {
        minecraft.level.addParticle(dust,
            x + sideOffset + (player.getRandom().nextDouble() - 0.5D) * 0.34D,
            y - 0.08D + player.getRandom().nextDouble() * 0.42D,
            z + (player.getRandom().nextDouble() - 0.5D) * 0.22D,
            0.0D, 0.008D, 0.0D);
    }

    private static boolean isEnchantedCloak(ItemStack stack) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String path = id.getPath();
        return path.contains("runic") || path.contains("wizard")
            || path.contains("shadow") || path.contains("eclipse")
            || path.contains("zenith") || path.contains("mirage");
    }

    private static boolean isDark(long dayTime) {
        long time = Math.floorMod(dayTime, 24000L);
        return time >= 13000L && time <= 23000L;
    }
}
