package com.gallium0202.createcolorfulcasing.registry;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SourceCasingResourcesTest {
    @Test
    void picksFirstAvailableVariantModel() {
        assertEquals("example:block/casing", model("""
                {"variants":{"":{"model":"example:block/casing"},
                "axis=x":{"model":"example:block/other"}}}
                """));
    }

    @Test
    void handlesWeightedVariantArrays() {
        assertEquals("example:block/first", model("""
                {"variants":{"": [{"weight":1},{"model":"example:block/first"},
                {"model":"example:block/second"}]}}
                """));
    }

    @Test
    void readsMultipartApplyAndSkipsMissingModels() {
        assertEquals("example:block/panel", model("""
                {"multipart":[{}, {"apply":[{}, {"model":"example:block/panel"}]}]}
                """));
    }

    @Test
    void prefersVariantsBeforeMultipart() {
        assertEquals("example:block/variant", model("""
                {"variants":{"":{"model":"example:block/variant"}},
                "multipart":[{"apply":{"model":"example:block/multipart"}}]}
                """));
    }

    @Test
    void returnsNullForAbsentOrMalformedModelData() {
        assertNull(SourceCasingResources.modelFromBlockstate(null));
        assertNull(model("{}"));
        assertNull(model("{\"variants\":{\"\":{\"model\":{}}}}"));
    }

    private static String model(String json) {
        return SourceCasingResources.modelFromBlockstate(JsonParser.parseString(json).getAsJsonObject());
    }
}
