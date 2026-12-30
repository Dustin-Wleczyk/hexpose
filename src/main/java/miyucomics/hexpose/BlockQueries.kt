package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.BlockItem
import net.minecraft.world.level.block.state.properties.BlockStateProperties as Props
import net.minecraft.world.phys.Vec3
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota
import ram.talia.moreiotas.api.casting.iota.StringIota
import ram.talia.moreiotas.api.getString

internal object BlockQueries {
    private val rotations = listOf(Props.FACING, Props.HORIZONTAL_FACING, Props.VERTICAL_DIRECTION,
        Props.AXIS, Props.HORIZONTAL_AXIS, Props.FACING_HOPPER)

    private val progressDivisors = listOf(
        Props.AGE_1 to 1.0, Props.AGE_2 to 2.0, Props.AGE_3 to 3.0, Props.AGE_4 to 4.0,
        Props.AGE_5 to 5.0, Props.AGE_7 to 7.0, Props.AGE_15 to 15.0, Props.LEVEL_CAULDRON to 3.0,
        Props.LEVEL_COMPOSTER to 8.0, Props.LEVEL_HONEY to 15.0, Props.BITES to 6.0
    )

    fun state(args: List<Iota>, env: CastingEnvironment) =
        args.getBlockPos(0, args.size).also(env::assertPosInRange).let(env.world::getBlockState)

    fun type(value: Iota, env: CastingEnvironment) = when (value) {
        is Vec3Iota -> {
            env.assertVecInRange(value.vec3)
            env.world.getBlockState(BlockPos.containing(value.vec3)).block
        }
        is ItemTypeIota -> value.block
        else -> (ItemQueries.stack(value, env)?.item as? BlockItem)?.block
    } ?: throw MishapInvalidIota.ofType(value, 0, "blocktype_coerceable")

    fun rotation(args: List<Iota>, env: CastingEnvironment): Iota {
        val state = state(args, env)
        return when (val value = rotations.firstOrNull(state::hasProperty)?.let { state.getValue(it) }) {
            is Direction -> Vec3Iota(value.unitVec3)
            is Direction.Axis -> Vec3Iota(Direction.fromAxisAndDirection(value, Direction.AxisDirection.POSITIVE).unitVec3)
            else -> NullIota()
        }
    }

    fun cropProgress(args: List<Iota>, env: CastingEnvironment): Iota {
        val state = state(args, env)
        for ((property, divisor) in progressDivisors) {
            if (state.hasProperty(property)) return DoubleIota(state.getValue(property) / divisor)
        }
        return NullIota()
    }

    fun properties(args: List<Iota>, env: CastingEnvironment): Iota =
        ListIota(state(args, env).properties.map { StringIota.makeUnchecked(it.name) })

    fun property(args: List<Iota>, env: CastingEnvironment): Iota {
        val state = state(args, env)
        val name = args.getString(1, 2)
        val property = state.block.stateDefinition.getProperty(name) ?: return NullIota()
        return when (val value = state.getValue(property)) {
            is Boolean -> BooleanIota(value)
            is Direction -> Vec3Iota(value.unitVec3)
            is Enum<*> -> StringIota.makeUnchecked(value.toString())
            is Int -> DoubleIota(value.toDouble())
            else -> GarbageIota()
        }
    }

    fun mapColor(args: List<Iota>, env: CastingEnvironment): Iota {
        val color = type(args[0], env).defaultMapColor().col
        return Vec3Iota(Vec3((color shr 16 and 255) / 255.0, (color shr 8 and 255) / 255.0, (color and 255) / 255.0))
    }
}
