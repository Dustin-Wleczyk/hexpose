package miyucomics.hexpose.iotas

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNotEnoughArgs
import net.minecraft.ChatFormatting
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.contents.PlainTextContents
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.network.codec.StreamCodec

class DisplayIota(text: Component) : Iota({ TYPE }) {
    val text: Component = sanitize(text)
    override fun display(): Component {
        val defaultStyle = Style.EMPTY.withColor(ChatFormatting.WHITE).withBold(false).withItalic(false)
            .withUnderlined(false).withStrikethrough(false).withObfuscated(false)
        return text.copy().withStyle(text.style.applyTo(defaultStyle))
    }
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is DisplayIota && text == that.text
    override fun hashCode() = text.hashCode()

    fun getWithNewChildren(children: List<Component>): Component =
        text.plainCopy().withStyle(text.style).also { root -> children.forEach(root::append) }

    companion object {
        private fun sanitize(source: Component): Component {
            val value = when (val contents = source.contents) {
                is PlainTextContents -> contents.text()
                is TranslatableContents -> Component.translatable(contents.key, *contents.args.map {
                    if (it is Component) sanitize(it).string else it
                }.toTypedArray()).string
                else -> "arimfexendrapuse"
            }
            val clean = Component.literal(value)
                .withStyle(source.style.withClickEvent(null).withHoverEvent(null).withInsertion(null))
            for (child in source.siblings) clean.append(sanitize(child))
            return clean
        }

        fun createSanitized(text: Component) = DisplayIota(text)

        @JvmField val TYPE = object : IotaType<DisplayIota>() {
            override fun color() = 0xffdb3f30.toInt()
            override fun codec() = ComponentSerialization.CODEC.fieldOf("component").xmap(::DisplayIota, DisplayIota::text)
            override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, DisplayIota> =
                ComponentSerialization.STREAM_CODEC.map(::DisplayIota, DisplayIota::text)
        }
    }
}

val Component.asActionResult get() = listOf(DisplayIota.createSanitized(this))

fun List<Iota>.getDisplay(idx: Int, argc: Int = 0): Component {
    val value = getOrElse(idx) { throw MishapNotEnoughArgs(idx + 1, size) }
    return (value as? DisplayIota)?.text
        ?: throw MishapInvalidIota.ofType(value, if (argc == 0) idx else argc - (idx + 1), "display")
}
