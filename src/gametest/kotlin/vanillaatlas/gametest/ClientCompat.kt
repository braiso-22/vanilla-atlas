package vanillaatlas.gametest

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen

/** The open screen: kept by `Gui` since 26.2, by `Minecraft` before. */
val Minecraft.currentScreen: Screen?
    //? if >=26.2 {
    get() = gui.screen()
    //?} else {
    /*get() = screen
    *///?}
