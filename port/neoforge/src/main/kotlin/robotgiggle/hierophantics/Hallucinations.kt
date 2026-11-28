package robotgiggle.hierophantics

import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.event.entity.player.PlayerEvent

object Hallucinations {
    fun onJoin(event: PlayerEvent.PlayerLoggedInEvent) {
        val player = event.entity as? ServerPlayer ?: return
        sync(player)
    }

    fun sync(player: ServerPlayer, boost: Double = 0.0) {
        HallucinationPacket.send(player, MindLedger.get(player.level()).names(player.uuid).size, boost)
    }

    @JvmStatic
    fun overcast(player: ServerPlayer) {
        val minds = MindLedger.get(player.level()).names(player.uuid).size
        if (minds > 0) HallucinationPacket.send(player, minds, 0.6)
    }
}
