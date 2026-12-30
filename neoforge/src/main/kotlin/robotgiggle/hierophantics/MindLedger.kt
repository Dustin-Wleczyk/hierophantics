package robotgiggle.hierophantics

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import java.util.UUID

internal class MindLedger(initial: Map<String, UUID>, savedPrograms: Map<String, MindProgram> = emptyMap(),
                          savedDamageTypes: Map<UUID, String> = emptyMap(), disabledOwners: Set<UUID> = emptySet()) : SavedData() {
    private val owners = LinkedHashMap(initial)
    private val programs = HashMap(savedPrograms)
    private val lastDamageTypes = HashMap(savedDamageTypes)
    private val disabled = HashSet(disabledOwners)

    fun program(ref: MindReferenceIota): MindProgram? =
        if (owners[ref.name] == ref.host) programs[ref.name] ?: MindProgram.EMPTY else null

    fun setProgram(ref: MindReferenceIota, next: MindProgram) {
        if (owners[ref.name] != ref.host) return
        programs[ref.name] = next
        setDirty()
    }

    fun release(ref: MindReferenceIota) {
        if (!owners.remove(ref.name, ref.host)) return
        programs.remove(ref.name)
        setDirty()
    }

    fun names(owner: UUID) = owners.filterValues { it == owner }.keys
    fun nameUsed(name: String) = name in owners
    fun lastDamageType(owner: UUID): String? = lastDamageTypes[owner]
    fun isDisabled(owner: UUID) = owner in disabled

    fun setDisabled(owner: UUID, value: Boolean): Boolean {
        val changed = if (value) disabled.add(owner) else disabled.remove(owner)
        if (changed) setDirty()
        return changed
    }

    fun recordDamage(owner: UUID, type: String) {
        if (lastDamageTypes.put(owner, type) != type) setDirty()
    }

    fun embed(owner: UUID, name: String?) {
        val unique = if (name == null) MindNamer.generateRandomName(this) else MindNamer.processCustomName(this, name)
        owners[unique] = owner
        setDirty()
    }

    companion object {
        private val codec: Codec<MindLedger> = RecordCodecBuilder.create { builder ->
            builder.group(Codec.unboundedMap(Codec.STRING, UUIDUtil.CODEC).fieldOf("owners").forGetter(MindLedger::owners),
                Codec.unboundedMap(Codec.STRING, MindProgram.CODEC).optionalFieldOf("programs", emptyMap())
                    .forGetter(MindLedger::programs),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING).optionalFieldOf("lastDamageTypes", emptyMap())
                    .forGetter(MindLedger::lastDamageTypes),
                UUIDUtil.CODEC_SET.optionalFieldOf("disabled", emptySet()).forGetter(MindLedger::disabled))
                .apply(builder, ::MindLedger)
        }
        private val type = SavedDataType(Hierophantics.id("embedded_minds"), { MindLedger(emptyMap()) }, codec, null)
        fun get(level: ServerLevel) = level.server.overworld().dataStorage.computeIfAbsent(type)
    }
}
