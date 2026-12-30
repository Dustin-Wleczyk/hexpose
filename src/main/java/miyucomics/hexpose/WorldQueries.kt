package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.levelgen.WorldgenRandom

internal object WorldQueries {
    private fun pos(args: List<Iota>, env: CastingEnvironment) =
        args.getBlockPos(0, 1).also(env::assertPosInRange)

    fun ambit(args: List<Iota>, env: CastingEnvironment): Iota = BooleanIota(when (val value = args[0]) {
        is EntityIota -> value.getEntity(env.world)?.let(env::isEntityInRange) ?: false
        is Vec3Iota -> env.isVecInRange(value.vec3) && env.isVecInWorld(value.vec3)
        else -> throw MishapInvalidIota.of(value, 0, "entity_or_vector")
    })

    fun weather(env: CastingEnvironment): Iota = DoubleIota(when {
        env.world.isThundering -> 2.0
        env.world.isRaining -> 1.0
        else -> 0.0
    })

    fun light(args: List<Iota>, env: CastingEnvironment): Iota =
        DoubleIota(env.world.getMaxLocalRawBrightness(pos(args, env)).toDouble())

    fun power(args: List<Iota>, env: CastingEnvironment): Iota =
        DoubleIota(env.world.getBestNeighborSignal(pos(args, env)).toDouble())

    fun comparator(args: List<Iota>, env: CastingEnvironment): Iota {
        val pos = pos(args, env)
        val state = env.world.getBlockState(pos)
        if (!state.hasAnalogOutputSignal()) return NullIota()
        return DoubleIota(Direction.entries.maxOf { state.getAnalogOutputSignal(env.world, pos, it) }.toDouble())
    }

    fun moon(env: CastingEnvironment): Iota =
        DoubleIota(env.world.getMoonBrightness(BlockPos.containing(env.mishapSprayPos())).toDouble())

    fun slime(args: List<Iota>, env: CastingEnvironment): Iota {
        val chunk = ChunkPos.containing(pos(args, env))
        return BooleanIota(WorldgenRandom.seedSlimeChunk(chunk.x(), chunk.z(), env.world.seed, 987234911L).nextInt(10) == 0)
    }

    fun chunkStatus(args: List<Iota>, env: CastingEnvironment): Iota {
        val chunkPos = ChunkPos.containing(args.getBlockPos(0, 1))
        val chunk = env.world.chunkSource.getChunkNow(chunkPos.x(), chunkPos.z())
        return DoubleIota((chunk?.fullStatus?.ordinal ?: -1).toDouble())
    }
}
