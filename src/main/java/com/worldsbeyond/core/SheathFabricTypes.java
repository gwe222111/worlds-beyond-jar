package com.worldsbeyond.core;

/** Bootstrap-free textile ID validation shared by sheath item code and unit tests. */
public final class SheathFabricTypes {
    public static final String DEFAULT = "cotton_cloth";

    private SheathFabricTypes() {}

    public static boolean isValid(String fabricType) {
        return DEFAULT.equals(fabricType) || "silk_cloth".equals(fabricType)
            || "wool_cloth".equals(fabricType) || "jeans_cloth".equals(fabricType);
    }

    public static String normalize(String fabricType) {
        return isValid(fabricType) ? fabricType : DEFAULT;
    }
}
