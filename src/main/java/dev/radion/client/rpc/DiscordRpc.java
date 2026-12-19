package dev.radion.client.rpc;

import club.minnced.discord.rpc.DiscordRPC;
import club.minnced.discord.rpc.DiscordRichPresence;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class DiscordRpc {
    private static final String LOG_PREFIX = "[Radion Client] ";
    private static final String CONFIG_NAME = "radion-client.properties";

    private static final String DEFAULT_CLIENT_ID = "1581950732846895156";

    private static final String DEFAULT_DETAILS = "Minecraft {minecraft}";
    private static final String DEFAULT_STATE = "Radion Client v{version}";
    private static final String DEFAULT_LARGE_IMAGE_KEY = "radion";
    private static final String DEFAULT_LARGE_IMAGE_TEXT = "Radion Client v{version}";
    private static final String DEFAULT_SMALL_IMAGE_KEY = "minecraft";
    private static final String DEFAULT_SMALL_IMAGE_TEXT = "Minecraft {minecraft}";

    private static boolean started = false;

    private static DiscordRichPresence presence;
    private static Thread callbacksThread;

    private DiscordRpc() {
    }

    public static synchronized void start(String minecraftVersion, String clientVersion) {
        if (started) {
            return;
        }
        started = true;

        try {
            Properties config = loadConfig();

            if (!Boolean.parseBoolean(config.getProperty("rpc.enabled", "true"))) {
                log("Discord RPC disabled in " + CONFIG_NAME);
                return;
            }

            String clientId = config.getProperty("rpc.clientId", DEFAULT_CLIENT_ID).trim();
            if (clientId.isEmpty()) {
                log("Discord RPC has an empty rpc.clientId in " + CONFIG_NAME + "; skipping");
                return;
            }

            String details = format(config.getProperty("rpc.details", DEFAULT_DETAILS),
                    minecraftVersion, clientVersion);
            String state = format(config.getProperty("rpc.state", DEFAULT_STATE),
                    minecraftVersion, clientVersion);
            String largeKey = config.getProperty("rpc.largeImageKey", DEFAULT_LARGE_IMAGE_KEY).trim();
            String largeText = format(config.getProperty("rpc.largeImageText", DEFAULT_LARGE_IMAGE_TEXT),
                    minecraftVersion, clientVersion);
            String smallKey = config.getProperty("rpc.smallImageKey", DEFAULT_SMALL_IMAGE_KEY).trim();
            String smallText = format(config.getProperty("rpc.smallImageText", DEFAULT_SMALL_IMAGE_TEXT),
                    minecraftVersion, clientVersion);
            boolean showElapsedTime = Boolean.parseBoolean(
                    config.getProperty("rpc.showElapsedTime", "true"));

            final DiscordRPC rpc = DiscordRPC.INSTANCE;


            rpc.Discord_Initialize(clientId, null, false, null);

            presence = new DiscordRichPresence();
            presence.details = details;
            presence.state = state;
            presence.largeImageKey = largeKey;
            presence.largeImageText = largeText;
            presence.smallImageKey = smallKey;
            presence.smallImageText = smallText;
            if (showElapsedTime) {
                presence.startTimestamp = System.currentTimeMillis() / 1000L;
            }
            rpc.Discord_UpdatePresence(presence);

            callbacksThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    while (!Thread.currentThread().isInterrupted()) {
                        try {
                            rpc.Discord_RunCallbacks();
                            Thread.sleep(2000L);
                        } catch (InterruptedException e) {
                            break;
                        } catch (Throwable t) {

                            break;
                        }
                    }
                }
            }, "radion-discord-rpc");
            callbacksThread.setDaemon(true);
            callbacksThread.start();

            Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (callbacksThread != null) {
                            callbacksThread.interrupt();
                        }
                    } catch (Throwable ignored) {
                    }
                    try {
                        rpc.Discord_ClearPresence();
                        rpc.Discord_Shutdown();
                    } catch (Throwable ignored) {
                    }
                }
            }, "radion-discord-rpc-shutdown"));

            log("Discord RPC started (details: \"" + details + "\", state: \"" + state + "\")");
        } catch (Throwable t) {
            log("Discord RPC unavailable (" + t + "); continuing without it");
        }
    }


    private static Properties loadConfig() {
        Properties props = new Properties();
        setDefaults(props);

        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_NAME);

            if (Files.exists(file)) {
                Properties fromFile = new Properties();
                try (InputStream in = Files.newInputStream(file)) {
                    fromFile.load(in);
                }

                for (String name : fromFile.stringPropertyNames()) {
                    String value = fromFile.getProperty(name);
                    if (value != null && !value.trim().isEmpty()) {
                        props.setProperty(name, value.trim());
                    }
                }
            } else {
                Path parent = file.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                try (OutputStream out = Files.newOutputStream(file)) {
                    props.store(out, "Radion Client Discord Rich Presence settings");
                }
                log("created " + file);
            }
        } catch (Throwable t) {
            log("could not read " + CONFIG_NAME + " (" + t + "); using defaults");
        }

        return props;
    }

    private static void setDefaults(Properties props) {
        props.setProperty("rpc.enabled", "true");
        props.setProperty("rpc.clientId", DEFAULT_CLIENT_ID);
        props.setProperty("rpc.details", DEFAULT_DETAILS);
        props.setProperty("rpc.state", DEFAULT_STATE);
        props.setProperty("rpc.largeImageKey", DEFAULT_LARGE_IMAGE_KEY);
        props.setProperty("rpc.largeImageText", DEFAULT_LARGE_IMAGE_TEXT);
        props.setProperty("rpc.smallImageKey", DEFAULT_SMALL_IMAGE_KEY);
        props.setProperty("rpc.smallImageText", DEFAULT_SMALL_IMAGE_TEXT);
        props.setProperty("rpc.showElapsedTime", "true");
    }

    private static String format(String template, String minecraftVersion, String clientVersion) {
        return template.replace("{minecraft}", minecraftVersion).replace("{version}", clientVersion);
    }


    private static void log(String message) {
        try {
            System.out.println(LOG_PREFIX + message);
        } catch (Throwable ignored) {
        }
    }
}
