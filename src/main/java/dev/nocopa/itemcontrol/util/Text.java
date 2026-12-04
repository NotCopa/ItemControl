package dev.nocopa.itemcontrol.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class Text {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.legacyAmpersand();

    private Text() {
    }

    public static Component color(String input) {
        String value = input == null ? "" : input;
        return SERIALIZER.deserialize(value).decoration(TextDecoration.ITALIC, false);
    }
}
