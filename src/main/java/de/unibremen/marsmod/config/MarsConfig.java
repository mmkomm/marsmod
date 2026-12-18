package de.unibremen.marsmod.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of the mod, in config/marsmod-common.toml. They can be changed without a new build. */
public final class MarsConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue GRAVITY;
    public static final ModConfigSpec.DoubleValue JUMP_HEIGHT;
    public static final ModConfigSpec.DoubleValue SOLAR_POWER;
    public static final ModConfigSpec.DoubleValue BATTERY_MINUTES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("mars");
        GRAVITY = builder
                .comment("Gravity on Mars, as a fraction of the gravity on Earth (real Mars: 0.38).",
                        "It applies to players and other living beings on Mars: jumps are higher and falls are slower.",
                        "Fall damage is reduced in the same proportion: a fall on Mars hurts like a fall on Earth",
                        "from this fraction of the height. A change applies when an entity next enters Mars or the world is loaded.")
                .defineInRange("gravity", 0.38, 0.05, 1.0);
        JUMP_HEIGHT = builder
                .comment("How high players and other living beings jump on Mars, in blocks: they can jump up onto a wall",
                        "this high (Earth: 1). The jump force is worked out from this and the gravity above.",
                        "A change applies when an entity next enters Mars or the world is loaded.")
                .defineInRange("jump_height", 3.0, 1.0, 10.0);
        builder.pop();
        builder.push("energy");
        SOLAR_POWER = builder
                .comment("How many devices one solar panel can power while the sun is high.")
                .defineInRange("solar_power", 2.0, 0.1, 100.0);
        BATTERY_MINUTES = builder
                .comment("How many minutes one device runs on a full battery. The night lasts about 10 minutes.")
                .defineInRange("battery_minutes", 10.0, 0.1, 1000.0);
        builder.pop();
        SPEC = builder.build();
    }

    private MarsConfig() {
    }
}
