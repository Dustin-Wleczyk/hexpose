package miyucomics.hexpose

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.addldata.ADMediaHolder
import at.petrak.hexcasting.api.casting.circles.BlockEntityAbstractImpetus
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.animal.allay.Allay
import net.minecraft.world.entity.item.ItemEntity
import ram.talia.moreiotas.api.casting.iota.ItemStackIota

internal object MediaQueries {
    private const val IMPETUS_CAPACITY = 9_000_000_000_000_000_000L

    private fun holderMedia(holder: ADMediaHolder?, maximum: Boolean): Long? =
        holder?.let { if (maximum) it.maxMedia else it.withdrawMedia(-1, true) }

    fun read(args: List<Iota>, env: CastingEnvironment, maximum: Boolean): Iota {
        val media = when (val input = args[0]) {
            is EntityIota -> when (val entity = EntityQueries.entity(args, env)) {
                is ADMediaHolder -> holderMedia(entity, maximum)
                is ItemEntity -> holderMedia(HexAPI.instance().findMediaHolder(entity.item), maximum)
                is Allay -> if (maximum) null else 100L * MediaConstants.DUST_UNIT
                is ServerPlayer -> if (maximum) null else Long.MAX_VALUE -
                    StaffCastEnv(entity, InteractionHand.MAIN_HAND).extractMedia(Long.MAX_VALUE, true)
                else -> null
            }
            is Vec3Iota -> {
                val pos = args.getBlockPos(0, 1).also(env::assertPosInRange)
                val blockHolder = env.world.getBlockState(pos).block as? ADMediaHolder
                when (val blockEntity = env.world.getBlockEntity(pos)) {
                    is BlockEntityAbstractImpetus ->
                        holderMedia(blockHolder, maximum) ?: if (maximum) IMPETUS_CAPACITY else blockEntity.media
                    else -> holderMedia(blockHolder ?: blockEntity as? ADMediaHolder, maximum)
                }
            }
            is ItemStackIota -> holderMedia(HexAPI.instance().findMediaHolder(input.itemStack), maximum)
            else -> null
        } ?: return NullIota()
        return DoubleIota((media / MediaConstants.DUST_UNIT).toDouble())
    }
}
