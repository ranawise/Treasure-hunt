package com.treasurehunt.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;

public final class Messages {

    private final FileConfiguration config;

    public Messages(FileConfiguration config) {
        this.config = config;
    }

    public void send(CommandSender receiver, String path, Map<String, String> placeholders) {
        String raw = config.getString(path);
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String applied = apply(raw, placeholders);
        Component line = LegacyComponentSerializer.legacyAmpersand().deserialize(applied);
        receiver.sendMessage(line);
    }

    public void send(CommandSender receiver, String path) {
        send(receiver, path, Map.of());
    }

    public String raw(String path, Map<String, String> placeholders) {
        String raw = config.getString(path);
        if (raw == null) {
            return "";
        }
        return apply(raw, placeholders);
    }

    public static Map<String, String> mapOf(String... pairs) {
        Map<String, String> out = new HashMap<>();
        if (pairs == null) {
            return out;
        }
        int limit = pairs.length - (pairs.length % 2);
        for (int i = 0; i < limit; i += 2) {
            out.put(pairs[i], pairs[i + 1]);
        }
        return out;
    }

    private static String apply(String template, Map<String, String> placeholders) {
        String out = template;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }
}
