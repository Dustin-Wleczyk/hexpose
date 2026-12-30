package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import miyucomics.hexpose.iotas.DisplayIota
import net.minecraft.network.chat.PlayerChatMessage
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import java.time.Duration
import java.time.Instant
import java.util.WeakHashMap
import kotlin.math.floor

object ChatHistory {
    const val CAPACITY = 128
    private val histories = WeakHashMap<MinecraftServer, ArrayDeque<Message>>()

    @JvmStatic
    fun record(player: ServerPlayer, message: PlayerChatMessage) {
        val history = histories.getOrPut(player.level().server) { ArrayDeque(CAPACITY) }
        if (history.size == CAPACITY) history.removeFirst()
        history.addLast(Message(DisplayIota.createSanitized(player.name),
            DisplayIota.createSanitized(message.decoratedContent()), message.timeStamp()))
    }

    internal fun read(server: MinecraftServer, index: Int): List<Iota> {
        val history = histories[server] ?: return listOf(NullIota())
        val message = history.getOrNull(history.lastIndex - index) ?: return listOf(NullIota())
        val ticks = floor(Duration.between(message.timestamp, Instant.now()).toMillis() / 50.0)
        return listOf(message.sender, message.content, DoubleIota(ticks))
    }

    private data class Message(val sender: DisplayIota, val content: DisplayIota, val timestamp: Instant)
}
