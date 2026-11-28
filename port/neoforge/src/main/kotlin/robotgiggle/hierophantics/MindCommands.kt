package robotgiggle.hierophantics

import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.network.chat.Component
import net.neoforged.neoforge.event.RegisterCommandsEvent

internal object MindCommands {
    fun register(event: RegisterCommandsEvent) {
        event.dispatcher.register(Commands.literal("hierophantics")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("addMind").then(Commands.argument("target", EntityArgument.player()).executes { context ->
                val target = EntityArgument.getPlayer(context, "target")
                MindLedger.get(target.level()).embed(target.uuid, null)
                Hallucinations.sync(target)
                context.source.sendSuccess({ Component.translatable("command.hierophantics.add_mind", target.name) }, false)
                1
            }))
            .then(Commands.literal("disable").then(Commands.argument("target", EntityArgument.player()).executes { context ->
                val target = EntityArgument.getPlayer(context, "target")
                if (MindLedger.get(target.level()).setDisabled(target.uuid, true)) {
                    context.source.sendSuccess({ Component.translatable("command.hierophantics.disable", target.name) }, true)
                    1
                } else {
                    context.source.sendFailure(Component.translatable("command.hierophantics.disable.already", target.name))
                    0
                }
            })))
    }
}
