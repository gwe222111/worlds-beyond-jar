package com.worldsbeyond.client;

import com.worldsbeyond.core.WeaponDurabilitySystem;
import com.worldsbeyond.core.WeaponSheathItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Small client-only aura for specialized sheaths; no renderer replacement or server tick cost. */
@Mod.EventBusSubscriber(modid = "worldsbeyond", value = Dist.CLIENT)
public final class SheathAmbientEffects {
    private SheathAmbientEffects() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || !player.isAlive()
            || player.tickCount % 8 != 0) return;

        ItemStack sheath = findEquippedSheath(player);
        if (sheath.isEmpty()) return;
        WeaponDurabilitySystem.SpecialSheath special =
            WeaponDurabilitySystem.SpecialSheath.byId(WeaponSheathItem.specialType(sheath));
        if (special == WeaponDurabilitySystem.SpecialSheath.NONE) return;

        Vec3 look = player.getLookAngle();
        double x = player.getX() - look.x * 0.34D;
        double y = player.getY() + player.getBbHeight() * 0.56D;
        double z = player.getZ() - look.z * 0.34D;
        DustParticleOptions dust = dustFor(special);
        minecraft.level.addParticle(dust,
            x + (player.getRandom().nextDouble() - 0.5D) * 0.34D,
            y + (player.getRandom().nextDouble() - 0.5D) * 0.42D,
            z + (player.getRandom().nextDouble() - 0.5D) * 0.22D,
            0.0D, 0.008D, 0.0D);

        if (player.tickCount % 24 == 0) {
            ParticleOptions accent = accentFor(special);
            minecraft.level.addParticle(accent,
                x + (player.getRandom().nextDouble() - 0.5D) * 0.24D,
                y + (player.getRandom().nextDouble() - 0.5D) * 0.30D,
                z + (player.getRandom().nextDouble() - 0.5D) * 0.18D,
                0.0D, 0.012D, 0.0D);
        }
    }

    private static ItemStack findEquippedSheath(Player player) {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return ItemStack.EMPTY;
        return curios.findFirstCurio(stack ->
            stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable())
            .map(result -> result.stack()).orElse(ItemStack.EMPTY);
    }

    private static DustParticleOptions dustFor(WeaponDurabilitySystem.SpecialSheath special) {
        Vector3f color = switch (special) {
            case RUNIC -> new Vector3f(0.58F, 0.30F, 1.0F);
            case CURSED -> new Vector3f(0.68F, 0.08F, 0.20F);
            case ROYAL -> new Vector3f(1.0F, 0.72F, 0.20F);
            case ELEMENTAL_FIRE -> new Vector3f(1.0F, 0.28F, 0.06F);
            case ELEMENTAL_ICE -> new Vector3f(0.38F, 0.80F, 1.0F);
            case ELEMENTAL_LIGHTNING -> new Vector3f(0.92F, 0.94F, 1.0F);
            case ELEMENTAL_NATURE -> new Vector3f(0.30F, 0.90F, 0.32F);
            case NONE -> new Vector3f(1.0F, 1.0F, 1.0F);
        };
        return new DustParticleOptions(color, 0.72F);
    }

    private static ParticleOptions accentFor(WeaponDurabilitySystem.SpecialSheath special) {
        return switch (special) {
            case RUNIC, ROYAL -> ParticleTypes.END_ROD;
            case CURSED -> ParticleTypes.SOUL;
            case ELEMENTAL_FIRE -> ParticleTypes.FLAME;
            case ELEMENTAL_ICE -> ParticleTypes.SNOWFLAKE;
            case ELEMENTAL_LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case ELEMENTAL_NATURE -> ParticleTypes.COMPOSTER;
            case NONE -> ParticleTypes.POOF;
        };
    }
}
