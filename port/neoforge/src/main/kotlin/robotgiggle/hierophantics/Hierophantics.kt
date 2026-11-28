package robotgiggle.hierophantics

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.common.lib.HexAttributes
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.BlockItem
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.neoforged.bus.api.IEventBus
import net.neoforged.bus.api.EventPriority
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.neoforge.common.ModConfigSpec
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.registries.DeferredRegister
import robotgiggle.hierophantics.advancement.BedImbuementCriterion
import java.util.function.Supplier

@Mod(Hierophantics.MOD_ID)
class Hierophantics(bus: IEventBus, container: ModContainer) {
    init {
        container.registerConfig(ModConfig.Type.SYNCED, config)
        blocks.register(bus)
        items.register(bus)
        entities.register(bus)
        effects.register(bus)
        advancementTriggers.register(bus)
        sounds.register(bus)
        bus.addListener(HallucinationPacket::register)
        NeoForge.EVENT_BUS.addListener(Hallucinations::onJoin)
        VillagerExhaustion.register(bus)
        VillagerFusion.register(bus)
        NeoForge.EVENT_BUS.addListener(MindTriggers::onDamage)
        NeoForge.EVENT_BUS.addListener(MindTriggers::onJump)
        NeoForge.EVENT_BUS.addListener(MindTriggers::onServerTick)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MindTriggers::onDeath)
        NeoForge.EVENT_BUS.addListener(MindCommands::register)
        actions.register(bus)
        iotas.register(bus)
    }

    companion object {
        const val MOD_ID = "hierophantics"
        fun id(path: String) = Identifier.fromNamespaceAndPath(MOD_ID, path)

        private val configBuilder = ModConfigSpec.Builder()
        private val maxMinds = configBuilder.defineInRange("maxMinds", 64, 0, Int.MAX_VALUE)
        private val discount = configBuilder.defineInRange("mediaDiscount", 0.75, 0.0, 1.0)
        internal val playerSleepSpell = configBuilder.define("playerSleepSpell", true)
        private val config = configBuilder.build()

        fun mindCap() = maxMinds.get()
        fun isPlayerSleepSpellEnabled() = playerSleepSpell.get()

        private val blocks = DeferredRegister.createBlocks(MOD_ID)
        private val items = DeferredRegister.createItems(MOD_ID)
        private val entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID)
        private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID)
        private val effects = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID)
        private val advancementTriggers = DeferredRegister.create(Registries.TRIGGER_TYPE, MOD_ID)
        private val actions = DeferredRegister.create(HexRegistries.ACTION, MOD_ID)
        private val iotas = DeferredRegister.create(HexRegistries.IOTA_TYPE, MOD_ID)

        @JvmField val BED = blocks.registerBlock("flay_bed", ::FlayBedBlock,
            Supplier { BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_TILES).strength(4f, 4f).noOcclusion() })
        @JvmField val BED_ENTITY = entities.register("flay_bed") { ->
            BlockEntityType(BlockEntityType.BlockEntitySupplier(::FlayBedEntity), BED.get())
        }
        @JvmField val DISCOUNT = effects.register<MobEffect>("media_discount") { -> MediaDiscount() }
        @JvmField val SLEEP_ANYWHERE =
            effects.register<MobEffect>("sleep_anywhere") { -> object : MobEffect(MobEffectCategory.BENEFICIAL, 0) {} }
        internal val embedMindCriterion =
            advancementTriggers.register<BedImbuementCriterion>("embed_mind", Supplier(::BedImbuementCriterion))

        internal val fuseVillagersCriterion =
            advancementTriggers.register<BedImbuementCriterion>("fuse_villagers", Supplier(::BedImbuementCriterion))
        internal val fuseToSelfCriterion =
            advancementTriggers.register<BedImbuementCriterion>("fuse_to_self", Supplier(::BedImbuementCriterion))
        internal val wasteMindCriterion =
            advancementTriggers.register<BedImbuementCriterion>("waste_mind", Supplier(::BedImbuementCriterion))

        val MIND_CAST = sounds.register("hieromind_cast") { -> SoundEvent.createVariableRangeEvent(id("hieromind_cast")) }

        init {
            registerMindAction("get_mind_hex", "ddeqaa", MindPrograms.readHex)
            registerMindAction("set_mind_hex", "ddeedd", MindPrograms.writeHex)
            registerMindAction("get_mind_trigger", "ddewaa", MindPrograms.readTrigger)
            registerMindAction("set_mind_trigger", "ddewdd", MindPrograms.writeTrigger)
            registerMindAction("mute_mind", "ddweeee", MindPrograms.mute)
            registerMindAction("free_mind", "ddeawawa", MindPrograms.free)
            registerMindAction("make_damage_trigger", "qqqqqawwqdwa", MindPrograms.damageTrigger)
            registerMindAction("make_damage_type_trigger", "qqqqqawwqdwaqqwawqwa", MindPrograms.typedDamageTrigger)
            registerMindAction("make_attack_trigger", "qqqqqawwqwedweq", MindPrograms.attackTrigger)
            registerMindAction("make_break_trigger", "qqqqqawwwqaqqqqq", MindPrograms.breakTrigger)
            registerMindAction("make_drop_trigger", "qqqqqawweaqaddwd", MindPrograms.dropTrigger)
            registerMindAction("make_jump_trigger", "qqqqqawwqdwdwd", MindPrograms.jumpTrigger)
            registerMindAction("make_health_trigger", "qqqqqawwewawqada", MindPrograms.threshold("health"))
            registerMindAction("make_breath_trigger", "qqqqqawweqqqqqaa", MindPrograms.threshold("breath"))
            registerMindAction("make_hunger_trigger", "qqqqqawwaedwda", MindPrograms.threshold("hunger"))
            registerMindAction("make_fall_trigger", "qqqqqawweawawa", MindPrograms.threshold("fall"))
            registerMindAction("make_velocity_trigger", "qqqqqawwdaqqqaq", MindPrograms.threshold("velocity"))
            registerMindAction("make_teleport_trigger", "qqqqqawweaqaawaaqa", MindPrograms.teleportTrigger)
            actions.register("invert_trigger") { ->
                ActionRegistryEntry(HexPattern.fromAngleString("aawddeeqqqqqaw", HexDir.NORTH_EAST), MindPrograms.invertTrigger)
            }
            actions.register("reenable_minds") { ->
                ActionRegistryEntry(HexPattern.fromAngleString("qaqqaeawaeaeqqqeqqwwqqeqqq", HexDir.NORTH_EAST), MindPrograms.reenable)
            }
            actions.register("villager_sleep") { ->
                ActionRegistryEntry(HexPattern.fromAngleString("qqwqqwqqqqq", HexDir.SOUTH_WEST), VillagerExhaustion)
            }
            iotas.register("trigger") { -> TriggerIota.TYPE }
            items.registerItem("flay_bed") { props -> BlockItem(BED.get(), props.stacksTo(1)) }
            iotas.register("mind_reference") { -> MindReferenceIota.TYPE }
            actions.register("get_minds") { ->
                ActionRegistryEntry(HexPattern.fromAngleString("qaqqaeawaea", HexDir.NORTH_EAST), object : ConstMediaAction {
                    override val argc = 0
                    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
                        val owner = env.castingEntity as? ServerPlayer ?: return listOf(NullIota())
                        return listOf(ListIota(MindLedger.get(env.world).names(owner.uuid)
                            .map { MindReferenceIota(it, owner.uuid) }))
                    }
                })
            }
        }

        private fun registerMindAction(name: String, signature: String, action: Action) {
            actions.register(name) { -> ActionRegistryEntry(HexPattern.fromAngleString(signature, HexDir.SOUTH_EAST), action) }
        }

        private class MediaDiscount : MobEffect(MobEffectCategory.BENEFICIAL, 0x64fbff) {
            init {
                addAttributeModifier(HexAttributes.MEDIA_CONSUMPTION_MODIFIER, id("media_discount"),
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) { (if (config.isLoaded) discount.get() else 0.75) - 1.0 }
            }
        }
    }
}
