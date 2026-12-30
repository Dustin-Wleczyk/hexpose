package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getPositiveInt
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.item.VariantItem
import miyucomics.hexpose.iotas.DisplayIota
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.Container
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.animal.equine.AbstractHorse
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.vehicle.ContainerEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.WrittenBookContent
import net.minecraft.world.level.block.entity.LecternBlockEntity
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota
import ram.talia.moreiotas.api.getItemStack

internal object ItemQueries {
    fun stack(value: Iota, env: CastingEnvironment) = when (value) {
        is ItemStackIota -> value.itemStack
        is EntityIota -> (value.getEntity(env.world) as? ItemEntity)?.also(env::assertEntityInRange)?.item
        else -> null
    }

    fun type(value: Iota, env: CastingEnvironment, depth: Int) =
        (if (value is ItemTypeIota) value.item else stack(value, env)?.item)
            ?: throw MishapInvalidIota.ofType(value, depth, "itemtype_coerceable")

    fun dropped(args: List<Iota>, env: CastingEnvironment): Iota {
        val item = args.getItemEntity(env.world, 0, 1)
        env.assertEntityInRange(item)
        return ItemStackIota.createFiltered(item.item)
    }

    fun held(args: List<Iota>, env: CastingEnvironment, hand: InteractionHand): Iota {
        val entity = args.getEntity(env.world, 0, 1)
        env.assertEntityInRange(entity)
        val living = entity as? LivingEntity ?: throw MishapInvalidIota.of(args[0], 0, "lenient_living")
        return ItemStackIota.createFiltered(living.getItemInHand(hand))
    }

    fun container(args: List<Iota>, env: CastingEnvironment): Iota {
        val pos = args.getBlockPos(0, 1)
        env.assertPosInRange(pos)
        return when (val inventory = env.world.getBlockEntity(pos)) {
            is LecternBlockEntity -> ItemStackIota.createFiltered(inventory.book)
            is Container -> contents(inventory)
            else -> NullIota()
        }
    }

    private fun contents(container: Container) =
        ListIota(List(container.containerSize) { ItemStackIota.createFiltered(container.getItem(it)) })

    private val armorSlots = listOf(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD)

    fun armor(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = args.getEntity(env.world, 0, 1)
        env.assertEntityInRange(entity)
        if (entity !is LivingEntity) return ListIota(emptyList<Iota>())
        return ListIota(armorSlots.map { ItemStackIota.createFiltered(entity.getItemBySlot(it)) })
    }

    fun enderChest(env: CastingEnvironment): Iota {
        val player = env.castingEntity as? Player ?: throw MishapBadCaster()
        return contents(player.enderChestInventory)
    }

    fun inventory(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = args.getEntity(env.world, 0, 1)
        env.assertEntityInRange(entity)
        return when (entity) {
            is AbstractHorse -> contents(entity.inventory)
            is ItemFrame -> ItemStackIota.createFiltered(entity.item)
            is Player -> {
                if (env.castingEntity != entity) throw MishapOthersName(entity)
                ListIota(entity.inventory.nonEquipmentItems.map(ItemStackIota::createFiltered))
            }
            is ContainerEntity -> contents(entity)
            else -> NullIota()
        }
    }

    fun create(args: List<Iota>, env: CastingEnvironment): Iota {
        val item = type(args[0], env, 1)
        return ItemStackIota.createFiltered(ItemStack(item, args.getPositiveInt(1, 2)))
    }

    fun variant(args: List<Iota>, maximum: Boolean): Iota {
        val stack = args.getItemStack(0, 1)
        val item = stack.item as? VariantItem ?: return NullIota()
        return DoubleIota((if (maximum) item.numVariants() else item.getVariant(stack)).toDouble())
    }

    fun readBook(args: List<Iota>): Iota {
        val book = args.getItemStack(0, 1)
        val pages = when (book.item) {
            Items.WRITABLE_BOOK ->
                book.get(DataComponents.WRITABLE_BOOK_CONTENT)?.pages()?.map { Component.literal(it.raw()) }
            Items.WRITTEN_BOOK ->
                book.get(DataComponents.WRITTEN_BOOK_CONTENT)?.pages()?.map { it.raw() }
            else -> null
        } ?: return NullIota()
        return ListIota(pages.map(DisplayIota::createSanitized))
    }

    fun bookSources(args: List<Iota>): List<Iota> {
        val book = args.getItemStack(0, 1)
        if (book.item != Items.WRITTEN_BOOK) return listOf(NullIota())
        val content = book.getOrDefault(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY)
        return listOf(DisplayIota.createSanitized(Component.literal(content.author())),
            DoubleIota(content.generation().toDouble()))
    }
}
