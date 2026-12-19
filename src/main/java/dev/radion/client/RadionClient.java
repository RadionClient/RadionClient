package dev.radion.client;

import dev.radion.client.rpc.DiscordRpc;
import net.fabricmc.api.ClientModInitializer;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.lwjgl.opengl.Display;

import java.nio.ByteBuffer;

/**
 * Client-side entrypoint for Radion Client.
 *
 * <p>This Java implementation is used on Minecraft 1.8.9 (Legacy Fabric).
 * Kotlin is not used on that version because Fabric Language Kotlin is not
 * available for Legacy Fabric. On modern versions the entrypoint is the
 * Kotlin class with the same name in {@code src/main/kotlin}.</p>
 */
public final class RadionClient implements ClientModInitializer {
    public static final String MOD_ID = "radion";
    public static final String VERSION = /*$ mod_version*/"1.0.0";
    public static final String MINECRAFT = /*$ minecraft*/"1.8.9";

    /** Window/taskbar title, e.g. {@code Radion Client 1.8.9 v1.0.0}. */
    private static final String TITLE = "Radion Client " + MINECRAFT + " v" + VERSION;

    /** How many ticks to keep re-asserting title + icon (400 = 20 seconds). */
    private static final int REASSERT_TICKS = 400;
    private static final int MAX_ICON_ATTEMPTS = 2;

    private static int tickCount;
    private static int iconAttempts;
    private static boolean iconApplied;

    @Override
    public void onInitializeClient() {
        System.out.println("[" + MOD_ID + "] Radion Client " + VERSION
                + " initialized (Minecraft " + MINECRAFT + ")");
        applyTitle();
        applyIcon();
        DiscordRpc.start(MINECRAFT, VERSION);

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            applyTitle();
            applyIcon();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (tickCount++ >= REASSERT_TICKS) {
                return;
            }
            if (!TITLE.equals(Display.getTitle())) {
                applyTitle();
            }
            if (!iconApplied) {
                applyIcon();
            }
        });
    }

    /** Sets the LWJGL window title. Safe to call repeatedly. */
    private static void applyTitle() {
        try {
            if (Display.isCreated()) {
                Display.setTitle(TITLE);
            }
        } catch (Throwable ignored) {
            // Display not created yet; retried on CLIENT_STARTED and ticks.
        }
    }

    /**
     * Sets the LWJGL window icon (16×16 and 32×32 RGBA). LWJGL2 caches by
     * array reference, so a fresh array is used on every attempt.
     */
    private static void applyIcon() {
        if (iconApplied || iconAttempts >= MAX_ICON_ATTEMPTS) {
            return;
        }
        iconAttempts++;
        try {
            if (!Display.isCreated()) {
                return;
            }
            ByteBuffer[] icons = {WindowIcons.rgba(16), WindowIcons.rgba(32)};
            Display.setIcon(icons);
            iconApplied = true;
        } catch (Throwable ignored) {
            // Icon is cosmetic; a failure here is never fatal.
        }
    }
}
