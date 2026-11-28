package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import miyucomics.hexpose.iotas.DisplayIota
import miyucomics.hexpose.iotas.getDisplay
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.component.ItemLore

internal object ItemEdits {
    val name = edit(DataComponents.CUSTOM_NAME) { args -> args.getDisplay(1, 2) }

    val lore = edit(DataComponents.LORE) { args ->
        ItemLore(args.getList(1, 2).map {
            (it as? DisplayIota)?.text ?: throw MishapInvalidIota.of(args[1], 0, "text_list")
        })
    }

    private fun <T : Any> edit(type: DataComponentType<T>, value: (List<Iota>) -> T): SpellAction = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val item = args.getItemEntity(env.world, 0, argc)
            env.assertEntityInRange(item)
            val component = if (args[1] is NullIota) null else value(args)
            return SpellAction.Result(Edit(item, type, component), 0, listOf(ParticleSpray.cloud(item.position(), 1.0)))
        }
    }

    private data class Edit<T : Any>(val item: ItemEntity, val type: DataComponentType<T>, val component: T?) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val stack = item.item.copy()
            stack.set(type, component)
            item.item = stack
        }
    }
}
