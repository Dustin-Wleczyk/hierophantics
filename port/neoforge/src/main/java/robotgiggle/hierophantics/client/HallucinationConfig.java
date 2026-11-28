package robotgiggle.hierophantics.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HallucinationConfig {
    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.DoubleValue EMERALD_BASE;
    static final ModConfigSpec.DoubleValue EMERALD_MAX;
    static final ModConfigSpec.DoubleValue MEDIA;
    static final ModConfigSpec.DoubleValue VILLAGER_BASE;
    static final ModConfigSpec.DoubleValue VILLAGER_MAX;
    static final ModConfigSpec.DoubleValue ALLAY;
    static final ModConfigSpec.IntValue COOLDOWN;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("itemHallucinations");
        EMERALD_BASE = builder.defineInRange("baseEmeraldRate", 0.001, 0, 1);
        EMERALD_MAX = builder.defineInRange("maxEmeraldRate", 0.1, 0, 1);
        MEDIA = builder.defineInRange("mediaRate", 0.1, 0, 1);
        builder.pop();
        builder.push("audioHallucinations");
        VILLAGER_BASE = builder.defineInRange("baseVillagerRate", 0.0002, 0, 1);
        VILLAGER_MAX = builder.defineInRange("maxVillagerRate", 0.004, 0, 1);
        ALLAY = builder.defineInRange("allayRate", 0.004, 0, 1);
        COOLDOWN = builder.defineInRange("cooldown", 70, 0, Integer.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private HallucinationConfig() {}
}
