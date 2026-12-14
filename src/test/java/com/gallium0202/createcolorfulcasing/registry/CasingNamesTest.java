package com.gallium0202.createcolorfulcasing.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CasingNamesTest {
    @Test
    void preservesPublishedCreatePath() {
        assertEquals("create/andesite_glass_casing", CasingNames.glassPath("create", "andesite_casing"));
    }

    @Test
    void keepsSourceNamespacesDistinct() {
        assertNotEquals(CasingNames.glassPath("first", "copper_casing"),
                CasingNames.glassPath("second", "copper_casing"));
    }

    @Test
    void removesOnlyTheTrailingCasingSuffix() {
        assertEquals("casing_support_glass_casing", CasingNames.legacyPath("casing_support_casing"));
        assertEquals("copper_casing_trim_glass_casing", CasingNames.legacyPath("copper_casing_trim"));
    }

    @Test
    void preservesNestedSourcePaths() {
        assertEquals("addon/decor/copper_glass_casing", CasingNames.glassPath("addon", "decor/copper_casing"));
    }

    @Test
    void keepsNamespaceSeparatorsUnambiguous() {
        assertNotEquals(CasingNames.glassPath("a_b", "c_casing"),
                CasingNames.glassPath("a", "b_c_casing"));
    }
}
