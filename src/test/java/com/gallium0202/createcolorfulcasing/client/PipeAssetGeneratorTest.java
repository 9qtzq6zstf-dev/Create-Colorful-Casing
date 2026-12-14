package com.gallium0202.createcolorfulcasing.client;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PipeAssetGeneratorTest {
    @Test
    void ordinaryPipeKeepsBothPanelsForEveryDirection() {
        var parts = JsonParser.parseString(PipeAssetGenerator.pipeBlockstate("example", "pipe"))
                .getAsJsonObject().getAsJsonArray("multipart");
        assertEquals(12, parts.size());
        for (String direction : new String[]{"down", "up", "north", "south", "west", "east"}) {
            for (String connected : new String[]{"false", "true"}) {
                long matches = parts.asList().stream().map(p -> p.getAsJsonObject())
                        .filter(p -> p.getAsJsonObject("when").has(direction))
                        .filter(p -> p.getAsJsonObject("when").get(direction).getAsString().equals(connected))
                        .filter(p -> p.getAsJsonObject("apply").get("model").getAsString()
                                .equals("example:block/pipe" + (connected.equals("true") ? "_open" : "_flat")))
                        .count();
                assertEquals(1, matches);
            }
        }
    }

    @Test
    void glassPipeKeepsFourSidesAndTwoEndsPerAxis() {
        var parts = JsonParser.parseString(PipeAssetGenerator.windowBlockstate("example", "pipe"))
                .getAsJsonObject().getAsJsonArray("multipart");
        assertEquals(18, parts.size());
        for (String axis : new String[]{"x", "y", "z"}) {
            for (String suffix : new String[]{"_flat", "_open"}) {
                long matches = parts.asList().stream().map(p -> p.getAsJsonObject())
                        .filter(p -> p.getAsJsonObject("when").get("axis").getAsString().equals(axis))
                        .filter(p -> p.getAsJsonObject("apply").get("model").getAsString()
                                .equals("example:block/pipe" + suffix))
                        .count();
                assertEquals(suffix.equals("_flat") ? 4 : 2, matches);
            }
        }
    }

    @Test
    void openingFrameKeepsTheCenterClear() {
        var model = JsonParser.parseString(PipeAssetGenerator.pipeOpeningFrame("example:block/casing"))
                .getAsJsonObject();
        assertFalse(model.get("ambientocclusion").getAsBoolean());
        assertEquals("minecraft:cutout", model.get("render_type").getAsString());
        assertEquals("example:block/casing", model.getAsJsonObject("textures").get("frame").getAsString());
        var elements = model.getAsJsonArray("elements");
        assertEquals(4, elements.size());
        for (var element : elements) {
            var from = element.getAsJsonObject().getAsJsonArray("from");
            var to = element.getAsJsonObject().getAsJsonArray("to");
            assertEquals(16, from.get(2).getAsInt());
            assertEquals(16, to.get(2).getAsInt());
            boolean overlapsCenter = from.get(0).getAsInt() < 13 && to.get(0).getAsInt() > 3
                    && from.get(1).getAsInt() < 13 && to.get(1).getAsInt() > 3;
            assertFalse(overlapsCenter);
        }
    }
}
