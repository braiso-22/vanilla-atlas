package vanillaatlas

import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel

/**
 * Runs something a few ticks later on the server thread, e.g. the second of two sounds played
 * one after the other. Each loader calls [tick] at the end of every server tick.
 */
object DelayedTasks {
    private class Task(val level: ServerLevel, val dueTime: Long, val action: () -> Unit)

    private val tasks = mutableListOf<Task>()

    fun schedule(level: ServerLevel, delayTicks: Int, action: () -> Unit) {
        tasks += Task(level, level.gameTime + delayTicks, action)
    }

    fun tick(server: MinecraftServer) {
        if (tasks.isEmpty()) return
        val due = tasks.filter { it.level.server != server || it.level.gameTime >= it.dueTime }
        tasks -= due.toSet()
        due.filter { it.level.server == server }.forEach { it.action() }
    }
}
