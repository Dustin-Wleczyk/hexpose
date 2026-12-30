package miyucomics.hexpose.iotas

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.common.lib.hex.HexIotaTypes
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.mojang.serialization.JsonOps
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack

object LegacyHexposeIotas {
    @JvmStatic
    fun readFocus(stack: ItemStack): Iota? {
        val envelope = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getCompound("data")?.orElse(null)
            ?: return null
        return decode(envelope, 0)?.takeUnless { IotaType.isTooLargeToSerialize(listOf(it)) }
    }

    private fun decode(envelope: CompoundTag, depth: Int): Iota? {
        if (depth >= HexIotaTypes.MAX_SERIALIZATION_DEPTH) return null
        val type = envelope.getString("hexcasting:type").orElse(null) ?: return null
        val payload = envelope.get("hexcasting:data") ?: return null
        return when (type) {
            "hexpose:biome" -> identifier(payload)?.let { BiomeIota(ResourceKey.create(Registries.BIOME, it)) }
            "hexpose:dimension" -> identifier(payload)?.let(::DimensionIota)
            "hexpose:enchantment" -> identifier(payload)?.let { EnchantmentIota(ResourceKey.create(Registries.ENCHANTMENT, it)) }
            "hexpose:status_effect" -> identifier(payload)?.let { StatusEffectIota(ResourceKey.create(Registries.MOB_EFFECT, it)) }
            "hexpose:tag" -> readTag(payload as? CompoundTag ?: return null)
            "hexpose:display" -> readDisplay(payload as? CompoundTag ?: return null)
            "hexcasting:list" -> readList(payload as? ListTag ?: return null, depth)
            else -> null
        }
    }

    private fun identifier(tag: Tag?) = (tag as? StringTag)?.value()?.let(Identifier::tryParse)

    private fun readTag(payload: CompoundTag): TagIota? {
        val registry = identifier(payload.get("registry")) ?: return null
        val location = identifier(payload.get("tag")) ?: return null
        return TagIota(TagKey.create(ResourceKey.createRegistryKey<Any>(registry), location))
    }

    private fun readDisplay(payload: CompoundTag): DisplayIota? {
        val text = payload.getString("text").orElse(null) ?: return null
        if (text.length > 32000) return null
        return try {
            ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text))
                .result().orElse(null)?.let(DisplayIota::createSanitized)
        } catch (_: JsonParseException) {
            null
        }
    }

    private fun readList(payload: ListTag, depth: Int): ListIota? {
        if (payload.isEmpty() || payload.size >= HexIotaTypes.MAX_SERIALIZATION_TOTAL) return null
        val results = payload.map { item -> decode(item as? CompoundTag ?: return null, depth + 1) ?: return null }
        return ListIota(results)
    }
}
