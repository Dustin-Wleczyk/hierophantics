package robotgiggle.hierophantics

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import com.mojang.serialization.codecs.RecordCodecBuilder
import com.mojang.serialization.Codec
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

class MindReferenceIota(val name: String, val host: UUID) : Iota({ TYPE }) {
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is MindReferenceIota && name == that.name && host == that.host
    override fun hashCode() = 31 * name.hashCode() + host.hashCode()
    override fun display(): Component = Component.translatable("hierophantics.tooltip.mind_reference", name).withColor(0x55ffff)

    companion object {
        @JvmField val TYPE: IotaType<MindReferenceIota> = object : IotaType<MindReferenceIota>() {
            override fun color() = 0x55ffff
            override fun codec() = RecordCodecBuilder.mapCodec<MindReferenceIota> { builder ->
                builder.group(Codec.STRING.fieldOf("name").forGetter(MindReferenceIota::name),
                    UUIDUtil.CODEC.fieldOf("hostUUID").forGetter(MindReferenceIota::host)).apply(builder, ::MindReferenceIota)
            }
            override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, MindReferenceIota> = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, MindReferenceIota::name, UUIDUtil.STREAM_CODEC, MindReferenceIota::host,
                ::MindReferenceIota)
        }
    }
}
