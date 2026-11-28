package robotgiggle.hierophantics

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import java.util.Optional

data class MindTrigger(val kind: String, val threshold: Double, val damageType: String, val inverted: Boolean) {
    val upward: Boolean
        get() = if (kind == "velocity" || kind == "fall") !inverted else inverted

    fun crosses(current: Double, previous: Double): Boolean {
        return if (upward) current > threshold && previous <= threshold
            else current < threshold && previous >= threshold
    }

    companion object {
        val DAMAGE = MindTrigger("damage", -1.0, "", false)
        val ATTACK = MindTrigger("attack", -1.0, "", false)
        val BREAK = MindTrigger("break", -1.0, "", false)
        val DROP = MindTrigger("drop", -1.0, "", false)
        val JUMP = MindTrigger("jump", -1.0, "", false)
        val TELEPORT = MindTrigger("teleport", -1.0, "", false)
        fun typedDamage(type: String) = MindTrigger("damage_typed", -1.0, type, false)
        val CODEC: Codec<MindTrigger> = RecordCodecBuilder.create { builder ->
            builder.group(Codec.STRING.fieldOf("trigger").forGetter(MindTrigger::kind),
                Codec.DOUBLE.fieldOf("threshold").forGetter(MindTrigger::threshold),
                Codec.STRING.fieldOf("dmgType").forGetter(MindTrigger::damageType),
                Codec.BOOL.fieldOf("inverted").forGetter(MindTrigger::inverted)).apply(builder, ::MindTrigger)
        }
    }
}

class TriggerIota(val trigger: MindTrigger) : Iota({ TYPE }) {
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is TriggerIota && trigger == that.trigger
    override fun hashCode() = trigger.hashCode()
    override fun display(): Component {
        val key = "hierophantics.tooltip.trigger_type." + trigger.kind
        val detail = if (trigger.threshold >= 0) {
            Component.translatable(key, if (trigger.upward) ">" else "<", trigger.threshold.toString())
        } else Component.translatable(key, trigger.damageType)
        return Component.translatable("hierophantics.tooltip.trigger", detail).withColor(0xffff55)
    }

    companion object {
        @JvmField val TYPE: IotaType<TriggerIota> = object : IotaType<TriggerIota>() {
            override fun color() = 0xffff55
            override fun codec() = MindTrigger.CODEC.xmap(::TriggerIota, TriggerIota::trigger).fieldOf("value")
            override fun streamCodec() = ByteBufCodecs.fromCodecWithRegistries(codec().codec())
        }
    }
}

internal data class MindProgram(val hex: Optional<ListIota>, val trigger: Optional<MindTrigger>, val muted: Boolean) {
    companion object {
        val EMPTY = MindProgram(Optional.empty(), Optional.empty(), false)
        private val hexCodec = IotaType.TYPED_CODEC.validate { iota ->
            if (iota is ListIota) com.mojang.serialization.DataResult.success(iota)
            else com.mojang.serialization.DataResult.error { "Mind program must contain a list" }
        }.xmap({ it as ListIota }, { it })
        val CODEC: Codec<MindProgram> = RecordCodecBuilder.create { builder ->
            builder.group(hexCodec.optionalFieldOf("hex").forGetter(MindProgram::hex),
                MindTrigger.CODEC.optionalFieldOf("trigger").forGetter(MindProgram::trigger),
                Codec.BOOL.optionalFieldOf("muted", false).forGetter(MindProgram::muted))
                .apply(builder, ::MindProgram)
        }
    }
}
