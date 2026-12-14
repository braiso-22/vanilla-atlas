// Shared by every mod made from the template (scripts/sync-template.sh copies it into the mod's
// package): change it in the template.
package vanillaatlas.gametest

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo

/** The open screen: kept by `Gui` since 26.2, by `Minecraft` before. */
val Minecraft.currentScreen: Screen?
    //? if >=26.2 {
    get() = gui.screen()
    //?} else {
    /*get() = screen
    *///?}

/**
 * Shift + left click where the pointer is, for client game tests. Fabric's test input sends
 * clicks without modifiers and screens read Shift from the click's modifiers
 * (`MouseButtonEvent.hasShiftDown`), so holding the Shift key does nothing there: this sends the
 * click to the screen directly. Holding the sneak key is still right for sneaking in the world.
 */
fun ClientGameTestContext.shiftClick() = runOnClient<RuntimeException> { mc ->
    val screen = mc.currentScreen ?: error("no screen to shift-click on")
    val button = MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, SHIFT)
    val event = MouseButtonEvent(mc.mouseHandler.getScaledXPos(mc.window), mc.mouseHandler.getScaledYPos(mc.window), button)
    screen.mouseClicked(event, false)
    screen.mouseReleased(event)
}

/** The left Shift bit of a click's modifiers. */
private const val SHIFT = 1
