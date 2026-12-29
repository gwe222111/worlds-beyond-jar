package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakLiningQualityTest {
    @Test
    void qualityIsReadFromNestedFabricBlockData() {
        CompoundTag blockData = new CompoundTag();
        blockData.putFloat("WeavingQuality", 0.91F);
        CompoundTag root = new CompoundTag();
        root.put("BlockEntityTag", blockData);

        assertEquals(0.91D, CloakLiningQuality.readFabricQuality(root).orElseThrow(), 0.0001D);
    }

    @Test
    void percentageQualityIsNormalizedAndClamped() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("quality", 120);

        assertEquals(1.0F, CloakLiningQuality.normalizeQuality(
            CloakLiningQuality.readFabricQuality(tag).orElseThrow()), 0.0001F);
    }

    @Test
    void weaversParadiseHalfStarQualityScaleIsConvertedToFiveStarScore() {
        CompoundTag fiveStars = new CompoundTag();
        fiveStars.putInt("quality", 10);
        CompoundTag twoAndHalfStars = new CompoundTag();
        twoAndHalfStars.putInt("quality", 5);

        assertEquals(1.0D, CloakLiningQuality.readFabricQuality(fiveStars).orElseThrow(), 0.0001D);
        assertEquals(0.5D, CloakLiningQuality.readFabricQuality(twoAndHalfStars).orElseThrow(), 0.0001D);
    }

    @Test
    void explicitStarAndRatingKeysKeepTheOneToFiveScale() {
        CompoundTag fiveStars = new CompoundTag();
        fiveStars.putInt("stars", 5);
        CompoundTag threeStars = new CompoundTag();
        threeStars.putInt("quality_rating", 3);
        CompoundTag longOneStar = new CompoundTag();
        longOneStar.putLong("stars", 1L);

        assertEquals(1.0D, CloakLiningQuality.readFabricQuality(fiveStars).orElseThrow(), 0.0001D);
        assertEquals(0.6D, CloakLiningQuality.readFabricQuality(threeStars).orElseThrow(), 0.0001D);
        assertEquals(0.2D, CloakLiningQuality.readFabricQuality(longOneStar).orElseThrow(), 0.0001D);
    }

    @Test
    void stringStarRatingsAreRecognized() {
        CompoundTag tag = new CompoundTag();
        tag.putString("fabric_quality", "★★★★☆");

        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D);
        assertEquals("★★★★☆", CloakLiningQuality.starString(0.8F));
    }

    @Test
    void textualStarCountsAndGradeLabelsAreRecognized() {
        CompoundTag tag = new CompoundTag();
        tag.putString("fabric_quality", "4 stars");

        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D);
        assertEquals("tooltip.worldsbeyond.lining.grade.4", CloakLiningQuality.gradeKey(0.8F));
        assertEquals("tooltip.worldsbeyond.lining.grade.5", CloakLiningQuality.gradeKey(1.0F));
    }

    @Test
    void explicitPercentStringsKeepTheirPercentUnit() {
        CompoundTag fivePercent = new CompoundTag();
        fivePercent.putString("quality", "5%");

        assertEquals(0.05D, CloakLiningQuality.readFabricQuality(fivePercent).orElseThrow(), 0.0001D);
    }

    @Test
    void percentageFieldsDoNotBecomeStarRatings() {
        CompoundTag fivePercent = new CompoundTag();
        fivePercent.putInt("quality_percent", 5);

        assertEquals(0.05D, CloakLiningQuality.readFabricQuality(fivePercent).orElseThrow(), 0.0001D);
    }

    @Test
    void commaDecimalsAndFivePointFractionsAreAccepted() {
        CompoundTag commaDecimal = new CompoundTag();
        commaDecimal.putString("quality", "65,5%");
        CompoundTag fraction = new CompoundTag();
        fraction.putString("quality_rating", "4/5");

        assertEquals(0.655D, CloakLiningQuality.readFabricQuality(commaDecimal).orElseThrow(), 0.0001D);
        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(fraction).orElseThrow(), 0.0001D);
    }

    @Test
    void missingQualityUsesEmptyResultRatherThanInventingAScore() {
        assertTrue(CloakLiningQuality.readFabricQuality(new CompoundTag()).isEmpty());
    }
}
