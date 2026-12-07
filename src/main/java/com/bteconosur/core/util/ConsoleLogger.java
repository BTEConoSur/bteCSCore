package com.bteconosur.core.util;

import java.io.File;
import java.io.FileWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.bukkit.configuration.file.YamlConfiguration;

import com.bteconosur.core.BTEConoSur;
import com.bteconosur.core.config.ConfigHandler;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.json.JsonUtils;

import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * Utilidad centralizada para registrar mensajes en la consola del servidor.
 * Proporciona métodos de info, debug, advertencia y error con soporte para
 * serialización JSON y notificaciones asincrónicas a Discord.
 */
public class ConsoleLogger {

    private static YamlConfiguration config = ConfigHandler.getInstance().getConfig();

    private static final ComponentLogger logger = BTEConoSur.getInstance().getComponentLogger();
    private static final MiniMessage miniMessage = MiniMessage.miniMessage();

    /**
     * Registra un mensaje de información en la consola.
     *
     * @param message mensaje a registrar.
     */
    public static void info(String message) {
        logger.info(miniMessage.deserialize((LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("info-prefix") + message)));
    }

    /**
     * Registra un mensaje de información con objeto serializado en JSON.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar en JSON.
     */
    public static void info(String message, Object object) {
        String json = formatObjectForLog(object);
        logger.info(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("info-prefix") + message + "\n" + json));
    }

    /**
     * Registra un mensaje de debug si el modo debug está habilitado.
     *
     * @param message mensaje a registrar.
     */
    public static void debug(String message) {
        if (config.getBoolean("debug-mode", false)) {
            logger.info(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("debug-prefix") + message));
        }
    }

    /**
     * Registra un mensaje de debug con objeto serializado si debug está habilitado.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar.
     */
    public static void debug(String message, Object object) {
        if (config.getBoolean("debug-mode", false)) {
            String json = formatObjectForLog(object);
            logger.info(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("debug-prefix") + message + "\n" + json));
        }
    }

    /**
     * Registra un mensaje de advertencia en consola y lo notifica a Discord.
     *
     * @param message mensaje a registrar.
     */
    public static void warn(String message) {
        logger.warn(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("warn-prefix") + message));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-warn-log").replace("%message%", message));
        }
    }

    /**
     * Registra un mensaje de advertencia con objeto serializado.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar.
     */
    public static void warn(String message, Object object) {
        String json = formatObjectForLog(object);
        logger.warn(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("warn-prefix") + message + "\n" + json));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-warn-log").replace("%message%", message + "\n" + json));
        }
    }

    /**
     * Registra un mensaje de error en consola y lo notifica a Discord y desarrolladores.
     *
     * @param message mensaje a registrar.
     */
    public static void error(String message) {
        logger.error(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("error-prefix") + message));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-error-log").replace("%message%", message));
            DiscordLogger.notifyDevs(message);
        }
    }

    /**
     * Registra un mensaje de error con objeto serializado.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar.
     */
    public static void error(String message, Object object) {
        String json = formatObjectForLog(object);
        logger.error(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("error-prefix") + message + "\n" + json));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-error-log").replace("%message%", message + "\n" + json));
            DiscordLogger.notifyDevs(message);
        }
    }

    /**
     * Registra un mensaje de error con objeto y excepción.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar.
     * @param throwable excepción ocurrida.
     */
    public static void error(String message, Object object, Throwable throwable) {
        String json = JsonUtils.toJson(object);
        String errorInfo = getCompactStackTrace(throwable);
        logger.error(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("error-prefix") + message + "\n" + json + "\n" + errorInfo));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-error-log").replace("%message%", message + "\n" + json));
            DiscordLogger.notifyDevs(errorInfo);
        }
        saveStackTraceToFile(message, throwable);
    }

    /**
     * Registra un mensaje de error con excepción.
     *
     * @param message mensaje a registrar.
     * @param throwable excepción ocurrida.
     */
    public static void error(String message, Throwable throwable) {
        String errorInfo = getCompactStackTrace(throwable);
        logger.error(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + LanguageHandler.getText("error-prefix") + message + "\n" + errorInfo));
        if (shouldNotifyDiscord(message)) {
            DiscordLogger.staffConsoleLog(LanguageHandler.getText("ds-error-log").replace("%message%", message));
            DiscordLogger.notifyDevs(errorInfo);
        }
        saveStackTraceToFile(message, throwable);
    }   

    private static boolean shouldNotifyDiscord(String message) {
        String discordError = LanguageHandler.getText("ds-error.not-jda");
        int separator = discordError.indexOf(':');
        return separator < 0 || !message.startsWith(discordError.substring(0, separator + 1));
    }

    private static String getCompactStackTrace(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        sb.append(throwable.getClass().getSimpleName()).append(" - ").append(throwable.getMessage());

        StackTraceElement[] trace = throwable.getStackTrace();
        int limit = Math.min(3, trace.length);
        for (int i = 0; i < limit; i++) {
            sb.append("\n  at ").append(trace[i]);
        }
        if (trace.length > 3) {
            sb.append("\n  ... ").append(trace.length - 3).append(" more");
        }

        return sb.toString();
    }

    private static void saveStackTraceToFile(String message, Throwable throwable) {
        try {
            File logsDir = new File(BTEConoSur.getInstance().getDataFolder(), "logs");
            if (!logsDir.exists()) {
                logsDir.mkdirs();
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
            String timestamp = LocalDateTime.now().format(formatter);
            String fileName = timestamp + ".log";
            File logFile = new File(logsDir, fileName);

            try (FileWriter writer = new FileWriter(logFile)) {
                writer.write("=== ERROR LOG ===\n");
                writer.write("Timestamp: " + LocalDateTime.now() + "\n");
                writer.write("Message: " + message + "\n");
                writer.write("Exception: " + throwable.getClass().getName() + "\n");
                writer.write("Reason: " + throwable.getMessage() + "\n");
                writer.write("\nStacktrace:\n");

                for (StackTraceElement element : throwable.getStackTrace()) {
                    writer.write("  at " + element + "\n");
                }

                writer.write("\n=== END LOG ===\n");
            }
        } catch (Exception e) {
            logger.warn("No se pudo guardar el stacktrace en archivo: " + e.getMessage());
        }
    }

    /**
     * Registra un mensaje genérico en la consola sin prefijos especiales.
     *
     * @param message mensaje a registrar.
     */
    public static void send(String message) {
        logger.info(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + message));
    }

    /**
     * Registra un mensaje genérico con objeto serializado en JSON.
     *
     * @param message mensaje a registrar.
     * @param object objeto a serializar en JSON.
     */
    public static void send(String message, Object object) {
        String json = formatObjectForLog(object);
        logger.info(miniMessage.deserialize(LanguageHandler.getText("prefix") + " " + message + "\n" + json));
    }

    private static String formatObjectForLog(Object object) {
        if (object instanceof Throwable throwable) {
            return getCompactStackTrace(throwable);
        }

        return JsonUtils.toJson(object);
    }

}
