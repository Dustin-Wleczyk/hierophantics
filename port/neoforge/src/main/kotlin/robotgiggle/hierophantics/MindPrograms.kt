package robotgiggle.hierophantics

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.getBool
import at.petrak.hexcasting.api.casting.getPositiveDouble
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.lib.HexSounds
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent
import java.util.Optional
import java.util.UUID
import java.util.WeakHashMap

internal object MindPrograms {
    val readHex = read { it.hex.orElse(null) }
    val readTrigger = read { it.trigger.orElse(null)?.let(::TriggerIota) }
    val writeHex = write(MediaConstants.CRYSTAL_UNIT) { args, env, mind ->
        val hex = args[1]
        if (hex is NullIota) mind.copy(hex = Optional.empty())
        else {
            if (hex !is ListIota) throw MishapInvalidIota.ofType(hex, 0, "list")
            MishapOthersName.getTrueNameMishapFromDatum(env.world, hex, env.castingEntity as? ServerPlayer)?.let { throw it }
            mind.copy(hex = Optional.of(hex))
        }
    }
    val writeTrigger = write(MediaConstants.SHARD_UNIT) { args, _, mind ->
        val trigger = args[1]
        when (trigger) {
            is NullIota -> mind.copy(trigger = Optional.empty())
            is TriggerIota -> mind.copy(trigger = Optional.of(trigger.trigger))
            else -> throw MishapInvalidIota.ofType(trigger, 0, "trigger")
        }
    }
    val mute = write(0) { args, _, mind -> mind.copy(muted = args.getBool(1, 2)) }
    val free = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val ref = reference(args[0], 0)
            val player = env.castingEntity as? ServerPlayer
            if (player?.uuid != ref.host) throw MissingMind(true)
            val ledger = MindLedger.get(env.world)
            requireEnabled(ledger, ref, player, "free")
            if (ledger.program(ref) == null) throw MissingMind(false)
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    ledger.release(ref)
                    (env.castingEntity as? ServerPlayer)?.let { Hallucinations.sync(it) }
                }
            }, 0, emptyList())
        }
    }
    val reenable = object : SpellAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = env.castingEntity as? ServerPlayer ?: throw MissingMind(true)
            val ledger = MindLedger.get(env.world)
            val cost = if (ledger.isDisabled(player.uuid)) MediaConstants.DUST_UNIT * ledger.names(player.uuid).size else 0L
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) { ledger.setDisabled(player.uuid, false) }
            }, cost, emptyList())
        }
    }

    val damageTrigger = trigger(MindTrigger.DAMAGE)
    val attackTrigger = trigger(MindTrigger.ATTACK)
    val breakTrigger = trigger(MindTrigger.BREAK)
    val dropTrigger = trigger(MindTrigger.DROP)
    val jumpTrigger = trigger(MindTrigger.JUMP)
    val teleportTrigger = trigger(MindTrigger.TELEPORT)
    val invertTrigger = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val current = (args[0] as? TriggerIota)?.trigger
            if (current == null || current.threshold < 0)
                throw MishapInvalidIota.ofType(args[0], 0, "threshold_trigger")
            return listOf(TriggerIota(current.copy(inverted = !current.inverted)))
        }
    }

    fun threshold(kind: String) = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            return listOf(TriggerIota(MindTrigger(kind, args.getPositiveDouble(0, argc), "", false)))
        }
    }
    val typedDamageTrigger = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val owner = env.castingEntity as? ServerPlayer
            val lastDamage = owner?.let { MindLedger.get(env.world).lastDamageType(it.uuid) }
            return listOf(TriggerIota(lastDamage?.let { MindTrigger.typedDamage(it) } ?: MindTrigger.DAMAGE))
        }
    }

    private fun trigger(value: MindTrigger) = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> = listOf(TriggerIota(value))
    }

    private fun reference(iota: Iota, depth: Int) = iota as? MindReferenceIota
        ?: throw MishapInvalidIota.ofType(iota, depth, "mind_reference")

    private fun read(output: (MindProgram) -> Iota?) = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val ref = reference(args[0], 0)
            val ledger = MindLedger.get(env.world)
            requireEnabled(ledger, ref, env.castingEntity as? ServerPlayer, "read")
            val mind = ledger.program(ref) ?: throw MissingMind(false)
            return listOf(output(mind) ?: NullIota())
        }
    }

    private fun write(cost: Long, update: (List<Iota>, CastingEnvironment, MindProgram) -> MindProgram): SpellAction =
        object : SpellAction {
            override val argc = 2
            override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
                val ref = reference(args[0], 1)
                val player = env.castingEntity as? ServerPlayer
                if (player?.uuid != ref.host) throw MissingMind(true)
                val ledger = MindLedger.get(env.world)
                requireEnabled(ledger, ref, player, "write")
                val old = ledger.program(ref) ?: throw MissingMind(false)
                val next = update(args, env, old)
                return SpellAction.Result(object : RenderedSpell {
                    override fun cast(env: CastingEnvironment) { ledger.setProgram(ref, next) }
                }, cost, emptyList())
            }
        }

    private fun requireEnabled(ledger: MindLedger, ref: MindReferenceIota, player: ServerPlayer?, verb: String) {
        if (ledger.isDisabled(ref.host)) throw DisabledMinds(player?.uuid == ref.host, verb)
    }

    private class DisabledMinds(private val owner: Boolean, private val verb: String) : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.PURPLE)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context): Component {
            val scope = if (owner) "yours" else "other"
            return error("hierophantics:minds_disabled.$scope", Component.translatable("hierophantics.mishap.minds_disabled.action.$verb"))
        }
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }

    private class MissingMind(private val foreign: Boolean) : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(if (foreign) DyeColor.BLACK else DyeColor.PURPLE)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) =
            error(if (foreign) "hierophantics:not_your_mind" else "hierophantics:mind_freed")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>): TreeList<Iota> {
            if (foreign) env.mishapEnvironment.blind(100)
            return stack
        }
    }
}

internal object MindTriggers {
    private val bypass = TagKey.create(Registries.DAMAGE_TYPE, Hierophantics.id("bypasses_damage_trigger"))
    private val executing = mutableSetOf<UUID>()
    private val samples = WeakHashMap<ServerPlayer, ThresholdSample>()
    private val motion = WeakHashMap<ServerPlayer, MotionSample>()

    private data class ThresholdSample(val health: Double, val breath: Double, val hunger: Double, val fall: Double) {
        fun value(kind: String): Double? = when (kind) {
            "health" -> health
            "breath" -> breath
            "hunger" -> hunger
            "fall" -> fall
            else -> null
        }
    }

    private data class MotionContext(val level: ServerLevel, val vehicle: UUID?, val sleeping: Boolean)

    private class MotionSample(val context: MotionContext) {
        var latest = Vec3.ZERO
        var previousSpeed = 0.0
        var earlierSpeed = 0.0
        var warmup = 3
    }

    fun onServerTick(event: ServerTickEvent.Post) {
        for (level in event.server.allLevels) {
            for (player in level.players()) {
                if (player.isDeadOrDying) {
                    samples.remove(player)
                    motion.remove(player)
                    continue
                }
                checkMotion(player)
                val current = ThresholdSample(player.health.toDouble(), player.airSupply / 30.0,
                    player.foodData.foodLevel.toDouble(), player.fallDistance)
                val previous = samples.put(player, current) ?: continue
                if (previous != current) runMinds(player, null) { trigger ->
                    val value = current.value(trigger.kind) ?: return@runMinds false
                    val prior = previous.value(trigger.kind) ?: return@runMinds false
                    trigger.threshold >= 0 && trigger.crosses(value, prior)
                }
            }
        }
    }

    private fun checkMotion(player: ServerPlayer) {
        val context = MotionContext(player.level(), player.vehicle?.uuid, player.isSleeping)
        val sample = motion[player]
        if (sample == null || sample.context != context) {
            motion[player] = MotionSample(context)
            return
        }
        val current = HexAPI.instance().getEntityVelocitySpecial(player)
        val speed = sample.latest.length()
        val teleported = speed >= 1.5 && speed > 4 * maxOf(sample.previousSpeed, sample.earlierSpeed, current.length())
        val displacement = sample.latest
        val previousSpeed = sample.previousSpeed
        sample.earlierSpeed = previousSpeed
        sample.previousSpeed = speed
        sample.latest = current
        if (sample.warmup > 0) {
            sample.warmup--
            return
        }
        if (teleported) fire(player, MindTrigger.TELEPORT, Vec3Iota(displacement))
        else if (speed != previousSpeed) runMinds(player, null) { trigger ->
            trigger.kind == "velocity" && trigger.threshold >= 0 && trigger.crosses(speed, previousSpeed)
        }
    }

    fun onDamage(event: LivingDamageEvent.Post) {
        val player = event.entity as? ServerPlayer ?: return
        if (event.healthDamage <= 0 || event.source.`is`(bypass)) return
        val damageType = event.source.msgId
        val input = DoubleIota(event.originalDamage.toDouble())
        if (damageType != "hexcasting.overcast") fire(player, MindTrigger.DAMAGE, input)
        MindLedger.get(player.level()).recordDamage(player.uuid, damageType)
        fire(player, MindTrigger.typedDamage(damageType), input)
    }

    fun onDeath(event: LivingDeathEvent) {
        val player = event.entity as? ServerPlayer ?: return
        val ledger = MindLedger.get(player.level())
        if (ledger.names(player.uuid).isNotEmpty()) ledger.setDisabled(player.uuid, true)
        samples.remove(player)
        motion.remove(player)
    }

    @JvmStatic
    fun onAttack(owner: ServerPlayer, target: Entity) {
        fire(owner, MindTrigger.ATTACK, EntityIota(if (target is EnderDragonPart) target.parentMob else target))
    }

    @JvmStatic
    fun onBreak(owner: ServerPlayer, pos: BlockPos) {
        fire(owner, MindTrigger.BREAK, Vec3Iota(Vec3.atCenterOf(pos)))
    }

    @JvmStatic
    fun onDrop(owner: ServerPlayer, item: ItemEntity) {
        fire(owner, MindTrigger.DROP, EntityIota(item))
    }

    fun onJump(event: LivingJumpEvent) {
        val owner = event.entity as? ServerPlayer ?: return
        fire(owner, MindTrigger.JUMP)
    }

    private fun fire(player: ServerPlayer, trigger: MindTrigger, initial: Iota? = null) {
        runMinds(player, initial) { it == trigger }
    }

    private fun runMinds(player: ServerPlayer, initial: Iota?, matches: (MindTrigger) -> Boolean) {
        if (!executing.add(player.uuid)) return
        try {
            val world = player.level()
            val ledger = MindLedger.get(world)
            if (ledger.isDisabled(player.uuid)) return
            for (name in ledger.names(player.uuid)) {
                val program = ledger.program(MindReferenceIota(name, player.uuid)) ?: continue
                val hex = program.hex.orElse(null) ?: continue
                val trigger = program.trigger.orElse(null) ?: continue
                if (!matches(trigger)) continue
                val hand = if (!player.mainHandItem.isEmpty && player.offhandItem.isEmpty) InteractionHand.OFF_HAND
                    else InteractionHand.MAIN_HAND
                val vm = CastingVM(CastingImage().copy(stack = TreeList.from(listOfNotNull(initial))),
                    HieroMindCastEnv(player, hand, program.muted))
                val cast = vm.queueExecuteAndWrapIotas(hex.list, world)
                if (!program.muted) {
                    val sound = if (cast.resolutionType.success) Hierophantics.MIND_CAST.get() else HexSounds.CAST_FAILURE.value()
                    world.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1f, 1f)
                }
            }
        } finally {
            executing.remove(player.uuid)
        }
    }
}

class HieroMindCastEnv(player: ServerPlayer, hand: InteractionHand, val muted: Boolean) : PlayerBasedCastEnv(player, hand) {
    override fun getCastingHand(): InteractionHand = castingHand
    override fun getPigment() = HexAPI.instance().getPigment(caster)
    private var mediaRequested = 0L

    override fun extractMediaEnvironment(cost: Long, simulate: Boolean): Long {
        if (caster.isCreative) return 0
        if (!simulate) mediaRequested += cost.coerceIn(0L, MediaConstants.CRYSTAL_UNIT)
        return extractMediaFromInventory(cost, canOvercast(), simulate)
    }

    override fun postCast(image: CastingImage) {
        super.postCast(image)
        val clamped = mediaRequested.coerceAtMost(MediaConstants.CRYSTAL_UNIT)
        val strength = 1.2 * kotlin.math.ln(1.2 + clamped.toDouble() / MediaConstants.DUST_UNIT)
        Hallucinations.sync(caster, strength)
        mediaRequested = 0
    }
    override fun produceParticles(particles: ParticleSpray, pigment: FrozenPigment) {
        if (!muted) super.produceParticles(particles, pigment)
    }
}
