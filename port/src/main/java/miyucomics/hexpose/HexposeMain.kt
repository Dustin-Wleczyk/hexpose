package miyucomics.hexpose

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv
import at.petrak.hexcasting.api.casting.eval.env.PackagedItemCastEnv
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.common.casting.actions.environment.OpGetMedia
import miyucomics.hexpose.iotas.BiomeIota
import miyucomics.hexpose.iotas.DimensionIota
import miyucomics.hexpose.iotas.DisplayIota
import miyucomics.hexpose.iotas.EnchantmentIota
import miyucomics.hexpose.iotas.StatusEffectIota
import miyucomics.hexpose.iotas.TagIota
import miyucomics.hexpose.iotas.getDisplay
import net.minecraft.core.component.DataComponents
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.component.ItemLore
import ram.talia.moreiotas.api.getItemStack
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.EnchantmentTags
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.entity.monster.Monster
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.moreiotas.api.casting.iota.StringIota

@Mod(HexposeMain.ID)
class HexposeMain(bus: IEventBus) {
    init {
        val types = DeferredRegister.create(HexRegistries.IOTA_TYPE, ID)
        types.register("biome") { -> BiomeIota.TYPE }
        types.register("dimension") { -> DimensionIota.TYPE }
        types.register("display") { -> DisplayIota.TYPE }
        types.register("enchantment") { -> EnchantmentIota.TYPE }
        types.register("status_effect") { -> StatusEffectIota.TYPE }
        types.register("tag") { -> TagIota.TYPE }
        types.register(bus)

        val actions = DeferredRegister.create(HexRegistries.ACTION, ID)
        fun register(id: String, angles: String, dir: HexDir, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(HexPattern.fromAngleString(angles, dir), action) }
        }

        fun registerResults(id: String, angles: String, dir: HexDir, argc: Int,
                            apply: (List<Iota>, CastingEnvironment) -> List<Iota>) {
            val action = object : ConstMediaAction {
                override val argc = argc
                override fun execute(args: List<Iota>, env: CastingEnvironment) = apply(args, env)
            }
            register(id, angles, dir, action)
        }

        fun register(id: String, angles: String, dir: HexDir, argc: Int,
                     apply: (List<Iota>, CastingEnvironment) -> Iota) =
            registerResults(id, angles, dir, argc) { args, env -> listOf(apply(args, env)) }

        fun entity(id: String, angles: String, dir: HexDir, read: (Entity) -> Iota) =
            register(id, angles, dir, 1) { args, env -> read(EntityQueries.entity(args, env)) }

        fun living(id: String, angles: String, dir: HexDir, read: (LivingEntity) -> Iota) =
            register(id, angles, dir, 1) { args, env -> read(EntityQueries.living(args, env)) }

        fun player(id: String, angles: String, dir: HexDir, read: (ServerPlayer) -> Iota) =
            register(id, angles, dir, 1) { args, env -> read(EntityQueries.player(args, env)) }

        register("get_biome", "qwqwqawdqqaqqdwaqwqwq", HexDir.WEST, 1) { args, env ->
            val position = args.getBlockPos(0, 1)
            env.assertPosInRange(position)
            val key = env.world.getBiome(position).unwrapKey()
            if (key.isPresent) BiomeIota(key.get()) else NullIota()
        }
        register("get_dimension", "qwqwqwqwqwqqaedwaqd", HexDir.WEST, 0) { _, env ->
            DimensionIota(env.world.dimension().identifier())
        }
        register("create_display", "awaqeeeee", HexDir.SOUTH_WEST, 1) { args, _ ->
            DisplayIota.createSanitized(args[0].display())
        }
        register("parse_display", "dwdewqqqwqqaeq", HexDir.SOUTH_EAST, 1) { args, _ ->
            when (val value = args[0]) {
                is DisplayIota -> StringIota.makeUnchecked(value.text.string.toCharArray().joinToString())
                is StringIota -> DisplayIota.createSanitized(Component.literal(value.string))
                else -> throw MishapInvalidIota.of(value, 0, "display_or_string")
            }
        }
        register("compare_style", "dwdeqqqqqdda", HexDir.SOUTH_EAST, 2) { args, _ ->
            BooleanIota(args.getDisplay(0, 2).style == args.getDisplay(1, 2).style)
        }
        register("get_enchantments", "waqwwqawqwawaw", HexDir.WEST, 1, RegistryQueries::enchants)
        register("get_enchantment_strength", "wdewwedwewdwdw", HexDir.EAST, 2, RegistryQueries::enchantStrength)
        register("get_effects_entity", "wqqq", HexDir.SOUTH_WEST, 1, RegistryQueries::effects)
        register("get_effect_category", "wqqqaawd", HexDir.SOUTH_WEST, 1, RegistryQueries::effectCategory)
        register("get_effect_amplifier", "wqqqaqwa", HexDir.SOUTH_WEST, 2) { args, env ->
            RegistryQueries.effectDetail(args, env, duration = false)
        }
        register("get_effect_duration", "wqqqaqwdd", HexDir.SOUTH_WEST, 2) { args, env ->
            RegistryQueries.effectDetail(args, env, duration = true)
        }
        register("block_tags", "qaqqqqqwqqd", HexDir.EAST, 1, RegistryQueries::blockTags)
        register("entity_tags", "qaqqqqwqqd", HexDir.NORTH_EAST, 1, RegistryQueries::entityTags)
        register("item_tags", "aqawawqqqd", HexDir.EAST, 1, RegistryQueries::itemTags)
        register("disintegrate_display", "dwdeqqqqqdeee", HexDir.SOUTH_EAST, 1) { args, _ ->
            ListIota(DisplayActions.disintegrate(args.getDisplay(0, 1)))
        }
        register("display_children", "dwdeqqqqq", HexDir.SOUTH_EAST, DisplayActions.children)
        register("display_color", "awaqeeeeewded", HexDir.SOUTH_WEST, DisplayActions.color)
        register("display_bold", "awaqeeeeedd", HexDir.SOUTH_WEST,
            DisplayActions.flag(Style::isBold, Style::withBold))
        register("display_italics", "awaqeeeeede", HexDir.SOUTH_WEST,
            DisplayActions.flag(Style::isItalic, Style::withItalic))
        register("display_underline", "awaqeeeeedw", HexDir.SOUTH_WEST,
            DisplayActions.flag(Style::isUnderlined, Style::withUnderlined))
        register("display_strikethrough", "awaqeeeeedq", HexDir.SOUTH_WEST,
            DisplayActions.flag(Style::isStrikethrough, Style::withStrikethrough))
        register("display_obfuscated", "awaqeeeeeda", HexDir.SOUTH_WEST,
            DisplayActions.flag(Style::isObfuscated, Style::withObfuscated))
        register("display_font", "awaqeeeeedaqa", HexDir.SOUTH_WEST, DisplayActions.font)
        register("get_stack", "edeedq", HexDir.WEST, 1, ItemQueries::dropped)
        register("get_mainhand", "qaqqqq", HexDir.NORTH_EAST, 1) { args, env ->
            ItemQueries.held(args, env, InteractionHand.MAIN_HAND)
        }
        register("get_offhand", "edeeee", HexDir.NORTH_WEST, 1) { args, env ->
            ItemQueries.held(args, env, InteractionHand.OFF_HAND)
        }
        register("get_block_inventory", "qaqqqqqeaqq", HexDir.EAST, 1, ItemQueries::container)
        register("count_stack", "qaqqwqqqw", HexDir.EAST, 1) { args, _ ->
            DoubleIota(args.getItemStack(0, 1).count.toDouble())
        }
        register("count_max_stack", "edeeweeew", HexDir.WEST, 1) { args, env ->
            DoubleIota(ItemQueries.type(args[0], env, 0).defaultInstance.maxStackSize.toDouble())
        }
        register("damage_stack", "eeweeewdeq", HexDir.NORTH_EAST, 1) { args, _ ->
            DoubleIota(args.getItemStack(0, 1).damageValue.toDouble())
        }
        register("damage_max_stack", "qqwqqqwaqe", HexDir.NORTH_WEST, 1) { args, env ->
            DoubleIota(ItemQueries.type(args[0], env, 0).defaultInstance.maxDamage.toDouble())
        }
        register("item_name", "qwawqwaqea", HexDir.SOUTH_EAST, 1) { args, _ ->
            DisplayIota.createSanitized(args.getItemStack(0, 1).hoverName)
        }
        register("item_lore", "dwewdwedea", HexDir.NORTH_WEST, 1) { args, _ ->
            val lore = args.getItemStack(0, 1).getOrDefault(DataComponents.LORE, ItemLore.EMPTY)
            ListIota(lore.lines().map<Component, Iota>(DisplayIota::createSanitized))
        }
        register("item_rarity", "wqqed", HexDir.NORTH_EAST, 1) { args, _ ->
            DoubleIota(args.getItemStack(0, 1).rarity.ordinal.toDouble())
        }
        register("is_block_air", "edeeeee", HexDir.NORTH_EAST, 1) { args, env ->
            BooleanIota(BlockQueries.state(args, env).isAir)
        }
        register("is_block_replaceable", "eaqqqqqe", HexDir.NORTH_EAST, 1) { args, env ->
            BooleanIota(BlockQueries.state(args, env).canBeReplaced())
        }
        register("block_hardness", "qaqqqqqeeeeedq", HexDir.EAST, 1) { args, env ->
            DoubleIota(BlockQueries.type(args[0], env).defaultDestroyTime().toDouble())
        }
        register("block_blast_resistance", "qaqqqqqewaawaawa", HexDir.EAST, 1) { args, env ->
            DoubleIota(BlockQueries.type(args[0], env).explosionResistance.toDouble())
        }
        register("blockstate_rotation", "qaqqqqqwadeeed", HexDir.EAST, 1, BlockQueries::rotation)
        register("blockstate_crop", "qaqqqqqwaea", HexDir.EAST, 1, BlockQueries::cropProgress)
        register("get_blockstates", "qaqqqeqqqwqaww", HexDir.EAST, 1, BlockQueries::properties)
        register("query_blockstate", "qaqqqqqeawa", HexDir.EAST, 2, BlockQueries::property)
        register("block_slipperiness", "qaqqqqqdaqwqwqa", HexDir.EAST, 1) { args, env ->
            DoubleIota(BlockQueries.type(args[0], env).friction.toDouble())
        }
        register("block_map_color", "qwedewqqqqq", HexDir.EAST, 1, BlockQueries::mapColor)
        register("create_stack", "qaqqae", HexDir.EAST, 2, ItemQueries::create)
        register("item_variant", "dwaawaqwa", HexDir.WEST, 1) { args, _ -> ItemQueries.variant(args, false) }
        register("item_variant_max", "dwaawaqwawq", HexDir.WEST, 1) { args, _ -> ItemQueries.variant(args, true) }
        register("read_book", "awqqwaqd", HexDir.WEST, 1) { args, _ -> ItemQueries.readBook(args) }
        registerResults("book_sources", "eaedweew", HexDir.EAST, 1) { args, _ -> ItemQueries.bookSources(args) }
        register("set_item_name", "qwawqwaadwa", HexDir.SOUTH_EAST, ItemEdits.name)
        register("set_item_lore", "dwewdweedwa", HexDir.NORTH_WEST, ItemEdits.lore)
        register("get_armor", "qaqddqeeeeqd", HexDir.NORTH_EAST, 1, ItemQueries::armor)
        register("get_ender_chest", "qaqdqaqdeeewedw", HexDir.NORTH_EAST, 0) { _, env -> ItemQueries.enderChest(env) }
        register("get_inventory", "edeeeeeqdee", HexDir.WEST, 1, ItemQueries::inventory)
        registerResults("get_message", "aeeedw", HexDir.SOUTH_WEST, 0) { _, env ->
            ChatHistory.read(env.world.server, 0)
        }
        registerResults("get_message_indexed", "dqqqaw", HexDir.SOUTH_EAST, 1) { args, env ->
            ChatHistory.read(env.world.server, args.getPositiveIntUnder(0, ChatHistory.CAPACITY, 1))
        }
        register("env_ambit", "wawaw", HexDir.EAST, 1, WorldQueries::ambit)
        register("env_staff", "waaq", HexDir.NORTH_EAST, 0) { _, env -> BooleanIota(env is StaffCastEnv) }
        register("env_offhand", "qaqqqwaaq", HexDir.NORTH_EAST, 0) { _, env ->
            BooleanIota(env.castingHand == InteractionHand.MAIN_HAND)
        }
        register("env_packaged_hex", "waaqwwaqqqqq", HexDir.NORTH_EAST, 0) { _, env ->
            BooleanIota(env is PackagedItemCastEnv)
        }
        register("env_circle", "waaqdeaqwqae", HexDir.NORTH_EAST, 0) { _, env -> BooleanIota(env is CircleCastEnv) }
        // The pinned base uses this same signature for the same zero-argument action.
        register("env_media", "dde", HexDir.WEST, OpGetMedia)
        register("get_weather", "eweweweweweeeaedqdqde", HexDir.WEST, 0) { _, env -> WorldQueries.weather(env) }
        register("get_light", "wqwqwqwqwqwaeqqqqaeqaeaeaeaw", HexDir.SOUTH_WEST, 1, WorldQueries::light)
        register("get_power", "qwqwqwqwqwqqwwaadwdaaww", HexDir.EAST, 1, WorldQueries::power)
        register("get_comparator", "eweweweweweewwddawaddww", HexDir.WEST, 1, WorldQueries::comparator)
        register("get_day", "wwawwawwqqawwdwwdwwaqwqwqwqwq", HexDir.SOUTH_EAST, 0) { _, env ->
            DoubleIota(env.world.overworldClockTime / 24000.0)
        }
        register("get_time", "wddwaqqwqaddaqqwddwaqqwqaddaq", HexDir.SOUTH_EAST, 0) { _, env ->
            DoubleIota(env.world.gameTime.toDouble())
        }
        register("get_moon", "eweweweweweeweeedadw", HexDir.WEST, 0) { _, env -> WorldQueries.moon(env) }
        register("get_slime", "eweweweweweeweeeeewdeee", HexDir.WEST, 1, WorldQueries::slime)
        register("get_chunk_loaded", "eweweweweweeedaawaqd", HexDir.WEST, 1, WorldQueries::chunkStatus)
        player("is_enlightened", "awqaqqq", HexDir.SOUTH_EAST) {
            val advancement = it.level().server.advancements.get(HexAPI.modLoc("enlightenment"))
            BooleanIota(advancement != null && it.advancements.getOrStartProgress(advancement).isDone)
        }
        living("is_brainswept", "qqqaqqq", HexDir.SOUTH_EAST) { BooleanIota(it is Mob && HexAPI.instance().isBrainswept(it)) }
        register("shooter", "aadedade", HexDir.EAST, 1, EntityQueries::shooter)
        entity("projectile_age", "wwaaw", HexDir.NORTH_EAST) { DoubleIota(it.tickCount.coerceAtLeast(200).toDouble()) }
        register("entity_width", "dwe", HexDir.NORTH_WEST, 1, EntityQueries::width)
        entity("body_yaw", "we", HexDir.NORTH_EAST) { DoubleIota(it.getPreciseBodyRotation(1f).toDouble()) }
        entity("theodolite", "wqaa", HexDir.EAST) { Vec3Iota(EntityQueries.orientation(it)) }
        living("get_health", "wddwaqqwawq", HexDir.SOUTH_EAST) { DoubleIota(it.health.toDouble()) }
        living("get_max_health", "wddwwawaeqwawq", HexDir.SOUTH_EAST) { DoubleIota(it.maxHealth.toDouble()) }
        entity("burning", "eewdead", HexDir.WEST) { DoubleIota(it.remainingFireTicks / 20.0) }
        entity("is_wet", "qqqqwaadq", HexDir.SOUTH_WEST) { BooleanIota(it.isInWaterOrRain) }
        living("get_air", "wwaade", HexDir.EAST) { DoubleIota(it.airSupply / 20.0) }
        living("get_max_air", "wwaadee", HexDir.EAST) { DoubleIota(it.maxAirSupply / 20.0) }
        living("is_sleeping", "aqaew", HexDir.NORTH_WEST) { BooleanIota(it.isSleeping) }
        living("is_sprinting", "eaq", HexDir.WEST) { BooleanIota(it.isSprinting) }
        living("is_baby", "awaqdwaaw", HexDir.SOUTH_WEST) { BooleanIota(it.isBaby) }
        living("breedable", "awaaqdqaawa", HexDir.EAST) { if (it is Animal) BooleanIota(it.isInLove) else NullIota() }
        entity("entity_vehicle", "eqqedwewew", HexDir.EAST) { EntityQueries.entityIota(it.vehicle) }
        entity("entity_passengers", "qeeqawqwqw", HexDir.EAST) { ListIota(it.passengers.map(EntityQueries::entityIota)) }
        register("angry_at", "aqwedewwded", HexDir.SOUTH_WEST, 1, EntityQueries::angryAt)
        register("angry_time", "aqawwqaqwed", HexDir.NORTH_EAST, 1, EntityQueries::angerTime)
        register("last_attacker", "qqqwaeqa", HexDir.NORTH_WEST, 1, EntityQueries::lastAttacker)
        living("last_attacked", "deqdweee", HexDir.EAST) {
            DoubleIota((it.tickCount - it.lastHurtByMobTimestamp).toDouble())
        }
        entity("entity_name", "edeweedw", HexDir.SOUTH_WEST) { DisplayIota.createSanitized(it.name) }
        register("pet_owner", "qdaqwawqeewde", HexDir.WEST, 1, EntityQueries::petOwner)
        entity("is_monster", "qaedwaa", HexDir.NORTH_EAST) { BooleanIota(it is Monster) }
        living("absorption_hearts", "waawedwdwd", HexDir.NORTH_EAST) { DoubleIota(it.absorptionAmount.toDouble()) }
        player("get_player_hunger", "qqqadaddw", HexDir.WEST) { DoubleIota(it.foodData.foodLevel.toDouble()) }
        player("get_player_saturation", "qqqadaddq", HexDir.WEST) { DoubleIota(it.foodData.saturationLevel.toDouble()) }
        register("cat_variant", "wqwqqwqwawaaw", HexDir.SOUTH_WEST, 1, EntityQueries::catVariant)
        register("creeper_fuse", "dedwaqwede", HexDir.WEST, 1, EntityQueries::creeperFuse)
        register("get_item_frame_rotation", "ewdwewdea", HexDir.NORTH_EAST, 1, EntityQueries::frameRotation)
        register("set_item_frame_rotation", "awqwawqaa", HexDir.SOUTH_WEST, EntityQueries.rotateFrame)
        register("painting_variant", "wawwwqwwawwwqadaqeda", HexDir.SOUTH_WEST, 1, EntityQueries::paintingVariant)
        register("enchantment_weight", "waawdedwd", HexDir.NORTH_EAST, 1) { args, env ->
            RegistryQueries.enchantmentData(args, env) { DoubleIota(it.value().weight.toDouble()) }
        }
        register("enchantment_compatibility", "aaqqadaqwqa", HexDir.WEST, 2, RegistryQueries::enchantmentCompatibility)
        register("enchantment_min_level", "waqwqaqwaaw", HexDir.WEST, 1) { args, env ->
            RegistryQueries.enchantmentData(args, env) { DoubleIota(it.value().minLevel.toDouble()) }
        }
        register("enchantment_max_level", "wdewedqwaaw", HexDir.EAST, 1) { args, env ->
            RegistryQueries.enchantmentData(args, env) { DoubleIota(it.value().maxLevel.toDouble()) }
        }
        register("is_enchantment_cursed", "aeaqwqaqwaaw", HexDir.NORTH_WEST, 1) { args, env ->
            RegistryQueries.enchantmentData(args, env) { BooleanIota(it.`is`(EnchantmentTags.CURSE)) }
        }
        register("is_enchantment_treasure", "aqwqaeaqwddw", HexDir.WEST, 1) { args, env ->
            RegistryQueries.enchantmentData(args, env) { BooleanIota(it.`is`(EnchantmentTags.TREASURE)) }
        }
        register("get_hunger", "adaqqqddqe", HexDir.WEST, 1) { args, env ->
            DoubleIota(ConsumableQueries.food(ConsumableQueries.defaultStack(args, env), args[0]).nutrition().toDouble())
        }
        register("get_saturation", "adaqqqddqw", HexDir.WEST, 1, ConsumableQueries::saturation)
        register("is_meat", "adaqqqddaed", HexDir.WEST, 1, ConsumableQueries::meat)
        register("is_snack", "adaqqqddaq", HexDir.WEST, 1, ConsumableQueries::snack)
        register("edible", "adaqqqdd", HexDir.WEST, 1) { args, env ->
            BooleanIota(ConsumableQueries.defaultStack(args, env).has(DataComponents.FOOD))
        }
        registerResults("get_effects_item", "wqqqadee", HexDir.SOUTH_WEST, 1, ConsumableQueries::effects)
        register("get_media", "ddew", HexDir.WEST, 1) { args, env -> MediaQueries.read(args, env, false) }
        register("get_max_media", "ddea", HexDir.EAST, 1) { args, env -> MediaQueries.read(args, env, true) }
        register("villager_level", "qeqwqwqwqwqeqawdaeaeaeaeaea", HexDir.EAST, 1) { args, env ->
            DoubleIota(EntityQueries.villager(args, env).level().toDouble())
        }
        register("villager_profession", "qeqwqwqwqwqeqawewawqwawadeeeee", HexDir.EAST, 1) { args, env ->
            EntityQueries.variantPath(EntityQueries.villager(args, env).profession())
        }
        register("villager_type", "qeqwqwqwqwqeqaweqqqqqwded", HexDir.EAST, 1) { args, env ->
            EntityQueries.variantPath(EntityQueries.villager(args, env).type())
        }
        register("biome_to_villager", "qeqwqwqwqwqeqawewwqqwwqwwqqww", HexDir.EAST, 1, EntityQueries::villagerForBiome)
        register("get_einstein", "aqwawqwqqwqwqwqwqwq", HexDir.SOUTH_WEST, 0) { _, env ->
            val level = env.world
            BooleanIota(level.respawnData.globalPos().dimension() == level.dimension()
                && level.dimensionType().defaultClock().isPresent && !level.dimensionType().hasFixedTime())
        }
        actions.register(bus)
    }

    companion object {
        const val ID = "hexpose"
        @JvmStatic fun id(path: String) = Identifier.fromNamespaceAndPath(ID, path)
    }
}
