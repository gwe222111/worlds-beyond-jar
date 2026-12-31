package com.worldsbeyond.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import com.worldsbeyond.core.WorldsBeyond;

/**
 * The M key is intentionally left to Ryu's Atlas Map when that optional mod is installed.
 * This class remains as a client-side integration anchor; Worlds Beyond no longer registers
 * a competing M key mapping.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AtlasKeyMappings {
    private AtlasKeyMappings() {}
}
