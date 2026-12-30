package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondItems;
import com.worldsbeyond.core.CompactRangedCuriosCompat;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponSheathClientEvents {
    private WeaponSheathClientEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(
                WorldsBeyondItems.WEAPON_SHEATH.get(), WeaponSheathRenderer::new);
            for (var item : ForgeRegistries.ITEMS.getValues()) {
                if (CompactRangedCuriosCompat.isEternalTalesRangedWeapon(item)) {
                    CuriosRendererRegistry.register(item, CompactRangedCurioRenderer::new);
                }
            }
        });
    }
}
