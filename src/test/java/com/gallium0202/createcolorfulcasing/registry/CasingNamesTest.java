package com.gallium0202.createcolorfulcasing.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class CasingNamesTest {
    @Test
    void namesDependOnlyOnTheCompleteSourceId() {
        assertEquals("mod_a/steel_glass_casing", CasingNames.glassPath("mod_a", "steel_casing"));
        assertEquals("mod_b/steel_glass_casing", CasingNames.glassPath("mod_b", "steel_casing"));
        assertEquals("mod_a/steel_glass_casing", CasingNames.glassPath("mod_a", "steel_casing"));
    }

    @Test
    void namespaceSeparatorCannotCollideWithSourceUnderscores() {
        assertNotEquals(CasingNames.glassPath("a_b", "c_casing"),
                CasingNames.glassPath("a", "b_c_casing"));
    }

    @Test
    void legacyPathIsPreservedForMigration() {
        assertEquals("andesite_glass_casing", CasingNames.legacyPath("andesite_casing"));
    }
}
