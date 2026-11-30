package de.unibremen.marsmod.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of the mod, in config/marsmod-common.toml. They can be changed without a new build. */
public final class MarsConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue GRAVITY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("mars");
        GRAVITY = builder
                .comment("Gravity on Mars, as a fraction of the gravity on Earth (real Mars: 0.38).",
                        "It applies to players and other living beings on Mars: jumps are higher and falls are slower.",
                        "Fall damage is reduced in the same proportion: a fall on Mars hurts like a fall on Earth",
                        "from this fraction of the height. A change applies when an entity next enters Mars or the world is loaded.")
                .defineInRange("gravity", 0.38, 0.05, 1.0);
        builder.pop();
        SPEC = builder.build();
    }

    private MarsConfig() {
    }
}
