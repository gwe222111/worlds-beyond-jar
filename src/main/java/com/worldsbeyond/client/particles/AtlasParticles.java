package com.worldsbeyond.client.particles;

import com.worldsbeyond.core.WorldsBeyondParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Client-side particle helpers for the Explorer Atlas. */
public final class AtlasParticles {
    private static final int MAX_DUST_PER_BURST = 20;
    private static final int SPARKLE_BURST_SIZE = 8;

    private AtlasParticles() {}

    /** A few warm golden motes drift upward around the open book. */
    public static void emitDust(Minecraft minecraft, Player player, int amount) {
        if (!canEmit(minecraft, player)) return;

        int count = Math.max(0, Math.min(MAX_DUST_PER_BURST, amount));
        for (int i = 0; i < count; i++) {
            double x = player.getX() + (minecraft.random.nextDouble() - 0.5D) * 1.25D;
            double y = player.getY() + 1.05D + minecraft.random.nextDouble() * 0.75D;
            double z = player.getZ() + (minecraft.random.nextDouble() - 0.5D) * 1.25D;
            minecraft.particleEngine.createParticle(
                WorldsBeyondParticles.ATLAS_DUST.get(),
                x, y, z,
                (minecraft.random.nextDouble() - 0.5D) * 0.012D,
                0.012D + minecraft.random.nextDouble() * 0.022D,
                (minecraft.random.nextDouble() - 0.5D) * 0.012D
            );
        }
    }

    /** Light paper flecks appear occasionally while the cover or a page is moving. */
    public static void emitPages(Minecraft minecraft, Player player, float intensity) {
        if (!canEmit(minecraft, player)) return;

        float chance = Math.max(0.0F, Math.min(1.0F, intensity));
        if (chance <= 0.0F || minecraft.random.nextFloat() >= chance) return;

        double x = player.getX() + (minecraft.random.nextDouble() - 0.5D) * 1.0D;
        double y = player.getY() + 1.25D + minecraft.random.nextDouble() * 0.45D;
        double z = player.getZ() + (minecraft.random.nextDouble() - 0.5D) * 1.0D;
        minecraft.particleEngine.createParticle(
            WorldsBeyondParticles.ATLAS_PAGE.get(),
            x, y, z,
            (minecraft.random.nextDouble() - 0.5D) * 0.055D,
            0.035D + minecraft.random.nextDouble() * 0.065D,
            (minecraft.random.nextDouble() - 0.5D) * 0.055D
        );
    }

    /** A short golden burst marks a selected floor or a hovered boss/story marker. */
    public static void emitSparkle(Minecraft minecraft, Player player,
                                   double worldX, double worldY, double worldZ) {
        if (!canEmit(minecraft, player)) return;

        for (int i = 0; i < SPARKLE_BURST_SIZE; i++) {
            minecraft.particleEngine.createParticle(
                WorldsBeyondParticles.ATLAS_SPARKLE.get(),
                worldX, worldY, worldZ,
                (minecraft.random.nextDouble() - 0.5D) * 0.24D,
                0.035D + minecraft.random.nextDouble() * 0.19D,
                (minecraft.random.nextDouble() - 0.5D) * 0.24D
            );
        }
    }

    private static boolean canEmit(Minecraft minecraft, Player player) {
        return minecraft != null && player != null
            && minecraft.level != null
            && player.level() == minecraft.level
            && player.level().isClientSide();
    }
}
