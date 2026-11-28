package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.OperationResult
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNotEnoughArgs
import at.petrak.hexcasting.common.lib.hex.HexEvalSounds
import miyucomics.hexpose.iotas.DisplayIota
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.Vec3
import kotlin.math.roundToInt

internal object DisplayActions {
    fun disintegrate(display: Component): List<Iota> {
        val fragments = ArrayList<Iota>()
        fun visit(component: Component, inherited: Style) {
            val style = component.style.applyTo(inherited)
            for (char in component.plainCopy().string) {
                fragments.add(DisplayIota.createSanitized(Component.literal(char.toString()).setStyle(style)))
            }
            for (child in component.siblings) visit(child, style)
        }
        visit(display, Style.EMPTY)
        return fragments
    }

    fun flag(get: (Style) -> Boolean, set: (Style, Boolean?) -> Style): Action = edit(
        { text ->
            if (set(text.style, null) == text.style) NullIota() else BooleanIota(get(text.style))
        },
        { text, value ->
            val enabled = when (value) {
                is BooleanIota -> value.bool
                is NullIota -> null
                else -> throw MishapInvalidIota.of(value, 0, "boolean_or_null")
            }
            text.copy().setStyle(set(text.style, enabled))
        })

    val color: Action = edit(
        { text ->
            val rgb = text.style.color?.value
            if (rgb == null) NullIota() else Vec3Iota(Vec3((rgb shr 16 and 255) / 255.0,
                (rgb shr 8 and 255) / 255.0, (rgb and 255) / 255.0))
        },
        { text, value ->
            val color = when (value) {
                is Vec3Iota -> {
                    val rgb = value.vec3
                    fun channel(part: Double) = (part.coerceIn(0.0, 1.0) * 255).toInt()
                    TextColor.fromRgb((channel(rgb.x) shl 16) or (channel(rgb.y) shl 8) or channel(rgb.z))
                }
                is NullIota -> null
                else -> throw MishapInvalidIota.of(value, 0, "vector_or_null")
            }
            text.copy().setStyle(text.style.withColor(color))
        })

    private val fonts = listOf("default", "alt", "illageralt").map { FontDescription.Resource(Identifier.withDefaultNamespace(it)) }

    val font: Action = edit(
        { text -> fonts.indexOf(text.style.font).takeIf { it >= 0 }?.let { DoubleIota(it.toDouble()) } ?: NullIota() },
        { text, value ->
            val font = when (value) {
                is DoubleIota -> fonts.getOrNull(value.double.roundToInt())
                    ?: throw MishapInvalidIota.of(value, 0, "int.positive.less", fonts.size)
                is NullIota -> null
                else -> throw MishapInvalidIota.of(value, 0, "number_or_null")
            }
            text.copy().setStyle(text.style.withFont(font))
        })

    val children: Action = edit(
        { text -> ListIota(text.siblings.map<Component, Iota> { DisplayIota.createSanitized(it) }) },
        { text, value ->
            if (value !is ListIota || !value.list.all { it is DisplayIota }) {
                throw MishapInvalidIota.of(value, 0, "display_list")
            }
            DisplayIota(text).getWithNewChildren(value.list.map { (it as DisplayIota).text })
        })

    private fun edit(read: (Component) -> Iota, write: (Component, Iota) -> Component): Action = object : Action {
        override fun operate(env: CastingEnvironment, image: CastingImage, continuation: SpellContinuation): OperationResult {
            val stack = image.stack
            if (stack.isEmpty()) throw MishapNotEnoughArgs(1, 0)
            val top = stack.last()
            val result = if (top is DisplayIota) {
                stack.dropRight(1).appended(read(top.text))
            } else {
                if (stack.size == 1) throw MishapNotEnoughArgs(2, 1)
                val input = stack[stack.size - 2]
                val display = input as? DisplayIota ?: throw MishapInvalidIota.ofType(input, 1, "display")
                stack.dropRight(2).appended(DisplayIota.createSanitized(write(display.text, top)))
            }
            val updated = image.withUsedOp().copy(stack = result)
            return OperationResult(updated, emptyList(), continuation, HexEvalSounds.NORMAL_EXECUTE.get())
        }
    }
}
