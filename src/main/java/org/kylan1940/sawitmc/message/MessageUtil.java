package org.kylan1940.sawitmc.message;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.kylan1940.sawitmc.SawitMC;

import java.util.List;

public final class MessageUtil {

    private MessageUtil() {
    }

    public static void send(CommandSender sender, String path, String... placeholders) {

        List<String> messages = SawitMC.getInstance().getConfig().getStringList(path);

        if (messages.isEmpty()) {
            String message = SawitMC.getInstance().getConfig().getString(path);

            if (message == null || message.isEmpty()) {
                return;
            }

            sender.sendMessage(color(replace(message, placeholders)));
            return;
        }

        for (String message : messages) {
            sender.sendMessage(color(replace(message, placeholders)));
        }
    }

    public static String format(String message) {
        return color(replace(message));
    }

    private static String replace(String message, String... placeholders) {

        String prefix = SawitMC.getInstance().getConfig().getString("prefix", "");

        message = message.replace("%prefix%", prefix);

        for (int i = 0; i < placeholders.length; i += 2) {
            message = message.replace(placeholders[i], placeholders[i + 1]);
        }

        return message;
    }

    private static String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

}