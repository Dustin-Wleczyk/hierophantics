package robotgiggle.hierophantics

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getLivingEntityButNotArmorStand
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.misc.MediaConstants
import com.mojang.serialization.Codec
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.Pose
import net.minecraft.world.entity.npc.villager.Villager
import net.minecraft.world.entity.schedule.Activity
import net.minecraft.world.level.block.AbstractBedBlock
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.tick.EntityTickEvent
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

internal object VillagerExhaustion : SpellAction {
    override val argc = 1
    private const val REST_DURATION = 600L
    private const val PLAYER_SLEEP_DURATION = 300
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Hierophantics.MOD_ID)
    private val restUntil = attachments.register("villager_rest_until") { ->
        AttachmentType.builder(Supplier { 0L }).serialize(Codec.LONG.fieldOf("rest_until")).build()
    }

    fun register(bus: IEventBus) {
        attachments.register(bus)
        NeoForge.EVENT_BUS.addListener(::tick)
        NeoForge.EVENT_BUS.addListener(::allowBedlessSleep)
    }

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getLivingEntityButNotArmorStand(env.world, 0, argc)
        env.assertEntityInRange(target)
        if (target !is Villager && (target !is ServerPlayer || !canSleep(target)))
            throw MishapBadEntity(target, Component.translatable("hexcasting.mishap.invalid_value.class.entity.villager"))
        return SpellAction.Result(object : RenderedSpell {
            override fun cast(env: CastingEnvironment) {
                when (target) {
                    is Villager -> {
                        target.setData(restUntil, env.world.gameTime + REST_DURATION)
                        target.brain.setActiveActivityIfPossible(Activity.REST)
                    }
                    is ServerPlayer -> startPlayerSleep(target)
                }
            }
        }, MediaConstants.CRYSTAL_UNIT, emptyList())
    }

    private fun canSleep(player: ServerPlayer) = Hierophantics.playerSleepSpell.get() &&
        MindLedger.get(player.level()).names(player.uuid).isNotEmpty()

    private fun startPlayerSleep(player: ServerPlayer) {
        val level = player.level()
        if (!level.isDarkOutside || !canSleep(player) || player.isSleeping) return
        val pos = player.blockPosition()
        if (!player.startSleeping(pos)) {
            player.stopRiding()
            player.setPos(Vec3.atBottomCenterOf(pos).add(0.0, 0.6875, 0.0))
            player.pose = Pose.SLEEPING
            player.setSleepingPos(pos)
            player.deltaMovement = Vec3.ZERO
            player.needsSync = true
        }
        player.sleepCounter = 0
        player.addEffect(MobEffectInstance(Hierophantics.SLEEP_ANYWHERE, PLAYER_SLEEP_DURATION, 0, false, false))
        level.updateSleepingPlayerList()
    }

    private fun allowBedlessSleep(event: CanContinueSleepingEvent) {
        val player = event.entity as? ServerPlayer ?: return
        if (!player.hasEffect(Hierophantics.SLEEP_ANYWHERE) || !canSleep(player)) return
        val pos = player.sleepingPos.orElse(null) ?: return
        if (player.level().getBlockState(pos).block !is AbstractBedBlock) event.setContinueSleeping(true)
    }

    private fun tick(event: EntityTickEvent.Post) {
        val villager = event.entity as? Villager ?: return
        val level = villager.level() as? ServerLevel ?: return
        if (!villager.hasData(restUntil)) return
        if (level.gameTime >= villager.getData(restUntil)) {
            villager.removeData(restUntil)
            villager.brain.updateActivityFromSchedule(level.environmentAttributes(), level.gameTime, villager.position())
        } else {
            villager.brain.setActiveActivityIfPossible(Activity.REST)
        }
    }
}
