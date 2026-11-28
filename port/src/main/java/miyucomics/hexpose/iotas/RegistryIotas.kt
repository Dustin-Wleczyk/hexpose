package miyucomics.hexpose.iotas

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.tags.TagKey
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.Registries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.biome.Biome

private fun <T : Iota> keyType(construct: (Identifier) -> T, identify: (T) -> Identifier): IotaType<T> {
    return object : IotaType<T>() {
        override fun codec(): MapCodec<T> = Identifier.CODEC.fieldOf("id").xmap(construct, identify)
        override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, T> =
            Identifier.STREAM_CODEC.map(construct, identify).cast()
        override fun color() = 0xffdb3f30.toInt()
    }
}

private fun Identifier.display(style: ChatFormatting) = Component.literal(
    path.split('_').joinToString(" ") { it.replaceFirstChar(Char::titlecase) }
).withStyle(style)

class BiomeIota(val biome: ResourceKey<Biome>) : Iota({ TYPE }) {
    override fun display() = biome.identifier().display(ChatFormatting.GREEN)
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is BiomeIota && biome == that.biome
    override fun hashCode() = biome.hashCode()

    companion object {
        @JvmField val TYPE = keyType({ BiomeIota(ResourceKey.create(Registries.BIOME, it)) }, { it.biome.identifier() })
    }
}

class DimensionIota(val dimension: Identifier) : Iota({ TYPE }) {
    override fun display() = dimension.display(ChatFormatting.LIGHT_PURPLE)
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is DimensionIota && dimension == that.dimension
    override fun hashCode() = dimension.hashCode()

    companion object {
        @JvmField val TYPE = keyType(::DimensionIota, DimensionIota::dimension)
    }
}


class EnchantmentIota(val enchantment: ResourceKey<Enchantment>) : Iota({ TYPE }) {
    override fun display() = Component.translatable(enchantment.identifier().toLanguageKey("enchantment"))
        .withStyle(ChatFormatting.BLUE)
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is EnchantmentIota && enchantment == that.enchantment
    override fun hashCode() = enchantment.hashCode()

    companion object {
        @JvmField
        val TYPE = keyType({ EnchantmentIota(ResourceKey.create(Registries.ENCHANTMENT, it)) }, { it.enchantment.identifier() })
    }
}

class StatusEffectIota(val effect: ResourceKey<MobEffect>) : Iota({ TYPE }) {
    override fun display() = (BuiltInRegistries.MOB_EFFECT.get(effect)
        .map { it.value().displayName.copy() }
        .orElseGet { Component.literal(effect.identifier().toString()) }).withStyle(ChatFormatting.RED)
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is StatusEffectIota && effect == that.effect
    override fun hashCode() = effect.hashCode()

    companion object {
        @JvmField
        val TYPE = keyType({ StatusEffectIota(ResourceKey.create(Registries.MOB_EFFECT, it)) }, { it.effect.identifier() })
    }
}

class TagIota(val tag: TagKey<*>) : Iota({ TYPE }) {
    override fun display() = tag.location().display(ChatFormatting.GOLD)
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is TagIota && tag == that.tag
    override fun hashCode() = tag.hashCode()

    companion object {
        private fun create(registry: Identifier, tag: Identifier) =
            TagIota(TagKey.create(ResourceKey.createRegistryKey<Any>(registry), tag))

        @JvmField
        val TYPE = object : IotaType<TagIota>() {
            override fun codec(): MapCodec<TagIota> = RecordCodecBuilder.mapCodec { builder ->
                builder.group(
                    Identifier.CODEC.fieldOf("registry").forGetter<TagIota> { it.tag.registry().identifier() },
                    Identifier.CODEC.fieldOf("tag").forGetter<TagIota> { it.tag.location() }
                ).apply(builder, ::create)
            }
            override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, TagIota> = StreamCodec.composite(
                Identifier.STREAM_CODEC, { it.tag.registry().identifier() },
                Identifier.STREAM_CODEC, { it.tag.location() },
                ::create)
            override fun color() = 0xffdb3f30.toInt()
        }
    }
}
