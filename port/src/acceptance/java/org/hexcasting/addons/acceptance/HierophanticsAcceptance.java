package org.hexcasting.addons.acceptance;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.DoubleIota;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.ListIota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.casting.PatternRegistryManifest;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexAttributes;
import at.petrak.hexcasting.common.lib.HexItems;
import at.petrak.hexcasting.common.lib.HexBlocks;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import at.petrak.hexcasting.forge.casting.BrainsweepData;
import com.mojang.authlib.GameProfile;
import com.klikli_dev.modonomicon.data.BookDataManager;
import com.klikli_dev.modonomicon.book.Book;
import com.klikli_dev.modonomicon.book.conditions.context.BookConditionContext;
import com.klikli_dev.modonomicon.book.conditions.context.BookConditionPageContext;
import com.klikli_dev.modonomicon.book.entries.BookEntry;
import com.klikli_dev.modonomicon.book.page.BookPage;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import robotgiggle.hierophantics.Hierophantics;
import robotgiggle.hierophantics.MindReferenceIota;
import robotgiggle.hierophantics.TriggerIota;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod("hierophantics_acceptance")
public final class HierophanticsAcceptance {
    private static final Logger LOG = LoggerFactory.getLogger(HierophanticsAcceptance.class);
    private static final UUID RECIPIENT = new UUID(2, 3);
    private static final UUID CASTER = new UUID(8, 9);
    private static final BlockPos HEAD = new BlockPos(6, 82, 6);
    private static final BlockPos FOOT = HEAD.south();
    private static final BlockPos CHEST = HEAD.east(3);
    private static final long FUND = 20_000_000;
    private static final boolean TYPED = Boolean.getBoolean("hierophantics.typed_damage");
    private static final boolean WORLD_TRIGGERS = Boolean.getBoolean("hierophantics.world_triggers");
    private static final boolean GUIDES = Boolean.getBoolean("hierophantics.guides");
    private static final boolean THRESHOLDS = Boolean.getBoolean("hierophantics.thresholds");
    private static final boolean MOTION = Boolean.getBoolean("hierophantics.motion");
    private static final boolean MANAGEMENT = Boolean.getBoolean("hierophantics.management");
    private static final boolean EMBEDDING_ADVANCEMENT = Boolean.getBoolean("hierophantics.embedding_advancement");
    private static final boolean PLAYER_SLEEP_DISABLED = Boolean.getBoolean("hierophantics.player_sleep_disabled");
    private static final List<String> THRESHOLD_KINDS = List.of("health", "breath", "hunger", "fall");
    private static final List<String> THRESHOLD_MINDS = List.of("Heart", "Breath", "Hunger", "Descent");
    private static final List<BlockPos> THRESHOLD_OUTPUTS = List.of(
            new BlockPos(3, 84, 4), new BlockPos(4, 84, 4), new BlockPos(5, 84, 4), new BlockPos(6, 84, 4));
    private static final BlockPos VELOCITY_OUTPUT = new BlockPos(8, 84, 8);
    private static final BlockPos TELEPORT_OUTPUT = new BlockPos(9, 84, 8);
    private ServerPlayer thresholdOwner;
    private ServerPlayer outsider;
    private long thresholdBudget;
    private boolean reopened;
    private ItemStack motionProbe;
    private long motionBudget;

    public HierophanticsAcceptance() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var world = event.getServer().overworld();
            world.setChunkForced(0, 0, true);
            world.getChunk(0, 0);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post event) -> {
            var server = event.getServer();
            int tick = server.getTickCount();
            if (tick != 65 && !(THRESHOLDS && tick >= 66 && tick <= 70) && !(MOTION && tick >= 71 && tick <= 85)) return;
            try {
                var dir = FMLPaths.GAMEDIR.get();
                if (tick == 65) {
                    reopened = Files.exists(dir.resolve("recipient.dat"));
                    thresholdOwner = run(server.overworld(), dir);
                    if (THRESHOLDS || MOTION) return;
                } else if (tick <= 70) {
                    thresholdStep(server.overworld(), tick);
                    if (tick < 70 || MOTION) return;
                } else {
                    motionStep(server.overworld(), tick);
                    if (tick < 85) return;
                }
                if (MANAGEMENT) verifyManagement(server.overworld(), thresholdOwner, outsider, reopened);
                if (!reopened) {
                    var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.overworld().registryAccess());
                    thresholdOwner.saveWithoutId(data);
                    NbtIo.writeCompressed(data.buildResult(), dir.resolve("recipient.dat"));
                }
                Files.writeString(dir.resolve("acceptance-result.txt"), "PASS " + Files.readString(dir.resolve("expected-token.txt")));
                LOG.info(reopened ? "HIEROPHANTICS RESTART PASS" : "HIEROPHANTICS CAPTURE PASS");
            } catch (Throwable failure) {
                LOG.error("HIEROPHANTICS ACCEPTANCE FAIL", failure);
            }
            server.halt(false);
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static TreeList<Iota> cast(ServerPlayer player, String id, boolean success, Iota... args) {
        var world = player.level();
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        var action = registry.getValue(Identifier.parse(id));
        check(action != null, "registered action " + id);
        var image = new CastingImage(TreeList.from(List.of(args)), 0, TreeList.empty(), false, false, 0, Map.of());
        var vm = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND) {
            @Override public void postExecution(CastResult result) {
                super.postExecution(result);
                if (!result.getResolutionType().getSuccess() && success) LOG.error("Unexpected spell result {}", result.getSideEffects());
            }
        });
        var pattern = id.equals("hexcasting:brainsweep")
                ? PatternRegistryManifest.getCanonicalStrokesPerWorld(ResourceKey.create(HexRegistries.ACTION, Identifier.parse(id)),
                        world.getServer().overworld())
                : action.prototype();
        check(pattern != null, "actual canonical pattern exists for " + id);
        var resolution = vm.queueExecuteAndWrapIota(new PatternIota(pattern), world).getResolutionType();
        check(resolution.getSuccess() == success, id + " " + resolution);
        return vm.getImage().getStack();
    }

    private static ServerPlayer player(ServerLevel world, UUID id, String name, Path saved) throws Exception {
        var player = new ServerPlayer(world.getServer(), world, new GameProfile(id, name), ClientInformation.createDefault());
        if (MOTION) {
            var connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            player.connection = new ServerGamePacketListenerImpl(world.getServer(), connection, player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
                @Override public void send(Packet<?> packet, ChannelFutureListener listener) {}
            };
        } else {
            player.connection = FakePlayerFactory.getMinecraft(world).connection;
        }
        player.connection.markClientLoaded();
        if (saved != null && Files.exists(saved)) {
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(),
                    NbtIo.readCompressed(saved, NbtAccounter.unlimitedHeap())));
        }
        player.setPos(5.5, 82, 6.5);
        world.addNewPlayer(player);
        var adv = world.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));
        for (var criteria : adv.value().criteria().keySet()) player.getAdvancements().award(adv, criteria);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.getInventory().setItem(10, ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), FUND, FUND));
        return player;
    }

    private static long media(ServerPlayer player) {
        return HexAPI.instance().findMediaHolder(player.getInventory().getItem(10)).withdrawMedia(-1, true);
    }

    private static Villager villager(ServerLevel world, String name, int level) {
        var villager = EntityTypes.VILLAGER.create(world, EntitySpawnReason.COMMAND);
        villager.setPos(8.5, 82, 6.5);
        villager.setCustomName(Component.literal(name));
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.FLETCHER)).withLevel(level));
        check(world.addFreshEntity(villager), "spawn actual villager");
        return villager;
    }

    private static void sweep(ServerPlayer caster, Mob sacrifice, boolean success) {
        cast(caster, "hexcasting:brainsweep", success, new EntityIota(sacrifice), new Vec3Iota(Vec3.atCenterOf(HEAD)));
    }

    private static MindReferenceIota firstMind(ServerPlayer recipient, int count) {
        var list = (ListIota) cast(recipient, "hierophantics:get_minds", true).getLast();
        check(list.getList().size() == count && list.getList().stream().allMatch(MindReferenceIota.class::isInstance),
                "actual reflection yields embedded minds: " + list.getList());
        return list.getList().stream().map(MindReferenceIota.class::cast).filter(iota -> iota.getName().equals("Ilex")).findFirst().orElseThrow();
    }

    private static void verifyDamage(ServerLevel world, ServerPlayer owner, ServerPlayer outsider, MindReferenceIota mind,
                                     boolean restoring) {
        var output = new BlockPos(5, 82, 4);
        var code = new ListIota(List.of(new PatternIota(HexActions.ESCAPE.value().prototype()),
                new Vec3Iota(Vec3.atCenterOf(output)), new PatternIota(HexActions.CONJURE_BLOCK.value().prototype())));
        if (!restoring) {
            var trigger = cast(owner, "hierophantics:make_damage_trigger", true).getLast();
            check(trigger instanceof TriggerIota, "registered trigger construction returns the native trigger type");
            var before = media(owner);
            cast(owner, "hierophantics:set_mind_hex", true, mind, code);
            cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
            check(media(owner) == before - (MediaConstants.CRYSTAL_UNIT + MediaConstants.SHARD_UNIT) * 3 / 4,
                    "program and trigger each use the original price with the active discount");
            cast(outsider, "hierophantics:set_mind_hex", false, mind, new ListIota(List.of()));
        }
        var bound = cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
        var actual = cast(owner, "hierophantics:get_mind_hex", true, mind).getLast();
        check(bound instanceof TriggerIota trigger && trigger.getTrigger().getKind().equals("damage")
                && actual instanceof ListIota list && list.getList().sameElements(code.getList()),
                "owner reads the original trigger and exact queued spell");

        if (restoring) world.removeBlock(output, false);
        owner.setPos(5.5, 82, 6.5);
        owner.setInvulnerableTime(0);
        var before = media(owner);
        check(owner.hurtServer(world, owner.damageSources().generic(), 2), "actual server damage reached the recipient");
        check(world.getBlockState(output).is(HexBlocks.CONJURED_BLOCK.get())
                && media(owner) == before - (MediaConstants.DUST_UNIT * 3 / 4),
                "one paid native triggered cast created the expected block (state " + world.getBlockState(output)
                        + ", debit " + (before - media(owner)) + ")");
        if (!restoring) {
            cast(owner, "hierophantics:mute_mind", true, mind, new BooleanIota(true));

        }
    }

    private static void verifyAttack(ServerLevel world, ServerPlayer owner, ServerPlayer outsider, boolean restoring) {
        var minds = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        var mind = minds.getList().stream().map(MindReferenceIota.class::cast)
                .filter(value -> value.getName().equals("Ilex II")).findFirst().orElseThrow();
        var output = new BlockPos(6, 84, 4);
        var code = new ListIota(List.of(new PatternIota(HexActions.WRITE.value().prototype()),
                new PatternIota(HexActions.ESCAPE.value().prototype()),
                new Vec3Iota(Vec3.atCenterOf(output)),
                new PatternIota(HexActions.CONJURE_BLOCK.value().prototype())));
        if (!restoring) {
            var trigger = cast(owner, "hierophantics:make_attack_trigger", true).getLast();
            var before = media(owner);
            cast(owner, "hierophantics:set_mind_hex", true, mind, code);
            cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
            check(media(owner) == before - (MediaConstants.CRYSTAL_UNIT + MediaConstants.SHARD_UNIT) * 3 / 4,
                    "native attack program and trigger use the original discounted price");
            cast(outsider, "hierophantics:set_mind_trigger", false, mind,
                    cast(outsider, "hierophantics:make_damage_trigger", true).getLast());
        }
        var bound = cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
        var actual = cast(owner, "hierophantics:get_mind_hex", true, mind).getLast();
        check(bound instanceof TriggerIota trigger && trigger.getTrigger().getKind().equals("attack")
                && actual instanceof ListIota list && list.getList().sameElements(code.getList()),
                "native attack trigger and exact program are retained for the owner");

        var target = EntityTypes.PIG.create(world, EntitySpawnReason.COMMAND);
        target.setPos(6.5, 82, 4.5);
        target.setNoAi(true);
        target.setNoGravity(true);
        check(world.addFreshEntity(target), "spawn an actual attack target");
        var focus = new ItemStack(HexItems.FOCUS.get());
        owner.setItemInHand(InteractionHand.OFF_HAND, focus);
        world.removeBlock(output, false);
        long before = media(owner);
        var outsiderTarget = EntityTypes.PIG.create(world, EntitySpawnReason.COMMAND);
        outsiderTarget.setPos(8.5, 82, 4.5);
        outsiderTarget.setNoAi(true);
        check(world.addFreshEntity(outsiderTarget), "spawn a separate outsider target");
        float outsiderHealth = outsiderTarget.getHealth();
        outsider.attack(outsiderTarget);
        check(outsiderTarget.getHealth() < outsiderHealth && world.getBlockState(output).isAir()
                && media(owner) == before,
                "an outsider's actual attack leaves the owner's trigger idle");
        outsiderTarget.discard();
        float health = target.getHealth();
        owner.attack(target);
        var written = HexAPI.instance().findIotaHolder(focus).readIota();
        check(target.getHealth() < health && world.getBlockState(output).is(HexBlocks.CONJURED_BLOCK.get())
                && media(owner) == before - MediaConstants.DUST_UNIT * 3 / 4
                && written instanceof EntityIota entity && entity.getEntity(world) == target,
                "one native owner attack sends its victim to exactly one paid spell (health " + health + " to "
                        + target.getHealth() + ", state " + world.getBlockState(output) + ", debit " + (before - media(owner))
                        + ", written " + written + ")");
        target.discard();
    }

    private ServerPlayer run(ServerLevel world, Path profile) throws Exception {
        var save = profile.resolve("recipient.dat");
        boolean restoring = Files.exists(save);
        var recipient = player(world, RECIPIENT, "Recipient", save);
        var donor = player(world, CASTER, "Caster", null);
        if (GUIDES) verifyGuides(world, donor);
        outsider = donor;
        donor.setPos(7.5, 82, 5.5);
        var bed = Hierophantics.BED.get();
        var recipe = ResourceKey.create(Registries.RECIPE, Identifier.parse("hierophantics:flay_bed"));
        check(world.getServer().getRecipeManager().byKey(recipe).isPresent(), "native bed recipe available");

        if (restoring) {
            check(world.getBlockState(HEAD).is(bed) && world.getBlockState(FOOT).is(bed), "both actual bed halves saved");
            var reference = firstMind(recipient, 2 + (TYPED ? 1 : 0) + (WORLD_TRIGGERS ? 3 : 0)
                    + (THRESHOLDS ? THRESHOLD_MINDS.size() : 0) + (MOTION ? 2 : 0));
            if (MANAGEMENT) restoreDisabledMinds(recipient, reference);
            var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
            check(reference.equals(HexAPI.instance().findIotaHolder(chest.getItem(0)).readIota()),
                    "world ledger and persisted focus agree on recipient and named mind");
            check(recipient.hasEffect(Hierophantics.DISCOUNT) && recipient.getAttributeValue(HexAttributes.MEDIA_CONSUMPTION_MODIFIER) == 0.75,
                    "native Allay duration and real media attribute survive recipient reload");
            if (TYPED) check(typedDamage(recipient).getTrigger().getDamageType().equals("magic"),
                    "last accepted damage type survives a clean save and restart");
            verifyDamage(world, recipient, donor, reference, true);
            if (Boolean.getBoolean("hierophantics.attack")) verifyAttack(world, recipient, donor, true);
            if (TYPED) verifyTypedDamage(world, recipient, donor, true);
            if (WORLD_TRIGGERS) verifyWorldTriggers(world, recipient, donor, true);
        } else {
            world.setBlockAndUpdate(HEAD.below(), Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(FOOT.below(), Blocks.STONE.defaultBlockState());
            var state = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            world.setBlockAndUpdate(FOOT, state.setValue(BedBlock.PART, BedPart.FOOT));
            world.setBlockAndUpdate(HEAD, state.setValue(BedBlock.PART, BedPart.HEAD));

            world.getBlockState(FOOT).useWithoutItem(world, recipient, new BlockHitResult(Vec3.atCenterOf(FOOT), Direction.UP, FOOT, false));
            check(recipient.isSleeping() && recipient.getSleepingPos().orElseThrow().equals(HEAD)
                    && recipient.getRespawnConfig() == null, "native bed interaction sleeps in the head without changing spawn");
            check(world.getBlockState(FOOT).getAnalogOutputSignal(world, FOOT, Direction.NORTH) == 15,
                    "foot comparator observes the actual sleeping player");

            var novice = villager(world, "Novice", 1);
            sweep(donor, novice, false);
            check(!BrainsweepData.isBrainswept(novice) && media(donor) == FUND, "an ineligible villager is preserved and media stays intact");
            var advancement = world.getServer().getAdvancements().get(Identifier.parse("hierophantics:aab_embed_mind"));
            if (EMBEDDING_ADVANCEMENT) {
                check(advancement != null && !recipient.getAdvancements().getOrStartProgress(advancement).isDone()
                                && !playerSleepPageVisible(recipient),
                        "original embedding advancement begins locked and the denied sacrifice leaves it locked");
            }
            novice.discard();
            var apprentice = villager(world, "Ilex", 2);
            sweep(donor, apprentice, true);
            check(BrainsweepData.isBrainswept(apprentice) && media(donor) == FUND - 1_000_000,
                    "registered base brainsweep claims one eligible mind for original price");
            if (EMBEDDING_ADVANCEMENT) {
                check(recipient.getAdvancements().getOrStartProgress(advancement).isDone()
                        && !donor.getAdvancements().getOrStartProgress(advancement).isDone()
                        && playerSleepPageVisible(recipient) == !PLAYER_SLEEP_DISABLED
                        && !playerSleepPageVisible(donor),
                        "a successful villager sacrifice grants the original advancement to the sleeping recipient");
                recipient.getAdvancements().revoke(advancement, "embed_mind");
            }
            apprentice.discard();
            var mind = firstMind(recipient, 1);
            check(mind.getHost().equals(RECIPIENT) && mind.getName().equals("Ilex"), "reflection preserves the named donor and sleeping owner");

            var allay = EntityTypes.ALLAY.create(world, EntitySpawnReason.COMMAND);
            allay.setPos(8.5, 82, 6.5);
            check(world.addFreshEntity(allay), "spawn actual Allay");
            sweep(donor, allay, true);
            check(BrainsweepData.isBrainswept(allay) && media(donor) == FUND - 1_250_000
                    && recipient.getEffect(Hierophantics.DISCOUNT).getDuration() == 6000,
                    "native Allay brainsweep applies original duration and price");
            if (EMBEDDING_ADVANCEMENT) {
                check(recipient.getAdvancements().getOrStartProgress(advancement).isDone()
                        && !donor.getAdvancements().getOrStartProgress(advancement).isDone(),
                        "a successful Allay sacrifice grants the same advancement to the recipient");
            }
            allay.discard();

            recipient.stopSleeping();
            recipient.setPos(5.5, 82, 6.5);
            donor.setPos(7.5, 82, 5.5);
            world.getBlockState(FOOT).useWithoutItem(world, recipient,
                    new BlockHitResult(Vec3.atCenterOf(FOOT), Direction.UP, FOOT, false));
            var second = villager(world, "Ilex", 2);
            sweep(recipient, second, true);
            check(media(recipient) == FUND - 750_000 && BrainsweepData.isBrainswept(second),
                    "the effective native attribute discounts a real subsequent spell by one quarter");
            second.discard();
            firstMind(recipient, 2);
            var names = ((ListIota) cast(recipient, "hierophantics:get_minds", true).getLast()).getList();
            check(names.stream().anyMatch(value -> value instanceof MindReferenceIota m && m.getName().equals("Ilex II")),
                    "original duplicate naming gains its Roman suffix");
            if (TYPED) {
                var third = villager(world, "Ilex", 2);
                sweep(recipient, third, true);
                check(BrainsweepData.isBrainswept(third), "acquire a third real embedded mind for typed damage");
                third.discard();
                firstMind(recipient, 3);
            }
            if (WORLD_TRIGGERS) {
                for (String name : List.of("Harvest", "Toss", "Leap")) {
                    var additional = villager(world, name, 2);
                    sweep(recipient, additional, true);
                    check(BrainsweepData.isBrainswept(additional), "acquire the real " + name + " mind");
                    additional.discard();
                }
            }
            if (THRESHOLDS) {
                for (String name : THRESHOLD_MINDS) {
                    var extra = villager(world, name, 2);
                    sweep(recipient, extra, true);
                    check(BrainsweepData.isBrainswept(extra), "acquire the real " + name + " threshold mind");
                    extra.discard();
                }
            }
            if (MOTION) {
                for (String name : List.of("Pace", "Rift")) {
                    var extra = villager(world, name, 2);
                    sweep(recipient, extra, true);
                    check(BrainsweepData.isBrainswept(extra), "acquire the real " + name + " motion mind");
                    extra.discard();
                }
            }

            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(mind, false), "real native focus stores the mind reference");
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(buffer, focus);
                var decoded = ItemStack.STREAM_CODEC.decode(buffer);
                check(mind.equals(HexAPI.instance().findIotaHolder(decoded).readIota()), "native focus wire round trip keeps the mind owner");
            } finally {
                buffer.release();
            }
            world.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
            ((ChestBlockEntity) world.getBlockEntity(CHEST)).setItem(0, focus);
            recipient.stopSleeping();
            verifyDamage(world, recipient, donor, mind, false);
            if (Boolean.getBoolean("hierophantics.attack")) verifyAttack(world, recipient, donor, false);
            if (TYPED) verifyTypedDamage(world, recipient, donor, false);
            if (WORLD_TRIGGERS) verifyWorldTriggers(world, recipient, donor, false);
        }
        if (THRESHOLDS) configureThresholds(world, recipient, restoring);
        if (MOTION) configureMotion(world, recipient, restoring);
        return recipient;
    }

    private static boolean playerSleepPageVisible(ServerPlayer player) {
        var manager = BookDataManager.get();
        manager.tryBuildBooks(player.level());
        var book = manager.getBook(Identifier.parse("hexcasting:thehexbook"));
        var entry = book.getEntry(Identifier.parse("hexcasting:patterns/spells/hierophantics_villager_sleep"));
        check(!book.hasBuildFailed() && entry != null && entry.getPages().size() == 3
                && entry.getPageNumberForId("hierophantics:villager_sleep") == 1,
                "the original spell and third conditional page load in the native book");
        var page = entry.getPages().get(2);
        return page.getCondition().test(new BookConditionPageContext(book, page), player);
    }

    private static void restoreDisabledMinds(ServerPlayer owner, MindReferenceIota reference) {
        cast(owner, "hierophantics:get_mind_trigger", false, reference);
        cast(owner, "hierophantics:free_mind", false, reference);
        var count = ((ListIota) cast(owner, "hierophantics:get_minds", true).getLast()).getList().size();
        long fee = count * MediaConstants.DUST_UNIT * 3 / 4;
        var inventory = owner.getInventory();
        var reserve = inventory.getItem(10);
        var overcast = owner.level().getServer().getAdvancements().get(Identifier.parse("hexcasting:y_u_no_cast_angy"));
        for (var criterion : overcast.value().criteria().keySet()) owner.getAdvancements().revoke(overcast, criterion);
        inventory.setItem(10, ItemStack.EMPTY);
        cast(owner, "hierophantics:reenable_minds", false);
        cast(owner, "hierophantics:get_mind_trigger", false, reference);
        inventory.setItem(10, reserve);
        long before = media(owner);
        cast(owner, "hierophantics:reenable_minds", true);
        check(media(owner) == before - fee, "reenabling charges the original per-mind price with the native discount");
        cast(owner, "hierophantics:reenable_minds", true);
        check(media(owner) == before - fee, "an already enabled ledger is free to reenable");
    }

    private static void verifyManagement(ServerLevel world, ServerPlayer owner, ServerPlayer outsider, boolean restoring)
            throws CommandSyntaxException {
        var before = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        if (restoring) {
            var reference = (MindReferenceIota) before.getList().getFirst();
            cast(outsider, "hierophantics:get_mind_trigger", true, reference);
            owner.die(owner.damageSources().generic());
            cast(outsider, "hierophantics:get_mind_trigger", false, reference);
            System.out.println("HIEROPHANTICS MIND MANAGEMENT PASS");
            return;
        }
        var dispatcher = world.getServer().getCommands().getDispatcher();
        var operator = world.getServer().createCommandSourceStack().withEntity(owner);
        try {
            dispatcher.execute("hierophantics addMind @s",
                    operator.withPermission(LevelBasedPermissionSet.forLevel(PermissionLevel.ALL)));
            throw new AssertionError("unprivileged command added a mind");
        } catch (CommandSyntaxException expected) {
            check(dispatcher.getRoot().getChild("hierophantics") != null, "admin command is registered and gated");
        }
        check(dispatcher.execute("hierophantics addMind @s", operator) == 1, "the authorized command adds one mind");
        var augmented = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        var spare = augmented.getList().stream().map(MindReferenceIota.class::cast)
                .filter(candidate -> !before.getList().contains(candidate)).findFirst().orElseThrow();
        cast(outsider, "hierophantics:free_mind", false, spare);
        long remaining = media(owner);
        cast(owner, "hierophantics:free_mind", true, spare);
        cast(owner, "hierophantics:get_mind_trigger", false, spare);
        var reflected = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        check(reflected.getList().sameElements(before.getList()) && media(owner) == remaining,
                "the owner releases only the selected mind for free and the old reference stops working");
        check(dispatcher.execute("hierophantics disable @s", operator) == 1
                && dispatcher.execute("hierophantics disable @s", operator) == 0, "the admin command disables the owner exactly once");
        cast(owner, "hierophantics:get_mind_trigger", false, reflected.getList().getFirst());
        System.out.println("HIEROPHANTICS MIND MANAGEMENT PASS");
    }

    private static void configureThresholds(ServerLevel world, ServerPlayer owner, boolean restoring) {
        var minds = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        for (int index = 0; index < THRESHOLD_KINDS.size(); index++) {
            String kind = THRESHOLD_KINDS.get(index);
            String name = THRESHOLD_MINDS.get(index);
            var output = THRESHOLD_OUTPUTS.get(index);
            var mind = minds.getList().stream().map(MindReferenceIota.class::cast)
                    .filter(value -> value.getName().equals(name)).findFirst().orElseThrow();
            double cutoff = index < 2 ? 5 : 10;
            if (!restoring) {
                var trigger = cast(owner, "hierophantics:make_" + kind + "_trigger", true, new DoubleIota(cutoff)).getLast();
                if (kind.equals("hunger")) trigger = cast(owner, "hierophantics:invert_trigger", true, trigger).getLast();
                var code = new ListIota(List.of(new PatternIota(HexActions.ESCAPE.value().prototype()),
                        new Vec3Iota(Vec3.atCenterOf(output)), new PatternIota(HexActions.CONJURE_BLOCK.value().prototype())));
                cast(owner, "hierophantics:set_mind_hex", true, mind, code);
                cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
            }
            var trigger = (TriggerIota) cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
            check(trigger.getTrigger().getThreshold() == cutoff && trigger.getTrigger().getKind().equals(kind)
                    && trigger.getTrigger().getInverted() == kind.equals("hunger"), "the stored " + kind + " threshold matches");
            world.removeBlock(output, false);
        }
        cast(owner, "hierophantics:make_health_trigger", false, new DoubleIota(-1));
        var ordinary = cast(owner, "hierophantics:make_damage_trigger", true).getLast();
        cast(owner, "hierophantics:invert_trigger", false, ordinary);
        owner.setNoGravity(true);
        owner.setHealth(5);
        owner.setAirSupply(150);
        owner.getFoodData().setFoodLevel(10);
        owner.fallDistance = 10;
    }

    private void thresholdStep(ServerLevel world, int tick) {
        if (tick == 66) {
            thresholdBudget = media(thresholdOwner);
            check(THRESHOLD_OUTPUTS.stream().allMatch(pos -> world.getBlockState(pos).isAir()),
                    "first sample at the cutoff does not run a threshold mind");
            thresholdOwner.setHealth(4);
            thresholdOwner.setAirSupply(30);
            thresholdOwner.getFoodData().setFoodLevel(11);
            thresholdOwner.fallDistance = 12;
        } else if (tick == 67) {
            check(THRESHOLD_OUTPUTS.stream().allMatch(pos -> world.getBlockState(pos).is(HexBlocks.CONJURED_BLOCK.get())),
                    "health, breath, inverted hunger, and fall each fire at the strict crossing");
            check(media(thresholdOwner) == thresholdBudget - 4 * MediaConstants.DUST_UNIT * 3 / 4,
                    "four threshold programs each pay for one discounted cast");
            for (var pos : THRESHOLD_OUTPUTS) world.removeBlock(pos, false);
        } else if (tick == 70) {
            check(THRESHOLD_OUTPUTS.stream().allMatch(pos -> world.getBlockState(pos).isAir())
                    && media(thresholdOwner) == thresholdBudget - 4 * MediaConstants.DUST_UNIT * 3 / 4,
                    "staying beyond the cutoff does not repeat a threshold event");
            System.out.println("HIEROPHANTICS THRESHOLDS PASS");
        }
    }

    private void configureMotion(ServerLevel world, ServerPlayer owner, boolean restoring) {
        var minds = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        for (String kind : List.of("velocity", "teleport")) {
            boolean velocity = kind.equals("velocity");
            String name = velocity ? "Pace" : "Rift";
            var output = velocity ? VELOCITY_OUTPUT : TELEPORT_OUTPUT;
            var mind = minds.getList().stream().map(MindReferenceIota.class::cast)
                    .filter(m -> m.getName().equals(name)).findFirst().orElseThrow();
            if (!restoring) {
                var trigger = velocity
                        ? cast(owner, "hierophantics:make_velocity_trigger", true, new DoubleIota(0.5)).getLast()
                        : cast(owner, "hierophantics:make_teleport_trigger", true).getLast();
                var code = new ArrayList<Iota>();
                if (velocity) code.add(new PatternIota(HexActions.STACK_LEN.value().prototype()));
                code.add(new PatternIota(HexActions.WRITE.value().prototype()));
                code.add(new PatternIota(HexActions.ESCAPE.value().prototype()));
                code.add(new Vec3Iota(Vec3.atCenterOf(output)));
                code.add(new PatternIota(HexActions.CONJURE_BLOCK.value().prototype()));
                cast(owner, "hierophantics:set_mind_hex", true, mind, new ListIota(code));
                cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
            }
            var trigger = (TriggerIota) cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
            check(trigger.getTrigger().getKind().equals(kind) && trigger.getTrigger().getThreshold() == (velocity ? 0.5 : -1),
                    "the saved " + kind + " trigger retains its parameters");
            world.removeBlock(output, false);
        }
        motionProbe = new ItemStack(HexItems.FOCUS.get());
        owner.setItemInHand(InteractionHand.OFF_HAND, motionProbe);
        owner.setNoGravity(true);
        owner.setDeltaMovement(Vec3.ZERO);
    }

    private void motionStep(ServerLevel world, int tick) {
        var probe = HexAPI.instance().findIotaHolder(motionProbe);
        if (tick == 74) {
            thresholdOwner.setDeltaMovement(Vec3.ZERO);
            thresholdOwner.setPos(5.5, 82, 6.5);
        } else if (tick == 78) {
            motionBudget = media(thresholdOwner);
            thresholdOwner.setPos(6.5, 82, 6.5);
        } else if (tick == 81) {
            check(world.getBlockState(VELOCITY_OUTPUT).is(HexBlocks.CONJURED_BLOCK.get())
                    && world.getBlockState(TELEPORT_OUTPUT).isAir()
                    && probe.readIota() instanceof DoubleIota count && count.getDouble() == 0
                    && media(thresholdOwner) == motionBudget - MediaConstants.DUST_UNIT * 3 / 4,
                    "a one-block native motion sample fires the velocity program without a teleport argument");
            world.removeBlock(VELOCITY_OUTPUT, false);
            thresholdOwner.teleportTo(9.5, 82, 6.5);
        } else if (tick == 85) {
            check(world.getBlockState(VELOCITY_OUTPUT).isAir()
                    && world.getBlockState(TELEPORT_OUTPUT).is(HexBlocks.CONJURED_BLOCK.get())
                    && probe.readIota() instanceof Vec3Iota offset && offset.getVec3().equals(new Vec3(3, 0, 0))
                    && media(thresholdOwner) == motionBudget - 2 * MediaConstants.DUST_UNIT * 3 / 4,
                    "a single three-block teleport supplies the native displacement and skips velocity"
                            + " (position " + thresholdOwner.position() + ", velocity block " + world.getBlockState(VELOCITY_OUTPUT)
                            + ", teleport block " + world.getBlockState(TELEPORT_OUTPUT) + ", output " + probe.readIota()
                            + ", debit " + (motionBudget - media(thresholdOwner)) + ")");
            System.out.println("HIEROPHANTICS MOTION PASS");
        }
    }

    private static TriggerIota typedDamage(ServerPlayer player) {
        return (TriggerIota) cast(player, "hierophantics:make_damage_type_trigger", true).getLast();
    }

    private static void verifyTypedDamage(ServerLevel world, ServerPlayer owner, ServerPlayer outsider, boolean restoring) {
        var minds = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        var mind = minds.getList().stream().map(MindReferenceIota.class::cast)
                .filter(value -> value.getName().equals("Ilex III")).findFirst().orElseThrow();
        var output = new BlockPos(5, 84, 7);
        if (!restoring) {
            check(typedDamage(outsider).getTrigger().getKind().equals("damage"),
                    "reflection with no prior damage falls back to the ordinary damage trigger");
            damage(world, owner, owner.damageSources().magic(), 3);
            var trigger = typedDamage(owner);
            check(trigger.getTrigger().getKind().equals("damage_typed")
                    && trigger.getTrigger().getDamageType().equals("magic"), "reflection attunes to the observed magic damage");
            var code = new ListIota(List.of(new PatternIota(HexActions.ESCAPE.value().prototype()),
                    new Vec3Iota(Vec3.atCenterOf(output)), new PatternIota(HexActions.CONJURE_BLOCK.value().prototype())));
            cast(owner, "hierophantics:set_mind_hex", true, mind, code);
            cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
        }
        var bound = (TriggerIota) cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
        check(bound.getTrigger().getKind().equals("damage_typed") && bound.getTrigger().getDamageType().equals("magic"),
                "the ledger retains the exact native typed trigger");
        world.removeBlock(output, false);
        long before = media(owner);
        damage(world, owner, owner.damageSources().fall(), 4);
        check(world.getBlockState(output).isAir() && typedDamage(owner).getTrigger().getDamageType().equals("fall"),
                "fall damage updates the next reflection and leaves the existing magic trigger idle");
        damage(world, owner, owner.damageSources().magic(), 5);
        check(world.getBlockState(output).is(HexBlocks.CONJURED_BLOCK.get())
                && media(owner) == before - MediaConstants.DUST_UNIT * 3 / 4
                && typedDamage(owner).getTrigger().getDamageType().equals("magic"),
                "matching damage fires one paid cast and restores the magic type for the next reflection");
        System.out.println("HIEROPHANTICS TYPED DAMAGE PASS");
    }

    private static void damage(ServerLevel world, ServerPlayer owner, net.minecraft.world.damagesource.DamageSource source,
                               float amount) {
        owner.setHealth(owner.getMaxHealth());
        owner.setInvulnerableTime(0);
        check(owner.hurtServer(world, source, amount), "native damage accepted: " + source.getMsgId());
    }

    private static void verifyWorldTriggers(ServerLevel world, ServerPlayer owner, ServerPlayer outsider, boolean restoring) {
        var minds = (ListIota) cast(owner, "hierophantics:get_minds", true).getLast();
        var broken = new BlockPos(6, 82, 8);
        var breakOutput = new BlockPos(6, 85, 6);
        var dropOutput = breakOutput.east();
        var jumpOutput = breakOutput.west();
        var outputs = Map.of("break", breakOutput, "drop", dropOutput, "jump", jumpOutput);
        var names = Map.of("break", "Harvest", "drop", "Toss", "jump", "Leap");
        for (String kind : List.of("break", "drop", "jump")) {
            var mind = minds.getList().stream().map(MindReferenceIota.class::cast)
                    .filter(value -> value.getName().equals(names.get(kind))).findFirst().orElseThrow();
            var instructions = new ArrayList<Iota>();
            if (kind.equals("jump")) instructions.add(new PatternIota(HexActions.STACK_LEN.value().prototype()));
            instructions.add(new PatternIota(HexActions.WRITE.value().prototype()));
            instructions.add(new PatternIota(HexActions.ESCAPE.value().prototype()));
            instructions.add(new Vec3Iota(Vec3.atCenterOf(outputs.get(kind))));
            instructions.add(new PatternIota(HexActions.CONJURE_BLOCK.value().prototype()));
            var code = new ListIota(instructions);
            if (!restoring) {
                var trigger = cast(owner, "hierophantics:make_" + kind + "_trigger", true).getLast();
                cast(owner, "hierophantics:set_mind_hex", true, mind, code);
                cast(owner, "hierophantics:set_mind_trigger", true, mind, trigger);
            }
            var bound = (TriggerIota) cast(owner, "hierophantics:get_mind_trigger", true, mind).getLast();
            check(bound.getTrigger().getKind().equals(kind), "owner reads the exact " + kind + " trigger");
            world.removeBlock(outputs.get(kind), false);
        }

        var probe = new ItemStack(HexItems.FOCUS.get());
        owner.setItemInHand(InteractionHand.OFF_HAND, probe);
        var holder = HexAPI.instance().findIotaHolder(probe);
        long before = media(owner);
        outsider.jumpFromGround();
        check(world.getBlockState(jumpOutput).isAir() && media(owner) == before, "an outsider's jump leaves the owner’s mind idle");

        var pick = new ItemStack(Items.IRON_PICKAXE);
        owner.setItemInHand(InteractionHand.MAIN_HAND, pick);
        world.setBlockAndUpdate(broken, Blocks.STONE.defaultBlockState());
        check(owner.gameMode.destroyBlock(broken)
                && world.getBlockState(breakOutput).is(HexBlocks.CONJURED_BLOCK.get())
                && holder.readIota() instanceof Vec3Iota position && position.getVec3().equals(Vec3.atCenterOf(broken)),
                "actual survival block break passes the broken block center to the paid program");

        owner.drop(new ItemStack(Items.COBBLESTONE), false, Prediction.SERVER_ONLY);
        check(world.getBlockState(dropOutput).isAir(), "involuntary item loss leaves the drop trigger idle");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
        owner.drop(false);
        var drop = holder.readIota();
        check(owner.getMainHandItem().getCount() == 1 && world.getBlockState(dropOutput).is(HexBlocks.CONJURED_BLOCK.get())
                && drop instanceof EntityIota entity && entity.getEntity(world) instanceof ItemEntity item && item.getItem().is(Items.STICK),
                "actual hand drop sends the spawned item entity to the paid program");

        owner.jumpFromGround();
        check(world.getBlockState(jumpOutput).is(HexBlocks.CONJURED_BLOCK.get())
                && holder.readIota() instanceof DoubleIota count && count.getDouble() == 0
                && media(owner) == before - 3 * MediaConstants.DUST_UNIT * 3 / 4,
                "owner jump starts with no arguments and all three events consume one discounted cast each");
        System.out.println("HIEROPHANTICS WORLD TRIGGERS PASS");
    }

    private static void verifyGuides(ServerLevel world, ServerPlayer reader) throws Exception {
        var manager = BookDataManager.get();
        manager.tryBuildBooks(world);
        var book = manager.getBook(Identifier.parse("hexcasting:thehexbook"));
        var overview = book.getEntry(Identifier.parse("hexcasting:greatwork/hierophantics_hierophantics"));
        var allay = book.getEntry(Identifier.parse("hexcasting:greatwork/hierophantics_allay_imbuement"));
        var bed = book.getEntry(Identifier.parse("hexcasting:items/hierophantics_imbuement_bed"));
        var handling = book.getEntry(Identifier.parse("hexcasting:patterns/hierophantics_mind_handling"));
        var triggers = book.getEntry(Identifier.parse("hexcasting:patterns/hierophantics_triggers"));
        check(!book.hasBuildFailed() && overview != null && overview.getPages().size() == 6
                && allay != null && allay.getPages().size() == 3
                && bed != null && bed.getPages().size() == 3
                && handling != null && handling.getPages().size() == 10
                && handling.getPageNumberForId("hierophantics:set_mind_trigger") == 6
                && handling.getPageNumberForId("hierophantics:free_mind") == 9
                && triggers != null && triggers.getPages().size() == 15
                && triggers.getPageNumberForId("hierophantics:make_jump_trigger") == 12
                && triggers.getPageNumberForId("hierophantics:make_teleport_trigger") == 13
                && triggers.getPageNumberForId("hierophantics:invert_trigger") == 14,
                "the native book loads both restored entries, recipe pages, and existing trigger anchors");
        var recipe = Identifier.parse("hierophantics:brainsweep/activate_flay_bed_allay");
        var recipePage = BookPage.CODEC.encodeStart(JsonOps.INSTANCE, allay.getPages().get(1)).getOrThrow().getAsJsonObject();
        check(recipePage.get("type").getAsString().equals("hexcasting:brainsweep")
                && recipePage.get("recipe").getAsString().equals(recipe.toString())
                && world.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, recipe)).isPresent(),
            "the middle native page resolves the actual Allay bed brainsweep recipe");
        var advancement = world.getServer().getAdvancements().get(Identifier.parse("hexcasting:enlightenment"));
        for (var criterion : advancement.value().criteria().keySet()) reader.getAdvancements().revoke(advancement, criterion);
        verifyAllayVisibility(book, overview, allay, reader, false);
        for (var criterion : advancement.value().criteria().keySet()) reader.getAdvancements().award(advancement, criterion);
        verifyAllayVisibility(book, overview, allay, reader, true);
        check(book.getEntry(Identifier.parse("hexcasting:greatwork/quenching_allays")) != null
                && Hierophantics.class.getResource("/assets/hierophantics/textures/mob_effect/media_discount.png") != null,
            "the authored texture and base Allay chapter are available");
        for (var locale : List.of("en_us", "zh_cn", "ru_ru")) {
            try (var stream = Hierophantics.class.getResourceAsStream("/assets/hierophantics/lang/" + locale + ".json");
                 var translations = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                var fields = JsonParser.parseReader(translations).getAsJsonObject();
                var prefix = "guide.hierophantics.greatwork.allay_imbuement.";
                check(fields.has("hierophantics.page.allay_imbuement.title")
                        && fields.get(prefix + "0.text").getAsString().contains("/greatwork/quenching_allays")
                        && fields.get(prefix + "1.text").getAsString().contains("/greatwork/hierophantics_hierophantics")
                        && fields.has(prefix + "2.text")
                        && fields.get("guide.hierophantics.greatwork.hierophantics.5.text").getAsString()
                        .contains("/greatwork/hierophantics_allay_imbuement"),
                    "the active Allay fields and links are supplied in " + locale);
            }
        }
        System.out.println("HIEROPHANTICS GUIDE PASS");
    }

    private static void verifyAllayVisibility(Book book, BookEntry overview, BookEntry allay,
                                              ServerPlayer player, boolean enlightened) {
        var ending = overview.getPages().getLast();
        check(allay.getCondition().test(BookConditionContext.of(book, allay), player) == enlightened
                && ending.getCondition().test(BookConditionContext.of(book, ending), player) == enlightened
                && allay.getPages().stream().allMatch(page ->
                    page.getCondition().test(BookConditionContext.of(book, page), player) == enlightened),
            "the new pages follow Enlightenment independently of the separate sleep spell option");
    }
}
