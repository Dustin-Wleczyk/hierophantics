package robotgiggle.hierophantics.client;

import at.petrak.hexcasting.common.lib.HexBlocks;
import at.petrak.hexcasting.common.lib.HexItems;
import java.time.LocalDate;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import robotgiggle.hierophantics.HallucinationPacket;
import robotgiggle.hierophantics.Hierophantics;

@Mod(value = "hierophantics", dist = Dist.CLIENT)
@EventBusSubscriber(modid = "hierophantics", value = Dist.CLIENT)
public final class HallucinationClient {
    private static final Item[] FISH = {Items.COD, Items.SALMON, Items.PUFFERFISH, Items.TROPICAL_FISH};
    private static int minds;
    private static long ticks;
    private static long boostUntil;
    private static int cooldown = 70;
    private static boolean aprilFools;

    public HallucinationClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, HallucinationConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(HallucinationPacket.TYPE, (packet, context) -> context.enqueueWork(() -> {
            minds = Math.max(0, packet.minds());
            if (Double.isFinite(packet.boost()) && packet.boost() > 0) {
                boostUntil = ticks + (int) (2000 * packet.boost());
            }
        }));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        minds = 0;
        ticks = 0;
        boostUntil = 0;
        cooldown = 70;
    }

    static double scaling() {
        return Math.max((boostUntil - ticks) / 2000.0, 0.3);
    }

    public static ItemStack appearance(ItemStack original) {
        var player = Minecraft.getInstance().player;
        if (player == null || original.isEmpty() || !HallucinationConfig.SPEC.isLoaded()) return original;
        var hash = original.hashCode();
        var slice = (int) (ticks / (180 + hash % 40));
        var roll = Math.abs((hash + slice * (150 + hash % 300)) % 10000);
        boolean block = original.getItem() instanceof BlockItem;
        double emerald = Math.min(HallucinationConfig.EMERALD_BASE.get() * minds * scaling(),
            HallucinationConfig.EMERALD_MAX.get());
        if (roll < emerald * 10000) {
            var item = aprilFools ? FISH[roll % FISH.length] : block ? Items.EMERALD_BLOCK : Items.EMERALD;
            return new ItemStack(item, original.getCount());
        }
        if (!player.hasEffect(Hierophantics.DISCOUNT) || roll <= (1 - HallucinationConfig.MEDIA.get()) * 10000) {
            return original;
        }
        Item item;
        if (aprilFools) item = FISH[roll % FISH.length];
        else if (block) {
            item = switch (roll % 3) {
                case 0 -> Items.AMETHYST_BLOCK;
                case 1 -> Items.BUDDING_AMETHYST;
                default -> HexBlocks.QUENCHED_ALLAY.get().asItem();
            };
        } else if (original.is(ItemTags.SWORDS) || original.is(ItemTags.AXES)
            || original.is(ItemTags.PICKAXES) || original.is(ItemTags.SHOVELS) || original.is(ItemTags.HOES)
            || original.getItem() instanceof at.petrak.hexcasting.common.items.ItemStaff) {
            item = HexItems.STAFF_QUENCHED.get();
        } else {
            item = switch (roll % 4) {
                case 0 -> HexItems.AMETHYST_DUST.get();
                case 1 -> Items.AMETHYST_SHARD;
                case 2 -> HexItems.CHARGED_AMETHYST.get();
                default -> HexItems.QUENCHED_SHARD.get();
            };
        }
        return new ItemStack(item, original.getCount());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || client.level == null || client.isPaused() || !HallucinationConfig.SPEC.isLoaded()) return;
        if (ticks++ % 1200 == 0) {
            var date = LocalDate.now();
            aprilFools = date.getMonthValue() == 4 && date.getDayOfMonth() == 1;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        var random = player.getRandom();
        double chance = Math.min(HallucinationConfig.VILLAGER_BASE.get() * minds * scaling(),
            HallucinationConfig.VILLAGER_MAX.get());
        if (random.nextDouble() < chance) {
            var position = player.position().add(source(random, 3.5));
            client.level.playLocalSound(position.x, position.y, position.z,
                aprilFools ? SoundEvents.SALMON_FLOP : SoundEvents.VILLAGER_AMBIENT,
                SoundSource.PLAYERS, aprilFools ? 0.8f : 0.5f, 1f, true);
        } else if (random.nextDouble() < HallucinationConfig.ALLAY.get() && player.hasEffect(Hierophantics.DISCOUNT)) {
            var position = player.position().add(source(random, 3));
            boolean chime = !aprilFools && random.nextDouble() < 0.5;
            var sound = aprilFools ? SoundEvents.SALMON_FLOP
                : chime ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
            client.level.playLocalSound(position.x, position.y, position.z, sound, SoundSource.PLAYERS,
                aprilFools ? 0.8f : chime ? 1f : 0.3f, chime ? 0.5f + random.nextFloat() * 1.2f : 1f, true);
        } else {
            return;
        }
        cooldown = HallucinationConfig.COOLDOWN.get();
    }

    private static Vec3 source(RandomSource random, double minimum) {
        var radius = minimum + random.nextDouble() * 2.5;
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(radius);
    }
}
