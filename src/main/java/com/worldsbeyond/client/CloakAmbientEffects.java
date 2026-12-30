package com.worldsbeyond.client;

import com.worldsbeyond.core.CapesAndCloaksCuriosCompat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
            || player.tickCount % 6 != 0) return;

        ItemStack cloak = findVisibleCloak(player);
        if (cloak.isEmpty()) return;

        Vec3 look = player.getLookAngle();
        double x = player.getX() - look.x * 0.28D;
        double y = player.getY() + player.getBbHeight() * 0.58D;
        double z = player.getZ() - look.z * 0.28D;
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
        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            int priority = CapesAndCloaksCuriosCompat.SLOT_ID.equals(entry.getKey()) ? 2
                : "body".equals(entry.getKey()) ? 1 : 0;
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack candidate = handler.getStacks().getStackInSlot(slot);
                if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(candidate)) continue;
                if (priority > bestPriority) {
                    best = candidate;
                    bestPriority = priority;
                }
            }
        }
        return best;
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
