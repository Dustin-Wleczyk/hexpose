package miyucomics.hexpose.iotas

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNotEnoughArgs
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Block
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota

class BlockTypeSubiota(val internalBlock: Block) : ItemTypeIota(internalBlock)
class ItemTypeSubiota(val internalItem: Item) : ItemTypeIota(internalItem)

val Block.asActionResult get() = listOf(BlockTypeSubiota(this))
val Item.asActionResult get() = listOf(ItemTypeSubiota(this))

fun List<Iota>.getBlockType(idx: Int, argc: Int = 0): Block {
    val value = getOrElse(idx) { throw MishapNotEnoughArgs(idx + 1, size) }
    val block = when (value) {
        is BlockTypeSubiota -> value.internalBlock
        is ItemTypeSubiota -> (value.internalItem as? BlockItem)?.block
        is ItemTypeIota -> value.block
        else -> null
    }
    return block ?: throw MishapInvalidIota.ofType(value, if (argc == 0) idx else argc - (idx + 1), "block_type")
}

fun List<Iota>.getItemType(idx: Int, argc: Int = 0): Item {
    val value = getOrElse(idx) { throw MishapNotEnoughArgs(idx + 1, size) }
    val item = when (value) {
        is ItemTypeSubiota -> value.internalItem
        is ItemTypeIota -> value.item.takeUnless { it == Items.AIR }
        else -> null
    }
    return item ?: throw MishapInvalidIota.ofType(value, if (argc == 0) idx else argc - (idx + 1), "item_type")
}
