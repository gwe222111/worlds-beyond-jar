package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakLiningQualityTest {
    @Test
    void weaversParadiseIntegerScaleMapsEveryTwoPointsToOneStar() {
        for (int score = 0; score <= 10; score++) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("quality", score);
            assertEquals(score / 10.0D,
                CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D,
                "Unexpected conversion for Weavers Paradise quality=" + score);
        }
    }

    @Test
    void wholeNumberDoubleQualityUsesTheSameWeaversParadiseScale() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("quality", 10.0D);

        assertEquals(1.0D, CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D);
    }

    @Test
    void genericQualityKeyHasPriorityOverNestedAlternativeMetadata() {
        CompoundTag nested = new CompoundTag();
        nested.putInt("quality", 10);
        CompoundTag root = new CompoundTag();
        root.putInt("quality", 8);
        root.put("BlockEntityTag", nested);

        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(root).orElseThrow(), 0.0001D);
    }

    @Test
    void percentageQualityIsNormalizedAndClamped() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("quality_percent", 120);

        assertEquals(1.0D, CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D);
    }

    @Test
    void namedStarAndRatingKeysUseTheOneToFiveScale() {
        CompoundTag stars = new CompoundTag();
        stars.putInt("stars", 5);
        CompoundTag rating = new CompoundTag();
        rating.putInt("quality_rating", 3);
        CompoundTag longRating = new CompoundTag();
        longRating.putLong("stars", 1L);

        assertEquals(1.0D, CloakLiningQuality.readFabricQuality(stars).orElseThrow(), 0.0001D);
        assertEquals(0.6D, CloakLiningQuality.readFabricQuality(rating).orElseThrow(), 0.0001D);
        assertEquals(0.2D, CloakLiningQuality.readFabricQuality(longRating).orElseThrow(), 0.0001D);
    }

    @Test
    void nestedFloatingPointQualityAndLegacyBlockDataAreSupported() {
        CompoundTag blockData = new CompoundTag();
        blockData.putFloat("WeavingQuality", 0.91F);
        CompoundTag root = new CompoundTag();
        root.put("BlockEntityTag", blockData);

        assertEquals(0.91D, CloakLiningQuality.readFabricQuality(root).orElseThrow(), 0.0001D);
    }

    @Test
    void stringStarRatingsAndFractionsAreRecognized() {
        CompoundTag stars = new CompoundTag();
        stars.putString("fabric_quality", "★★★★☆");
        CompoundTag fraction = new CompoundTag();
        fraction.putString("quality_rating", "4/5");
        CompoundTag words = new CompoundTag();
        words.putString("fabric_quality", "4 stars");

        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(stars).orElseThrow(), 0.0001D);
        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(fraction).orElseThrow(), 0.0001D);
        assertEquals(0.8D, CloakLiningQuality.readFabricQuality(words).orElseThrow(), 0.0001D);
        assertEquals("★★★★☆", CloakLiningQuality.starString(0.8F));
    }

    @Test
    void explicitPercentStringsKeepTheirPercentUnitAndCommaDecimalsWork() {
        CompoundTag fivePercent = new CompoundTag();
        fivePercent.putString("quality", "5%");
        CompoundTag commaDecimal = new CompoundTag();
        commaDecimal.putString("quality", "65,5%");

        assertEquals(0.05D, CloakLiningQuality.readFabricQuality(fivePercent).orElseThrow(), 0.0001D);
        assertEquals(0.655D, CloakLiningQuality.readFabricQuality(commaDecimal).orElseThrow(), 0.0001D);
    }

    @Test
    void gradeLabelsAndNormalizedPercentConversionAreStable() {
        assertEquals("tooltip.worldsbeyond.lining.grade.4", CloakLiningQuality.gradeKey(0.8F));
        assertEquals("tooltip.worldsbeyond.lining.grade.5", CloakLiningQuality.gradeKey(1.0F));
        assertEquals(0.75F, CloakLiningQuality.normalizeQuality(75.0D), 0.0001F);
    }

    @Test
    void appliedCloakReadsQualitySourceFromNestedLiningData() {
        CompoundTag applied = new CompoundTag();
        applied.putString("QualitySource", CloakLiningQuality.SOURCE_WEAVERS_PARADISE);
        assertEquals("tooltip.worldsbeyond.lining.source.weavers_paradise",
            CloakLiningQuality.sourceKey(applied));
        assertEquals("tooltip.worldsbeyond.lining.source.fallback",
            CloakLiningQuality.sourceKey(new CompoundTag()));
    }

    @Test
    void carriedQualityNbtIsRecognizedWhenReusedAsQualityMetadata() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat(CloakLiningQuality.QUALITY_KEY, 0.87F);

        assertEquals(0.87D, CloakLiningQuality.readFabricQuality(tag).orElseThrow(), 0.0001D);
    }

    @Test
    void missingQualityUsesEmptyResultRatherThanInventingAScore() {
        assertTrue(CloakLiningQuality.readFabricQuality(new CompoundTag()).isEmpty());
    }
}
