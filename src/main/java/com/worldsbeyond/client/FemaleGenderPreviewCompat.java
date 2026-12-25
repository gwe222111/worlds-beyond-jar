package com.worldsbeyond.client;

import com.wildfire.api.IGenderArmor;
import com.wildfire.main.GenderPlayer;
import com.wildfire.main.WildfireGender;
import com.wildfire.main.WildfireHelper;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Set;
import java.util.UUID;

/**
 * Client-only bridge to Wildfire's Female Gender Mod.
 * Loaded only when the optional mod is present.
 */
final class FemaleGenderPreviewCompat {
    private static final Set<String> FEMALE_DEITIES = Set.of(
        "athena", "hecate", "freya", "hel", "isis", "hathor",
        "amaterasu", "izanami", "inari", "mokosh", "mara",
        "morrigan", "durga", "ishtar", "pele"
    );

    private FemaleGenderPreviewCompat() {}

    static boolean isFemaleDeity(String deityId) {
        return FEMALE_DEITIES.contains(deityId);
    }

    static void attach(AbstractClientPlayer preview) {
        UUID id = preview.getUUID();
        GenderPlayer gender = new GenderPlayer(id, GenderPlayer.Gender.FEMALE);
        gender.updateBustSize(0.65F);
        gender.updateBreastPhysics(false);
        gender.updateArmorPhysicsOverride(true);
        WildfireGender.CLOTHING_PLAYERS.put(id, gender);

        IGenderArmor armor = WildfireHelper.getArmorConfig(ItemStack.EMPTY);
        // Prime size interpolation so the first rendered frame is not flat.
        for (int i = 0; i < 10; i++) {
            gender.getLeftBreastPhysics().update(preview, armor);
            gender.getRightBreastPhysics().update(preview, armor);
        }
    }

    static void detach(UUID id) {
        if (id != null) {
            WildfireGender.CLOTHING_PLAYERS.remove(id);
        }
    }
}
