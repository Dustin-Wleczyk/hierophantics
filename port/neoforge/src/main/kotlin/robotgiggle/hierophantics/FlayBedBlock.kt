package robotgiggle.hierophantics

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBrainsweep
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import at.petrak.hexcasting.forge.casting.BrainsweepData
import net.minecraft.core.BlockPos
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Util
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.attribute.BedRule
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.animal.allay.Allay
import net.minecraft.world.entity.npc.villager.Villager
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BedBlock
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BedPart
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import java.util.Optional

class FlayBedBlock(properties: Properties) : BedBlock(DyeColor.BLACK, properties), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState) = FlayBedEntity(pos, state)

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext) =
        Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0)

    override fun getBedRule(level: Level, pos: BlockPos) =
        BedRule(BedRule.Rule.ALWAYS, BedRule.Rule.NEVER, false, false, Optional.empty())

    override fun hasAnalogOutputSignal(state: BlockState) = true

    override fun getAnalogOutputSignal(state: BlockState, level: Level, pos: BlockPos, direction: net.minecraft.core.Direction): Int =
        when ((level.getBlockEntity(pos) as? FlayBedEntity)?.sleeper(level)) {
            is ServerPlayer -> 15
            is Villager -> 7
            else -> 0
        }
}

class FlayBedEntity(pos: BlockPos, state: BlockState) : BlockEntity(Hierophantics.BED_ENTITY.get(), pos, state) {
    private val headPos: BlockPos
        get() = if (blockState.getValue(BedBlock.PART) == BedPart.HEAD) blockPos
            else blockPos.relative(blockState.getValue(BedBlock.FACING))

    fun sleeper(level: Level): LivingEntity? {
        val pos = headPos
        val head = level.getBlockState(pos)
        if (!head.`is`(Hierophantics.BED.get()) || !head.getValue(BedBlock.OCCUPIED)) return null
        return level.getEntitiesOfClass(LivingEntity::class.java, AABB(pos).inflate(0.3)) {
            it.isSleeping && it.sleepingPos.orElse(null) == pos
        }.firstOrNull()
    }

    @Throws(MishapBadBrainsweep::class)
    fun validate(world: ServerLevel, sacrifice: Mob) {
        if (!sacrifice.isAlive || BrainsweepData.isBrainswept(sacrifice))
            throw MishapBadBrainsweep(sacrifice, blockPos)
        when (val subject = sleeper(world)) {
            is ServerPlayer -> when (sacrifice) {
                is Allay -> Unit
                is Villager -> if (sacrifice.villagerData.level() < 2 ||
                    MindLedger.get(world).names(subject.uuid).size >= Hierophantics.mindCap()) {
                    throw MishapBadBrainsweep(sacrifice, blockPos)
                }
                else -> throw MishapBadBrainsweep(sacrifice, blockPos)
            }
            is Villager -> if (sacrifice !is Villager) throw MishapBadBrainsweep(sacrifice, blockPos)
        }
    }

    // The caller runs vanilla brainsweeping only when the donor leaves their body.
    fun imbue(world: ServerLevel, sacrifice: Mob, pigment: FrozenPigment): Boolean {
        val subject = sleeper(world)
        val nearby = world.getNearestPlayer(blockPos.x.toDouble(), blockPos.y.toDouble(), blockPos.z.toDouble(),
            10.0, false) as? ServerPlayer
        when {
            subject == null -> {
                nearby?.let { Hierophantics.wasteMindCriterion.get().trigger(it) }
                val red = FrozenPigment(ItemStack(HexItems.DYE_PIGMENTS.getValue(DyeColor.RED).get()), Util.NIL_UUID)
                particles(world, red, 80)
                return true
            }
            subject === sacrifice -> nearby?.let { Hierophantics.fuseToSelfCriterion.get().trigger(it) }
            subject is Villager && sacrifice is Villager -> {
                VillagerFusion.merge(world, subject, sacrifice)
                nearby?.let { Hierophantics.fuseVillagersCriterion.get().trigger(it) }
            }
            subject is ServerPlayer -> {
                when (sacrifice) {
                    is Villager -> {
                        MindLedger.get(world).embed(subject.uuid, sacrifice.customName?.string)
                        Hallucinations.sync(subject, 3.0)
                    }
                    is Allay -> {
                        val effect = Hierophantics.DISCOUNT
                        val previous = subject.getEffect(effect)?.duration ?: 0
                        subject.addEffect(MobEffectInstance(effect, previous + MindCosts.discountExtension(previous)))
                    }
                    else -> return false
                }
                Hierophantics.embedMindCriterion.get().trigger(subject)
            }
            else -> return false
        }
        world.playSound(null, headPos, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.BLOCKS, 1.2f, 1f)
        particles(world, pigment, 60)
        return subject !== sacrifice
    }

    private fun particles(world: ServerLevel, pigment: FrozenPigment, amount: Int) {
        val head = headPos
        val foot = head.relative(blockState.getValue(BedBlock.FACING).opposite)
        for (part in listOf(head, foot)) {
            ParticleSpray(Vec3.atCenterOf(part).add(0.0, -0.17, 0.0), Vec3(0.0, 0.5, 0.0),
                1.3, 0.0, amount).sprayParticles(world, pigment)
        }
    }
}
