package robotgiggle.hierophantics

import at.petrak.hexcasting.common.lib.HexBlocks
import com.google.common.collect.ImmutableSet
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.ai.memory.MemoryModuleType
import net.minecraft.world.entity.ai.village.poi.PoiType
import net.minecraft.world.entity.npc.villager.Villager
import net.minecraft.world.entity.npc.villager.VillagerData
import net.minecraft.world.entity.npc.villager.VillagerProfession
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.trading.MerchantOffer
import net.minecraft.world.level.block.BedBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.properties.BedPart
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

internal object VillagerFusion {
    private val blocks = DeferredRegister.createBlocks(Hierophantics.MOD_ID)
    private val items = DeferredRegister.createItems(Hierophantics.MOD_ID)
    private val poiTypes = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Hierophantics.MOD_ID)
    private val professions = DeferredRegister.create(Registries.VILLAGER_PROFESSION, Hierophantics.MOD_ID)
    private val quiltmindPoi = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Hierophantics.id("quiltmind"))
    private val workstation = blocks.registerBlock("edified_workstation", ::Block,
        Supplier { BlockBehaviour.Properties.ofFullCopy(HexBlocks.EDIFIED_PLANKS.get()) })
    private val quiltmind = professions.register("quiltmind", Supplier {
        VillagerProfession(Component.translatable("entity.minecraft.villager.hierophantics.quiltmind"),
            { it.`is`(quiltmindPoi) }, { it.`is`(quiltmindPoi) }, ImmutableSet.of(), ImmutableSet.of(),
            SoundEvents.ENCHANTMENT_TABLE_USE, Int2ObjectMaps.emptyMap())
    })

    init {
        items.registerSimpleBlockItem(workstation)
        poiTypes.register("quiltmind", Supplier { PoiType(workstation.get().stateDefinition.possibleStates.toSet(), 1, 1) })
        poiTypes.register("flay_bed", Supplier {
            PoiType(Hierophantics.BED.get().stateDefinition.possibleStates
                .filter { it.getValue(BedBlock.PART) == BedPart.HEAD }.toSet(), 1, 1)
        })
    }

    fun register(bus: IEventBus) {
        blocks.register(bus)
        items.register(bus)
        poiTypes.register(bus)
        professions.register(bus)
    }

    fun merge(world: ServerLevel, recipient: Villager, donor: Villager) {
        val data = recipient.villagerData
        val profession = data.profession()
        val incoming = donor.villagerData.profession()
        val result = when {
            profession == incoming && profession.`is`(VillagerProfession.NONE) -> quiltmind
            profession == incoming || incoming.`is`(VillagerProfession.NONE) -> profession
            profession.`is`(VillagerProfession.NONE) -> incoming
            else -> quiltmind
        }
        val level = (data.level() + 1).coerceAtMost(5)
        val offers = recipient.offers
        for (newOffer in donor.offers) {
            val index = offers.indexOfFirst { oldOffer ->
                ItemStack.matches(oldOffer.baseCostA, newOffer.baseCostA)
                    && ItemStack.matches(oldOffer.costB, newOffer.costB)
                    && ItemStack.matches(oldOffer.result, newOffer.result)
            }
            if (index < 0) {
                offers.add(newOffer.copy())
            } else {
                val old = offers[index]
                val uses = (old.maxUses.toLong() + newOffer.maxUses).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                offers[index] = MerchantOffer(old.itemCostA, old.itemCostB, old.result.copy(), uses, old.xp,
                    old.priceMultiplier)
            }
        }
        if (profession != result) {
            recipient.releasePoi(MemoryModuleType.JOB_SITE)
            recipient.brain.eraseMemory(MemoryModuleType.JOB_SITE)
        }
        recipient.villagerData = data.withLevel(level).withProfession(result)
        recipient.setOffers(offers)
        recipient.villagerXp = VillagerData.getMinXpPerLevel(level)
        recipient.refreshBrain(world)
    }
}
