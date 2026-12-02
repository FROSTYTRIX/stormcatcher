package net.frostytrix.stormcatcher.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-player client settings ({@code config/stormcatcher-client.toml}). */
public final class StormcatcherClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue THUNDER_DELAY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Sound").push("sound");
        THUNDER_DELAY = builder
                .comment("Thunder reaches you at the speed of sound: count the seconds between flash and rumble.")
                .define("thunderDelay", true);
        builder.pop();
        SPEC = builder.build();
    }

    private StormcatcherClientConfig() {
    }
}
