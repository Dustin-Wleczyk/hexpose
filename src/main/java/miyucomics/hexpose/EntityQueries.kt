package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getPlayer
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import miyucomics.hexpose.iotas.BiomeIota
import miyucomics.hexpose.mixin.VillagerTypeAccessor
import net.minecraft.core.Holder
import net.minecraft.core.registries.Registries
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.NeutralMob
import net.minecraft.world.entity.OwnableEntity
import net.minecraft.world.entity.Targeting
import net.minecraft.world.entity.animal.feline.Cat
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.decoration.painting.Painting
import net.minecraft.world.entity.monster.Creeper
import net.minecraft.world.entity.npc.villager.Villager
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.phys.Vec3
import ram.talia.moreiotas.api.casting.iota.EntityTypeIota
import ram.talia.moreiotas.api.casting.iota.StringIota

internal object EntityQueries {
    fun entity(args: List<Iota>, env: CastingEnvironment) =
        args.getEntity(env.world, 0, args.size).also(env::assertEntityInRange)

    fun living(args: List<Iota>, env: CastingEnvironment): LivingEntity {
        if (args[0] !is EntityIota) throw MishapInvalidIota.of(args[0], 0, "lenient_living")
        return entity(args, env) as? LivingEntity ?: throw MishapInvalidIota.of(args[0], 0, "lenient_living")
    }

    fun player(args: List<Iota>, env: CastingEnvironment) =
        args.getPlayer(env.world, 0, 1).also(env::assertEntityInRange)

    fun entityIota(entity: Entity?): Iota = entity?.let(::EntityIota) ?: NullIota()

    private fun visible(entity: Entity?, env: CastingEnvironment): Iota =
        entityIota(entity?.takeIf(env::isEntityInRange))

    fun shooter(args: List<Iota>, env: CastingEnvironment): Iota =
        visible((entity(args, env) as? Projectile)?.owner, env)

    fun width(args: List<Iota>, env: CastingEnvironment): Iota {
        val type = when (val value = args[0]) {
            is EntityIota -> value.getEntity(env.world)?.takeIf(env::isEntityInRange)?.type
            is EntityTypeIota -> value.entityType
            else -> null
        } ?: throw MishapInvalidIota.ofType(args[0], 0, "entitytype_coerceable")
        return DoubleIota(type.width.toDouble())
    }

    fun orientation(entity: Entity): Vec3 {
        val pitch = (90 - entity.xRot) * Mth.DEG_TO_RAD
        val yaw = -entity.yHeadRot * Mth.DEG_TO_RAD
        val projection = Mth.cos(pitch.toDouble())
        return Vec3((Mth.sin(yaw.toDouble()) * projection).toDouble(), Mth.sin(pitch.toDouble()).toDouble(),
            (Mth.cos(yaw.toDouble()) * projection).toDouble())
    }

    fun angryAt(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = entity(args, env)
        val target = when (entity) {
            is NeutralMob -> entity.target
            is Targeting -> entity.target
            else -> throw MishapBadEntity.of(entity, "targetting")
        }
        return visible(target, env)
    }

    fun angerTime(args: List<Iota>, env: CastingEnvironment): Iota {
        if (args[0] !is EntityIota) throw MishapInvalidIota.of(args[0], 0, "angerable")
        val angry = entity(args, env) as? NeutralMob ?: throw MishapInvalidIota.of(args[0], 0, "angerable")
        return DoubleIota((angry.persistentAngerEndTime - env.world.gameTime).coerceAtLeast(0).toDouble())
    }

    fun lastAttacker(args: List<Iota>, env: CastingEnvironment): Iota = visible(living(args, env).lastHurtByMob, env)

    fun petOwner(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = entity(args, env)
        val tameable = entity as? OwnableEntity ?: throw MishapBadEntity.of(entity, "tamable")
        return visible(tameable.owner, env)
    }

    fun variantPath(holder: Holder<*>): Iota =
        holder.unwrapKey().orElse(null)?.identifier()?.path?.let(StringIota::makeUnchecked) ?: NullIota()

    fun catVariant(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = entity(args, env)
        val cat = entity as? Cat ?: throw MishapBadEntity.of(entity, "cat")
        return variantPath(cat.variant)
    }

    fun creeperFuse(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = entity(args, env)
        val creeper = entity as? Creeper ?: throw MishapBadEntity.of(entity, "creeper")
        return DoubleIota(creeper.getSwelling(0f).toDouble())
    }

    fun paintingVariant(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = entity(args, env)
        val painting = entity as? Painting ?: throw MishapBadEntity.of(entity, "painting")
        return variantPath(painting.variant)
    }

    fun villager(args: List<Iota>, env: CastingEnvironment): net.minecraft.world.entity.npc.villager.VillagerData {
        val entity = entity(args, env)
        return (entity as? Villager)?.villagerData ?: throw MishapBadEntity.of(entity, "villager")
    }

    fun villagerForBiome(args: List<Iota>, env: CastingEnvironment): Iota {
        val key = (args[0] as? BiomeIota)?.biome ?: throw MishapInvalidIota.ofType(args[0], 0, "biome")
        val biome = env.world.registryAccess().lookupOrThrow(Registries.BIOME).get(key).orElse(null)
            ?: return NullIota()
        val type = biome.getData(NeoForgeDataMaps.VILLAGER_TYPES)?.type() ?: VillagerTypeAccessor.hexposeGetBiomeTypes()[key]
            ?: return NullIota()
        return StringIota.makeUnchecked(type.identifier().path.split('_').joinToString(" ") { it.replaceFirstChar(Char::titlecase) })
    }

    private fun frame(args: List<Iota>, env: CastingEnvironment): ItemFrame {
        val entity = entity(args, env)
        return entity as? ItemFrame ?: throw MishapBadEntity.of(entity, "item_frame")
    }

    fun frameRotation(args: List<Iota>, env: CastingEnvironment): Iota = DoubleIota(frame(args, env).rotation.toDouble())

    val rotateFrame: SpellAction = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result =
            SpellAction.Result(RotateFrame(frame(args, env), args.getPositiveIntUnder(1, 8, argc)), 0, emptyList())
    }

    private data class RotateFrame(val frame: ItemFrame, val rotation: Int) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            frame.rotation = rotation
        }
    }
}
