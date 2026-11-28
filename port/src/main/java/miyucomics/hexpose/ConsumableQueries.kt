package miyucomics.hexpose

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import miyucomics.hexpose.iotas.StatusEffectIota
import net.minecraft.core.component.DataComponents
import net.minecraft.tags.ItemTags
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.projectile.ShulkerBullet
import net.minecraft.world.entity.projectile.arrow.Arrow
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.PotionContents
import net.minecraft.world.item.component.Consumable
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect
import ram.talia.moreiotas.api.casting.iota.ItemStackIota

internal object ConsumableQueries {
    fun defaultStack(args: List<Iota>, env: CastingEnvironment) = ItemQueries.type(args[0], env, 0).defaultInstance

    fun food(stack: ItemStack, input: Iota) =
        stack.get(DataComponents.FOOD) ?: throw MishapInvalidIota.of(input, 0, "food_item")

    fun saturation(args: List<Iota>, env: CastingEnvironment): Iota {
        val food = food(defaultStack(args, env), args[0])
        // The old action returned a multiplier. The native component stores the awarded saturation points.
        val value = if (food.nutrition() == 0) 0.0 else (food.saturation() / (2f * food.nutrition())).toDouble()
        return DoubleIota(value)
    }

    fun meat(args: List<Iota>, env: CastingEnvironment): Iota {
        val stack = defaultStack(args, env)
        food(stack, args[0])
        return BooleanIota(stack.`is`(ItemTags.WOLF_FOOD))
    }

    fun snack(args: List<Iota>, env: CastingEnvironment): Iota {
        val stack = defaultStack(args, env)
        food(stack, args[0])
        return BooleanIota((stack.get(DataComponents.CONSUMABLE)?.consumeSeconds() ?: Consumable.DEFAULT_CONSUME_SECONDS)
            < Consumable.DEFAULT_CONSUME_SECONDS)
    }

    private fun potionEffects(stack: ItemStack) = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).allEffects

    private fun typed(effects: Iterable<MobEffectInstance>) =
        effects.mapNotNull { it.effect.unwrapKey().orElse(null) }.map(::StatusEffectIota)

    private fun stackEffects(stack: ItemStack, input: Iota): ListIota {
        if (!stack.has(DataComponents.FOOD) && stack.item !in listOf(Items.POTION, Items.SPLASH_POTION,
                Items.LINGERING_POTION, Items.TIPPED_ARROW)) {
            throw MishapInvalidIota.of(input, 0, "potion_holding")
        }
        val foodEffects = stack.get(DataComponents.CONSUMABLE)?.onConsumeEffects()
            ?.filterIsInstance<ApplyStatusEffectsConsumeEffect>()?.flatMap { it.effects() }.orEmpty()
        return ListIota(typed(potionEffects(stack) + foodEffects).distinct())
    }

    fun effects(args: List<Iota>, env: CastingEnvironment): List<Iota> = when (val arg = args[0]) {
        is ItemStackIota -> listOf(stackEffects(arg.itemStack, arg))
        is EntityIota -> when (val entity = EntityQueries.entity(args, env)) {
            is ItemEntity -> listOf(stackEffects(entity.item, arg))
            is Arrow -> listOf(ListIota(typed(potionEffects(entity.pickupItemStackOrigin))))
            is AbstractThrownPotion -> listOf(ListIota(typed(potionEffects(entity.item))))
            is ShulkerBullet -> listOf(StatusEffectIota(MobEffects.LEVITATION.unwrapKey().orElseThrow()))
            is WitherSkull -> listOf(StatusEffectIota(MobEffects.WITHER.unwrapKey().orElseThrow()))
            else -> emptyList()
        }
        else -> throw MishapInvalidIota.of(arg, 0, "potion_holding")
    }
}
