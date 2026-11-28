package org.hexcasting.addons.acceptance;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.DoubleIota;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.ListIota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexItems;
import com.mojang.authlib.GameProfile;
import com.klikli_dev.modonomicon.data.BookDataManager;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import io.netty.buffer.Unpooled;
import miyucomics.hexpose.HexposeMain;
import miyucomics.hexpose.iotas.BiomeIota;
import miyucomics.hexpose.iotas.DimensionIota;
import miyucomics.hexpose.iotas.DisplayIota;
import miyucomics.hexpose.iotas.EnchantmentIota;
import miyucomics.hexpose.iotas.StatusEffectIota;
import miyucomics.hexpose.iotas.TagIota;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import ram.talia.moreiotas.api.casting.iota.EntityTypeIota;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ram.talia.moreiotas.api.casting.iota.StringIota;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod("hexpose_acceptance")
public class HexposeAcceptance {
    private static final BlockPos CHEST = new BlockPos(5, 82, 5);
    private static final Logger LOG = LoggerFactory.getLogger(HexposeAcceptance.class);
    private boolean restoring;

    public HexposeAcceptance() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var world = event.getServer().overworld();
            world.setChunkForced(0, 0, true);
            world.getChunk(0, 0);
            restoring = Files.exists(FMLPaths.GAMEDIR.get().resolve("capture.txt"));
            if (!restoring) world.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() == 10) run(event.getServer().overworld());
        });
    }

    private static void check(boolean valid, String failure) {
        if (!valid) throw new AssertionError(failure);
    }

    private static Iota cast(ServerPlayer player, String action, Iota... args) {
        return castStack(player, HexposeMain.id(action), args).getLast();
    }

    @SuppressWarnings("unchecked")
    private static TreeList<Iota> castStack(ServerPlayer player, Identifier action, Iota... args) {
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        var pattern = registry.getValue(action).prototype();
        var image = new CastingImage(TreeList.from(List.of(args)), 0, TreeList.empty(), false, false, 0, Map.of());
        var vm = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND));
        var result = vm.queueExecuteAndWrapIotas(List.of(new PatternIota(pattern)), player.level());
        check(result.getResolutionType().getSuccess(), "registered action " + action + " failed");
        return vm.getImage().getStack();
    }

    private void exercise(ServerLevel world) throws ReflectiveOperationException {
        var player = new ServerPlayer(world.getServer(), world,
                new GameProfile(UUID.fromString("9a51366e-45ad-4b1f-8efc-4dbcbc95f8b5"), "HexposeFixture"),
                ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(world).connection;
        player.connection.markClientLoaded();
        player.setPos(4.5, 82, 5.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        world.addNewPlayer(player);

        var realBiome = world.getBiome(CHEST).unwrapKey().orElseThrow();
        var biome = cast(player, "get_biome", new Vec3Iota(Vec3.atCenterOf(CHEST)));
        check(biome instanceof BiomeIota found && found.getBiome().equals(realBiome), "actual biome key");
        var dimension = cast(player, "get_dimension");
        check(dimension instanceof DimensionIota found && found.getDimension().equals(world.dimension().identifier()),
                "actual dimension key");

        var actualString = StringIota.makeUnchecked("Oak");
        var display = (DisplayIota) cast(player, "parse_display", actualString);
        check(display.getText().getString().equals("Oak"), "real MoreIotas string becomes a styled carrier");
        var parsed = (StringIota) cast(player, "parse_display", display);
        check(parsed.getString().equals("O, a, k"), "display parses as originally separated character fragments");
        var shown = cast(player, "create_display", biome);
        check(shown instanceof DisplayIota name && name.getText().getString().equals(biome.display().getString()),
                "world iota produces its actual visible text");

        var text = Component.literal("Oak").withStyle(ChatFormatting.GREEN)
                .withStyle(style -> style.withBold(true).withClickEvent(new ClickEvent.SuggestCommand("/say hidden")))
                .append(Component.literal(" wood").withStyle(ChatFormatting.GOLD));
        var styled = new DisplayIota(text);
        check(styled.getText().getStyle().getClickEvent() == null, "sanitization removes clickable behavior");
        check(cast(player, "compare_style", display, styled).equals(new BooleanIota(false))
                && cast(player, "compare_style", styled, new DisplayIota(text)).equals(new BooleanIota(true)),
                "style comparison checks color and bold");
        var registryData = verifyRegistryQueries(world, player);
        var formatted = verifyFormatting(player, styled);
        var inspected = verifyInspection(world, player);
        var bookData = verifyBooks(world, player);
        var inventories = verifyInventories(world, player);
        verifyChat(player);
        verifyContext(world, player);
        verifyEntities(world, player);
        var misc = verifyMisc(world, player);
        verifyLegacyFocus(world, player);
        var expected = new ListIota(List.of(formatted, biome, dimension, registryData, inspected, bookData, inventories, misc));
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        if (restoring) {
            check(expected.equals(HexAPI.instance().findIotaHolder(chest.getItem(0)).readIota()),
                    "separate JVM reads structured component and world IDs from original chest focus");
        } else {
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(expected, false), "native focus stores nested hexpose values");
            var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(bytes, focus);
                var received = ItemStack.STREAM_CODEC.decode(bytes);
                check(expected.equals(HexAPI.instance().findIotaHolder(received).readIota()) && bytes.readableBytes() == 0,
                        "native focus wire preserves component sibling styles and both keys");
            } finally {
                bytes.release();
            }
            chest.setItem(0, focus);
        }
        var stackFocus = ItemStackIota.createFiltered(chest.getItem(0));
        var filtered = (ListIota) HexAPI.instance().findIotaHolder(((ItemStackIota) stackFocus).getItemStack()).readIota();
        var stripped = (ListIota) filtered.getList().get(4);
        check(stripped.getList().getFirst().equals(ItemStackIota.createFiltered(ItemStack.EMPTY)),
                "MoreIotas filters the nested stack before base reading");
        check(castStack(player, HexAPI.modLoc("read/entity"), stackFocus).sameElements(List.of(filtered)),
                "base registered entity read consumes the real filtered MoreIotas stack focus");
    }

    private ListIota verifyInventories(ServerLevel world, ServerPlayer player) {
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        var saved = new ItemStack(Items.AMETHYST_SHARD, 7);
        if (!restoring) chest.setItem(3, saved);
        player.getInventory().setItem(5, chest.getItem(3).copy());
        player.getEnderChestInventory().setItem(4, chest.getItem(3).copy());
        var equipped = new ItemStack(Items.IRON_BOOTS);
        player.setItemSlot(EquipmentSlot.FEET, equipped);
        var self = new EntityIota(player);
        var inventory = (ListIota) cast(player, "get_inventory", self);
        var enderChest = (ListIota) cast(player, "get_ender_chest");
        var armor = (ListIota) cast(player, "get_armor", self);
        check(inventory.getList().size() == 36 && inventory.getList().get(5).equals(ItemStackIota.createFiltered(saved)),
                "main inventory preserves original slot indices");
        check(enderChest.getList().size() == 27 && enderChest.getList().get(4).equals(ItemStackIota.createFiltered(saved)),
                "caster's actual ender inventory remains accessible");
        check(armor.getList().size() == 4 && armor.getList().getFirst().equals(ItemStackIota.createFiltered(equipped))
                && armor.getList().getLast().equals(ItemStackIota.createFiltered(ItemStack.EMPTY)),
                "armor preserves original feet-to-head order and empty slots");
        return new ListIota(List.of(inventory, enderChest, armor));
    }

    private static void verifyChat(ServerPlayer caster) throws ReflectiveOperationException {
        check(cast(caster, "get_message") instanceof NullIota, "new JVM begins with no chat history");
        var connection = caster.connection;
        var broadcaster = ServerGamePacketListenerImpl.class.getDeclaredMethod("broadcastChatMessage", PlayerChatMessage.class);
        broadcaster.setAccessible(true);
        broadcaster.invoke(connection, PlayerChatMessage.unsigned(connection.player.getUUID(), "first"));
        var styled = Component.literal("second").withStyle(ChatFormatting.AQUA)
                .withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand("/say hidden")));
        broadcaster.invoke(connection, PlayerChatMessage.unsigned(connection.player.getUUID(), "second").withUnsignedContent(styled));
        var recent = castStack(caster, HexposeMain.id("get_message"));
        var older = castStack(caster, HexposeMain.id("get_message_indexed"), new DoubleIota(1));
        var visible = ((DisplayIota) recent.get(1)).getText();
        check(recent.size() == 3 && ((DisplayIota) recent.getFirst()).getText().getString()
                .equals(connection.player.getName().getString()) && recent.getLast() instanceof DoubleIota age && age.getDouble() >= 0,
                "native broadcast records sender, styled message and age in ticks");
        check(visible.getString().equals("second") && visible.getStyle().getColor().getValue() == 0x55ffff
                && visible.getStyle().getClickEvent() == null && ((DisplayIota) older.get(1)).getText().getString().equals("first")
                && cast(caster, "get_message_indexed", new DoubleIota(2)) instanceof NullIota,
                "chat queries return most recent first, sanitize style, and handle missing entries");
    }

    private static void verifyContext(ServerLevel world, ServerPlayer player) {
        var location = new Vec3Iota(Vec3.atCenterOf(CHEST));
        var far = new Vec3Iota(new Vec3(10000, 82, 10000));
        check(cast(player, "env_staff").equals(new BooleanIota(true)) && cast(player, "env_offhand").equals(new BooleanIota(true))
                && cast(player, "env_circle").equals(new BooleanIota(false))
                && cast(player, "env_packaged_hex").equals(new BooleanIota(false))
                && cast(player, "env_ambit", location).equals(new BooleanIota(true))
                && cast(player, "env_ambit", far).equals(new BooleanIota(false)), "staff context and casting ambit report live behavior");
        check(cast(player, "get_chunk_loaded", far).equals(new DoubleIota(-1))
                && ((DoubleIota) cast(player, "get_chunk_loaded", location)).getDouble() >= 1,
                "chunk query distinguishes loaded status without loading the distant chunk");

        var poweredPos = CHEST.north();
        world.setBlockAndUpdate(poweredPos, Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(poweredPos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var powered = new Vec3Iota(Vec3.atCenterOf(poweredPos));
        check(cast(player, "get_power", powered).equals(new DoubleIota(15))
                && cast(player, "get_comparator", powered) instanceof NullIota
                && ((DoubleIota) cast(player, "get_comparator", location)).getDouble() > 0,
                "native redstone and comparator report actual neighboring block and occupied chest");
        check(cast(player, "get_time").equals(new DoubleIota(world.getGameTime()))
                && cast(player, "get_day").equals(new DoubleIota(world.getOverworldClockTime() / 24000.0)),
                "game ticks and 26.3 overworld clock retain separate meanings");
    }

    private void verifyEntities(ServerLevel world, ServerPlayer player) {
        var pig = EntityTypes.PIG.create(world, EntitySpawnReason.COMMAND);
        pig.setPos(player.position().add(1, 0, 1));
        pig.setCustomName(Component.literal("Scout").withStyle(ChatFormatting.GREEN));
        pig.setHealth(6);
        pig.setAirSupply(100);
        pig.setYBodyRot(32);
        check(world.addFreshEntity(pig), "spawn the actual queried pig");
        var target = new EntityIota(pig);
        check(cast(player, "get_health", target).equals(new DoubleIota(6))
                && cast(player, "get_max_health", target).equals(new DoubleIota(pig.getMaxHealth()))
                && cast(player, "get_air", target).equals(new DoubleIota(5))
                && cast(player, "body_yaw", target).equals(new DoubleIota(32))
                && ((DisplayIota) cast(player, "entity_name", target)).getText().getString().equals("Scout"),
                "registered living queries read current health, air, orientation and name");
        var cat = makeUntamedCat(world, player);
        check(cast(player, "entity_width", target).equals(cast(player, "entity_width", new EntityTypeIota(EntityTypes.PIG)))
                && cast(player, "pet_owner", new EntityIota(cat)) instanceof NullIota,
                "foreign entity type matches live width and untamed cat has no owner");
        cat.discard();

        var arrow = new Arrow(world, player, new ItemStack(Items.ARROW), null);
        check(world.addFreshEntity(arrow), "spawn actual player projectile");
        var projectile = new EntityIota(arrow);
        check(cast(player, "shooter", projectile).equals(new EntityIota(player))
                && cast(player, "projectile_age", projectile).equals(new DoubleIota(200))
                && cast(player, "shooter", target) instanceof NullIota, "projectile ownership and original age floor");
        arrow.discard();
        pig.discard();

        var framePos = CHEST.south(2);
        ItemFrame frame;
        if (restoring) {
            frame = world.getEntitiesOfClass(ItemFrame.class, AABB.ofSize(Vec3.atCenterOf(framePos), 1.5, 1.5, 1.5)).getFirst();
            check(cast(player, "get_item_frame_rotation", new EntityIota(frame)).equals(new DoubleIota(6)),
                    "new JVM reads saved native item frame rotation");
        } else {
            world.setBlockAndUpdate(framePos.south(), Blocks.STONE.defaultBlockState());
            frame = new ItemFrame(world, framePos, Direction.NORTH);
            frame.setItem(new ItemStack(Items.COMPASS));
            check(frame.survives() && world.addFreshEntity(frame), "spawn a real mounted frame");
        }
        var frameIota = new EntityIota(frame);
        castStack(player, HexposeMain.id("set_item_frame_rotation"), frameIota, new DoubleIota(6));
        check(cast(player, "get_item_frame_rotation", frameIota).equals(new DoubleIota(6))
                && cast(player, "get_inventory", frameIota).equals(ItemStackIota.createFiltered(frame.getItem())),
                "registered frame edit preserves item and updates native rotation");
        var base = castStack(player, HexAPI.modLoc("get_media"));
        var addon = castStack(player, HexposeMain.id("env_media"));
        check(base.sameElements(addon) && player.getInventory().getItem(5).getCount() == 7,
                "shared media signature has one behavior and simulation preserves escrow");
    }

    private static net.minecraft.world.entity.animal.feline.Cat makeUntamedCat(ServerLevel world, ServerPlayer player) {
        var cat = EntityTypes.CAT.create(world, EntitySpawnReason.COMMAND);
        cat.setPos(player.position().add(-1, 0, 0));
        check(world.addFreshEntity(cat), "spawn an untamed cat");
        return cat;
    }

    private static CompoundTag legacyIota(String type, Tag data) {
        var tag = new CompoundTag();
        tag.putString("hexcasting:type", type);
        tag.put("hexcasting:data", data);
        return tag;
    }

    private void verifyLegacyFocus(ServerLevel world, ServerPlayer player) {
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        var oldFocus = chest.getItem(5);
        if (!restoring) {
            oldFocus = new ItemStack(HexItems.FOCUS.get());
            var payload = new ListTag();
            payload.add(legacyIota("hexpose:biome", StringTag.valueOf("minecraft:desert")));
            payload.add(legacyIota("hexpose:dimension", StringTag.valueOf("minecraft:overworld")));
            payload.add(legacyIota("hexpose:enchantment", StringTag.valueOf("minecraft:sharpness")));
            payload.add(legacyIota("hexpose:status_effect", StringTag.valueOf("minecraft:speed")));
            var oldTag = new CompoundTag();
            oldTag.putString("registry", "minecraft:block");
            oldTag.putString("tag", "minecraft:mineable/axe");
            payload.add(legacyIota("hexpose:tag", oldTag));

            var text = new CompoundTag();
            text.putString("text", """
                    {"text":"Old","color":"gold","bold":true,"extra":[{"text":" Notes","italic":true}],
                    "clickEvent":{"action":"run_command","value":"/say historical"}}
                    """);
            var nested = new ListTag();
            nested.add(legacyIota("hexpose:display", text));
            payload.add(legacyIota("hexcasting:list", nested));
            var legacy = new CompoundTag();
            legacy.put("data", legacyIota("hexcasting:list", payload));
            oldFocus.set(DataComponents.CUSTOM_DATA, CustomData.of(legacy));
            chest.setItem(5, oldFocus);
        }
        var container = (ListIota) cast(player, "get_block_inventory", new Vec3Iota(Vec3.atCenterOf(CHEST)));
        var restored = (ListIota) castStack(player, HexAPI.modLoc("read/entity"), container.getList().get(5)).getLast();
        var values = restored.getList();
        check(values.get(0).equals(new BiomeIota(Biomes.DESERT))
                && values.get(1).equals(new DimensionIota(world.dimension().identifier()))
                && values.get(2).equals(new EnchantmentIota(Enchantments.SHARPNESS))
                && values.get(3).equals(new StatusEffectIota(MobEffects.SPEED.unwrapKey().orElseThrow()))
                && values.get(4).equals(new TagIota(BlockTags.MINEABLE_WITH_AXE)),
                "old focus data envelope recovers five exact typed keys");
        var display = ((DisplayIota) ((ListIota) values.get(5)).getList().getFirst()).getText();
        check(display.getString().equals("Old Notes") && display.getStyle().isBold()
                && display.getStyle().getColor().getValue() == 0xffaa00
                && display.getSiblings().getFirst().getStyle().isItalic() && display.getStyle().getClickEvent() == null
                && HexAPI.instance().findIotaHolder(oldFocus).readIota() == null,
                "old focus yields sanitized structured text through the native read path without rewriting its contents");
    }

    private static ListIota verifyMisc(ServerLevel world, ServerPlayer player) {
        var sharp = new EnchantmentIota(Enchantments.SHARPNESS);
        var smite = new EnchantmentIota(Enchantments.SMITE);
        var mending = new EnchantmentIota(Enchantments.MENDING);
        check(cast(player, "enchantment_min_level", sharp).equals(new DoubleIota(1))
                && cast(player, "enchantment_max_level", sharp).equals(new DoubleIota(5))
                && cast(player, "enchantment_weight", sharp).equals(new DoubleIota(10))
                && cast(player, "enchantment_compatibility", sharp, smite).equals(new BooleanIota(false))
                && cast(player, "enchantment_compatibility", ItemStackIota.createFiltered(new ItemStack(Items.IRON_SWORD)), sharp)
                        .equals(new BooleanIota(true))
                && cast(player, "is_enchantment_treasure", mending).equals(new BooleanIota(true))
                && cast(player, "is_enchantment_cursed", new EnchantmentIota(Enchantments.BINDING_CURSE)).equals(new BooleanIota(true)),
                "native enchantment registries preserve level, weight, tags and incompatible pairs");

        var beef = new ItemTypeIota(Items.COOKED_BEEF);
        check(cast(player, "get_hunger", beef).equals(new DoubleIota(8))
                && cast(player, "get_saturation", beef).equals(new DoubleIota(0.8))
                && cast(player, "is_meat", beef).equals(new BooleanIota(true))
                && cast(player, "edible", new ItemTypeIota(Items.PAPER)).equals(new BooleanIota(false))
                && cast(player, "is_snack", new ItemTypeIota(Items.DRIED_KELP)).equals(new BooleanIota(true)),
                "food getters preserve nutrition, old saturation multiplier and fast eating");
        var puffer = ItemStackIota.createFiltered(new ItemStack(Items.PUFFERFISH));
        var foodEffects = (ListIota) cast(player, "get_effects_item", puffer);
        check(foodEffects.getList().contains(new StatusEffectIota(MobEffects.POISON.unwrapKey().orElseThrow())),
                "item effect query reads actual consumable effects");

        var battery = ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), 25_900, 80_000);
        var carrier = ItemStackIota.createFiltered(battery);
        if (!Boolean.getBoolean("hexpose.scrying_guide")) {
            check(cast(player, "get_media", carrier).equals(new DoubleIota(2)),
                    "battery capability reports original truncated dust units");
        }
        check(cast(player, "get_max_media", carrier).equals(new DoubleIota(8))
                && HexAPI.instance().findMediaHolder(battery).withdrawMedia(-1, true) == 25_900,
                "native battery capacity is reported without consuming media");

        var villager = EntityTypes.VILLAGER.create(world, EntitySpawnReason.COMMAND);
        villager.setPos(player.position().add(-1, 0, 1));
        villager.setVillagerData(villager.getVillagerData().withLevel(3).withProfession(world.registryAccess(), VillagerProfession.LIBRARIAN)
                .withType(world.registryAccess(), VillagerType.DESERT));
        check(world.addFreshEntity(villager), "spawn native villager with configured data");
        var target = new EntityIota(villager);
        var culture = cast(player, "villager_type", target);
        var biomeCulture = cast(player, "biome_to_villager", new BiomeIota(Biomes.DESERT));
        check(culture.equals(StringIota.makeUnchecked("desert")) && biomeCulture.equals(StringIota.makeUnchecked("Desert"))
                && cast(player, "villager_profession", target).equals(StringIota.makeUnchecked("librarian"))
                && cast(player, "villager_level", target).equals(new DoubleIota(3))
                && cast(player, "biome_to_villager", new BiomeIota(Biomes.THE_VOID)) instanceof NullIota,
                "villager and biome queries return native data and preserve no mapping");
        villager.discard();
        check(cast(player, "get_einstein").equals(new BooleanIota(true)),
                "ordinary overworld has matching spawn compass and day clock");
        return new ListIota(List.of(foodEffects, culture, biomeCulture));
    }

    private ListIota verifyBooks(ServerLevel world, ServerPlayer player) {
        var lecternPos = CHEST.west();
        if (!restoring) {
            world.setBlockAndUpdate(lecternPos, Blocks.LECTERN.defaultBlockState());
            var written = new ItemStack(Items.WRITTEN_BOOK);
            var styled = Component.literal("Field notes").withStyle(ChatFormatting.GOLD)
                    .withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand("/say hidden")));
            written.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                    Filterable.passThrough("Notes"), "Fixture", 2, List.of(Filterable.passThrough(styled)), true));
            ((LecternBlockEntity) world.getBlockEntity(lecternPos)).setBook(written);
        }
        var book = cast(player, "get_block_inventory", new Vec3Iota(Vec3.atCenterOf(lecternPos)));
        check(book instanceof ItemStackIota written && written.getItemStack().is(Items.WRITTEN_BOOK),
                "lectern yields the actual written book stack");
        var pages = (ListIota) cast(player, "read_book", book);
        var page = ((DisplayIota) pages.getList().getFirst()).getText();
        check(page.getString().equals("Field notes") && page.getStyle().getColor().getValue() == 0xffaa00
                && page.getStyle().getClickEvent() == null, "written book page retains style and strips click actions");
        var sources = castStack(player, HexposeMain.id("book_sources"), book);
        check(sources.size() == 2 && ((DisplayIota) sources.getFirst()).getText().getString().equals("Fixture")
                && sources.getLast().equals(new DoubleIota(2)), "book_sources pushes original author and generation separately");
        var draft = new ItemStack(Items.WRITABLE_BOOK);
        draft.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("Draft"))));
        var draftPages = (ListIota) cast(player, "read_book", ItemStackIota.createFiltered(draft));
        check(((DisplayIota) draftPages.getList().getFirst()).getText().getString().equals("Draft"),
                "writable book yields literal page text");

        var made = (ItemStackIota) cast(player, "create_stack", new ItemTypeIota(Items.PAPER), new DoubleIota(3));
        check(made.getItemStack().is(Items.PAPER) && made.getItemStack().getCount() == 3,
                "item type and amount create a native MoreIotas stack");
        check(cast(player, "read_book", made) instanceof NullIota, "non-book returns null");
        var dropped = new ItemEntity(world, player.getX(), player.getY(), player.getZ(), made.getItemStack());
        check(world.addFreshEntity(dropped), "spawn item to edit");
        var entity = new EntityIota(dropped);
        castStack(player, HexposeMain.id("set_item_name"), entity, new DisplayIota(Component.literal("Renamed")));
        castStack(player, HexposeMain.id("set_item_lore"), entity, pages);
        check(dropped.getItem().getHoverName().getString().equals("Renamed")
                && dropped.getItem().get(DataComponents.LORE).lines().getFirst().equals(page)
                && dropped.getItem().getCount() == 3, "original spells edit only name and lore on the real item entity");
        castStack(player, HexposeMain.id("set_item_name"), entity, new NullIota());
        castStack(player, HexposeMain.id("set_item_lore"), entity, new NullIota());
        check(!dropped.getItem().has(DataComponents.CUSTOM_NAME) && !dropped.getItem().has(DataComponents.LORE),
                "null restores default name and clears lore");
        dropped.discard();
        return new ListIota(List.of(pages, new ListIota(sources), draftPages, made));
    }

    private static ListIota verifyInspection(ServerLevel world, ServerPlayer player) {
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        var boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.setDamageValue(17);
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("Trail Boots").withStyle(ChatFormatting.AQUA));
        boots.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Worn").withStyle(ChatFormatting.GOLD))));
        if (chest.getItem(1).isEmpty()) chest.setItem(1, boots);
        player.setItemInHand(InteractionHand.OFF_HAND, chest.getItem(1).copy());
        var self = new EntityIota(player);
        var held = cast(player, "get_offhand", self);
        check(held.equals(ItemStackIota.createFiltered(boots)), "offhand preserves count and native components");
        check(cast(player, "get_mainhand", self).equals(ItemStackIota.createFiltered(player.getMainHandItem())),
                "mainhand uses the requested slot");
        check(cast(player, "count_stack", held).equals(new DoubleIota(1))
                && cast(player, "count_max_stack", held).equals(new DoubleIota(1))
                && cast(player, "damage_stack", held).equals(new DoubleIota(17))
                && cast(player, "damage_max_stack", held).equals(new DoubleIota(boots.getMaxDamage()))
                && cast(player, "item_rarity", held).equals(new DoubleIota(boots.getRarity().ordinal())),
                "stack and type attributes accept the original input forms");

        var name = (DisplayIota) cast(player, "item_name", held);
        check(name.getText().getString().equals("Trail Boots") && name.getText().getStyle().getColor().getValue() == 0x55ffff,
                "custom name preserves native color");
        var lore = (ListIota) cast(player, "item_lore", held);
        check(lore.getList().size() == 1 && ((DisplayIota) lore.getList().getFirst()).getText().getString().equals("Worn"),
                "real lore component yields a display list");
        var contents = (ListIota) cast(player, "get_block_inventory", new Vec3Iota(Vec3.atCenterOf(CHEST)));
        check(contents.getList().size() == chest.getContainerSize() && contents.getList().get(1).equals(held)
                && contents.getList().get(2).equals(ItemStackIota.createFiltered(ItemStack.EMPTY)),
                "real chest preserves slot order and empty values");

        var dropped = new ItemEntity(world, player.getX(), player.getY(), player.getZ(), new ItemStack(Items.OAK_LOG, 3));
        check(world.addFreshEntity(dropped), "spawn actual dropped block stack");
        var droppedIota = new EntityIota(dropped);
        check(cast(player, "get_stack", droppedIota).equals(ItemStackIota.createFiltered(dropped.getItem()))
                && cast(player, "block_hardness", droppedIota).equals(new DoubleIota(Blocks.OAK_LOG.defaultDestroyTime())),
                "dropped stack and block coercion share the live item");
        dropped.discard();

        var furnacePos = CHEST.east();
        world.setBlockAndUpdate(furnacePos, Blocks.FURNACE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST).setValue(BlockStateProperties.LIT, true));
        var furnace = new Vec3Iota(Vec3.atCenterOf(furnacePos));
        var properties = (ListIota) cast(player, "get_blockstates", furnace);
        check(properties.getList().contains(StringIota.makeUnchecked("facing"))
                && properties.getList().contains(StringIota.makeUnchecked("lit")), "block getter returns MoreIotas property names");
        check(cast(player, "query_blockstate", furnace, StringIota.makeUnchecked("lit")).equals(new BooleanIota(true))
                && cast(player, "query_blockstate", furnace, StringIota.makeUnchecked("facing"))
                        .equals(new Vec3Iota(Direction.WEST.getUnitVec3()))
                && cast(player, "blockstate_rotation", furnace).equals(new Vec3Iota(Direction.WEST.getUnitVec3()))
                && cast(player, "query_blockstate", furnace, StringIota.makeUnchecked("missing")) instanceof NullIota,
                "typed block values and missing property match upstream");
        var cropPos = CHEST.south();
        world.setBlockAndUpdate(cropPos.below(), Blocks.FARMLAND.defaultBlockState());
        world.setBlockAndUpdate(cropPos, Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 4));
        var crop = new Vec3Iota(Vec3.atCenterOf(cropPos));
        check(cast(player, "query_blockstate", crop, StringIota.makeUnchecked("age")).equals(new DoubleIota(4))
                && cast(player, "blockstate_crop", crop).equals(new DoubleIota(4.0 / 7)), "crop getter uses live age");
        return new ListIota(List.of(held, name, lore, properties));
    }

    private static DisplayIota verifyFormatting(ServerPlayer player, DisplayIota styled) {
        var bare = new DisplayIota(Component.literal("A"));
        check(cast(player, "display_bold", bare) instanceof NullIota, "inheritance leaves unset bold distinct");
        var notBold = (DisplayIota) cast(player, "display_bold", styled, new BooleanIota(false));
        check(cast(player, "display_bold", notBold).equals(new BooleanIota(false)), "explicit false remains false");
        var cleared = (DisplayIota) cast(player, "display_bold", notBold, new NullIota());
        check(cast(player, "display_bold", cleared) instanceof NullIota, "null removes explicit flag");

        var redGold = (DisplayIota) cast(player, "display_color", notBold, new Vec3Iota(new Vec3(2, 0.5, -1)));
        check(cast(player, "display_color", redGold).equals(new Vec3Iota(new Vec3(1, 127.0 / 255, 0))),
                "color setter clamps components and the getter normalizes bytes");
        var font = (DisplayIota) cast(player, "display_font", redGold, new DoubleIota(1));
        check(cast(player, "display_font", font).equals(new DoubleIota(1)), "font uses native alt identity");

        var italic = (DisplayIota) cast(player, "display_italics", bare, new BooleanIota(true));
        var children = new ListIota(List.of(italic, new DisplayIota(Component.literal("B").withStyle(ChatFormatting.AQUA))));
        var composition = (DisplayIota) cast(player, "display_children", font, children);
        check(composition.getText().getString().equals("OakAB")
                && cast(player, "display_children", composition).equals(children), "registered composition yields exact children");
        var fragments = (ListIota) cast(player, "disintegrate_display", composition);
        var inherited = (DisplayIota) fragments.getList().get(3);
        check(fragments.getList().size() == 5 && inherited.getText().getStyle().isItalic()
                && inherited.getText().getStyle().getColor().getValue() == 0xff7f00,
                "styled fragments retain child italic and inherit parent color");
        return composition;
    }

    private static ListIota verifyRegistryQueries(ServerLevel world, ServerPlayer player) {
        var sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
        var stack = ItemStackIota.createFiltered(sword);
        var enchants = (ListIota) cast(player, "get_enchantments", stack);
        var sharpness = new EnchantmentIota(Enchantments.SHARPNESS);
        check(enchants.getList().size() == 1 && enchants.getList().getFirst().equals(sharpness)
                && cast(player, "get_enchantment_strength", stack, sharpness).equals(new DoubleIota(3)),
                "actual MoreIotas stack preserves built-in enchantment and level");
        var absent = new EnchantmentIota(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse("hexpose:absent")));
        check(cast(player, "get_enchantment_strength", stack, absent).equals(new DoubleIota(0)),
                "an unavailable enchantment key resolves to zero");

        var pig = EntityTypes.PIG.create(world, EntitySpawnReason.COMMAND);
        pig.setPos(player.position().add(1, 0, 0));
        check(world.addFreshEntity(pig), "spawn actual effected pig");
        pig.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
        var target = new EntityIota(pig);
        var effects = (ListIota) cast(player, "get_effects_entity", target);
        var speed = new StatusEffectIota(MobEffects.SPEED.unwrapKey().orElseThrow());
        check(effects.getList().size() == 1 && effects.getList().getFirst().equals(speed)
                && cast(player, "get_effect_category", speed).equals(new DoubleIota(1))
                && cast(player, "get_effect_amplifier", target, speed).equals(new DoubleIota(1))
                && cast(player, "get_effect_duration", target, speed).equals(new DoubleIota(120)),
                "live status key, original zero-based amplifier and duration in ticks");
        var missing = new StatusEffectIota(ResourceKey.create(Registries.MOB_EFFECT, Identifier.parse("hexpose:absent")));
        check(cast(player, "get_effect_duration", target, missing) instanceof NullIota,
                "missing effect remains a valid key and its query returns null");

        var blockTag = new TagIota(BlockTags.MINEABLE_WITH_AXE);
        var itemTag = new TagIota(ItemTags.SWORDS);
        var roomBlock = (ListIota) cast(player, "block_tags", new Vec3Iota(Vec3.atCenterOf(CHEST)));
        check(roomBlock.getList().contains(blockTag), "block position reads real axe tag");
        var itemTags = (ListIota) cast(player, "item_tags", stack);
        check(itemTags.getList().contains(itemTag), "actual MoreIotas stack reads real swords tag");
        var liveTags = (ListIota) cast(player, "entity_tags", target);
        var typeTags = (ListIota) cast(player, "entity_tags", new EntityTypeIota(EntityTypes.PIG));
        check(liveTags.equals(typeTags), "entity and actual MoreIotas entity type expose the same tags");
        return new ListIota(List.of(sharpness, speed, itemTag, blockTag, absent, missing));
    }

    private static void verifyNativeGuide(ServerLevel world) throws Exception {
        var manager = BookDataManager.get();
        manager.tryBuildBooks(world);
        var book = manager.getBook(Identifier.parse("hexcasting:thehexbook"));
        check(!book.hasBuildFailed() && book.getEntry(Identifier.parse("hexcasting:patterns/category_scrying")) != null,
                "native book keeps the original Scrying category route");
        var resource = Identifier.parse("hexpose:hexport/scrying_guide.json");
        try (var stream = world.getServer().getResourceManager().open(resource);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var expected = JsonParser.parseReader(reader).getAsJsonObject();
            for (var article : expected.entrySet()) {
                var entry = book.getEntry(Identifier.fromNamespaceAndPath("hexcasting", article.getKey()));
                var input = article.getValue().getAsJsonObject();
                check(entry != null && entry.getPages().size() == input.get("pages").getAsInt(),
                        "guide contains every original authored page in " + article.getKey());
                for (var node : input.getAsJsonArray("actions")) {
                    var action = node.getAsJsonObject();
                    var id = Identifier.parse(action.get("pattern").getAsString());
                    check(entry.getPageNumberForId(action.get("id").getAsString()) == action.get("page").getAsInt()
                            && at.petrak.hexcasting.common.lib.hex.HexActions.REGISTRY.getValue(ResourceKey.create(HexRegistries.ACTION, id)) != null,
                            "authored pattern anchor resolves to a registered action " + id);
                }
            }
        }
        LOG.info("HEXPOSE NATIVE SCRYING GUIDE PASS");
    }

    private void run(ServerLevel world) {
        Path profile = FMLPaths.GAMEDIR.get();
        try {
            if (Boolean.getBoolean("hexpose.scrying_guide")) verifyNativeGuide(world);
            exercise(world);
            if (!restoring) Files.writeString(profile.resolve("capture.txt"), "world iotas and structured display");
            LOG.info(restoring ? "HEXPOSE TYPED DISPLAY RESTART PASS" : "HEXPOSE TYPED DISPLAY CAPTURE PASS");
            Files.writeString(profile.resolve("acceptance-result.txt"), "PASS " + Files.readString(profile.resolve("expected-token.txt")));
        } catch (Throwable failure) {
            LOG.error("HEXPOSE ACCEPTANCE FAIL", failure);
        }
        world.getServer().halt(false);
    }
}
