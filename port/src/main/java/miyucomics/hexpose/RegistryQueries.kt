package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getLivingEntityButNotArmorStand
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import miyucomics.hexpose.iotas.EnchantmentIota
import miyucomics.hexpose.iotas.StatusEffectIota
import miyucomics.hexpose.iotas.TagIota
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.ItemEnchantments
import ram.talia.moreiotas.api.casting.iota.EntityTypeIota
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import ram.talia.moreiotas.api.getItemStack

internal object RegistryQueries {
    fun enchants(args: List<Iota>, env: CastingEnvironment): Iota {
        val stack = args.getItemStack(0, 1)
        val entries = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet() +
            stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()
        return ListIota(entries.mapNotNull { it.unwrapKey().orElse(null) }.map(::EnchantmentIota))
    }

    fun enchantStrength(args: List<Iota>, env: CastingEnvironment): Iota {
        val stack = args.getItemStack(0, 2)
        val enchant = args[1] as? EnchantmentIota ?: throw MishapInvalidIota.ofType(args[1], 0, "enchantment")
        val holder = env.world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchant.enchantment)
        return DoubleIota(holder.map { EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(it) }.orElse(0).toDouble())
    }

    private fun enchantment(value: Iota, env: CastingEnvironment, depth: Int): Holder<Enchantment>? {
        val key = (value as? EnchantmentIota)?.enchantment ?: throw MishapInvalidIota.ofType(value, depth, "enchantment")
        return env.world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).orElse(null)
    }

    fun enchantmentData(args: List<Iota>, env: CastingEnvironment, read: (Holder<Enchantment>) -> Iota): Iota =
        enchantment(args[0], env, 0)?.let(read) ?: NullIota()

    fun enchantmentCompatibility(args: List<Iota>, env: CastingEnvironment): Iota {
        val target = enchantment(args[1], env, 0) ?: return NullIota()
        val compatible = when (val operand = args[0]) {
            is ItemStackIota -> {
                val stack = operand.itemStack
                target.value().canEnchant(stack) &&
                    EnchantmentHelper.isEnchantmentCompatible(EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet(), target)
            }
            is EnchantmentIota -> enchantment(operand, env, 1)?.let { Enchantment.areCompatible(it, target) }
                ?: return NullIota()
            else -> throw MishapInvalidIota.of(operand, 1, "enchantment_or_item")
        }
        return BooleanIota(compatible)
    }

    fun effects(args: List<Iota>, env: CastingEnvironment): Iota {
        val entity = args.getLivingEntityButNotArmorStand(env.world, 0, 1)
        env.assertEntityInRange(entity)
        return ListIota(entity.activeEffects.mapNotNull { it.effect.unwrapKey().orElse(null) }.map(::StatusEffectIota))
    }

    private fun effectKey(arg: Iota): StatusEffectIota =
        arg as? StatusEffectIota ?: throw MishapInvalidIota.ofType(arg, 0, "status_effect")

    fun effectCategory(args: List<Iota>, env: CastingEnvironment): Iota {
        val effect = BuiltInRegistries.MOB_EFFECT.get(effectKey(args[0]).effect).orElse(null) ?: return NullIota()
        return DoubleIota(when (effect.value().category) {
            MobEffectCategory.BENEFICIAL -> 1.0
            MobEffectCategory.NEUTRAL -> 0.0
            MobEffectCategory.HARMFUL -> -1.0
        })
    }

    fun effectDetail(args: List<Iota>, env: CastingEnvironment, duration: Boolean): Iota {
        val entity = args.getLivingEntityButNotArmorStand(env.world, 0, 2)
        env.assertEntityInRange(entity)
        val effect = BuiltInRegistries.MOB_EFFECT.get(effectKey(args[1]).effect).orElse(null) ?: return NullIota()
        val instance = entity.getEffect(effect) ?: return NullIota()
        return DoubleIota((if (duration) instance.duration else instance.amplifier).toDouble())
    }

    private fun entity(arg: EntityIota, env: CastingEnvironment) = arg.getEntity(env.world)?.also(env::assertEntityInRange)

    private fun tags(holder: Holder<*>) = ListIota(holder.tags().map<Iota>(::TagIota).toList())

    fun blockTags(args: List<Iota>, env: CastingEnvironment): Iota =
        tags(BuiltInRegistries.BLOCK.wrapAsHolder(BlockQueries.type(args[0], env)))

    fun itemTags(args: List<Iota>, env: CastingEnvironment): Iota =
        tags(BuiltInRegistries.ITEM.wrapAsHolder(ItemQueries.type(args[0], env, 0)))

    fun entityTags(args: List<Iota>, env: CastingEnvironment): Iota {
        val value = args[0]
        val type = when (value) {
            is EntityTypeIota -> value.entityType
            is EntityIota -> entity(value, env)?.type
            else -> null
        } ?: throw MishapInvalidIota.ofType(value, 0, "entitytype_coerceable")
        return tags(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type))
    }
}
