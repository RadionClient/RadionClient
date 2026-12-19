package dev.radion.client

import dev.radion.client.rpc.DiscordRpc
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
//? if >=26.1 {
import org.lwjgl.sdl.SDLPixels
import org.lwjgl.sdl.SDLSurface
import org.lwjgl.sdl.SDLVideo
import org.lwjgl.sdl.SDL_Surface
import org.lwjgl.system.MemoryUtil
//?} else {
/*import org.lwjgl.glfw.GLFW
import org.lwjgl.glfw.GLFWImage
import org.lwjgl.system.MemoryStack
*///?}

/**
 * Client-side entrypoint for Radion Client.
 *
 * This Kotlin implementation is used on modern versions (1.21.11 and 26.3).
 * On 1.8.9 the entrypoint is implemented in Java instead, see
 * `src/main/java/dev/radion/client/RadionClient.java`.
 */
class RadionClient : ClientModInitializer {
    override fun onInitializeClient() {
        logger.info("Radion Client {} initialized for Minecraft {}", VERSION, MINECRAFT)

        // The window exists by the time the client has started, so the title
        // set here replaces the default one (taskbar and title bar included).
        ClientLifecycleEvents.CLIENT_STARTED.register {
            try {
                Minecraft.getInstance().window.setTitle("Radion Client $MINECRAFT v$VERSION")
            } catch (t: Throwable) {
                logger.warn("Could not set the window title", t)
            }
            applyWindowIcon()
            DiscordRpc.start(MINECRAFT, VERSION)
        }
    }

    /**
     * Sets the window/taskbar icon to the mod icon (icon.png).
     *
     * On 26.3+ (SDL backend) an SDL_Surface is created from RGBA pixels and
     * passed to SDL_SetWindowIcon. On 1.21.x (GLFW backend) a GLFWImage
     * array is passed to glfwSetWindowIcon. Both read the pixels synchronously.
     */
    private fun applyWindowIcon() {
        try {
            //? if >=26.1 {
            val handle = Minecraft.getInstance().window.handle()
            val pixels = WindowIcons.rgba(32)
            val surface = SDLSurface.nSDL_CreateSurface(32, 32, SDLPixels.SDL_PIXELFORMAT_RGBA32)
            if (surface != 0L) {
                try {
                    MemoryUtil.memCopy(pixels, SDL_Surface.npixels(surface)!!)
                    SDLVideo.nSDL_SetWindowIcon(handle, surface)
                } finally {
                    SDLSurface.nSDL_DestroySurface(surface)
                }
            }
            //?} else {
            /*val handle = Minecraft.getInstance().window.handle()
            val stack = MemoryStack.stackPush()
            try {
                val images = GLFWImage.malloc(2, stack)
                val thirtyTwo = WindowIcons.rgba(32)
                val sixteen = WindowIcons.rgba(16)
                images.position(0)
                images.width(32).height(32).pixels(thirtyTwo)
                images.position(1)
                images.width(16).height(16).pixels(sixteen)
                images.position(0)
                GLFW.glfwSetWindowIcon(handle, images)
            } finally {
                stack.close()
            }
            *///?}
        } catch (t: Throwable) {
            logger.warn("Could not set the window icon", t)
        }
    }

    companion object {
        const val MOD_ID: String = "radion"
        const val VERSION: String = /*$ mod_version*/"1.0.0";
        const val MINECRAFT: String = /*$ minecraft*/"26.3";

        private val logger = LoggerFactory.getLogger(MOD_ID)
    }
}
