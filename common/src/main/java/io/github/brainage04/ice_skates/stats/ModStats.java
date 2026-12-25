package io.github.brainage04.ice_skates.stats;

import io.github.brainage04.ice_skates.IceSkatesCommon;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;

public final class ModStats {
    public static final Identifier SKATE_ONE_CM = IceSkatesCommon.id("skate_one_cm");

    private static boolean initialized;

    private ModStats() {}

    public static void initialize(final Consumer<Identifier> registrar) {
        if (initialized) {
            return;
        }
        initialized = true;
        registrar.accept(SKATE_ONE_CM);
    }

    public static void registerFormatter() {
        Stats.CUSTOM.get(SKATE_ONE_CM, StatFormatter.DISTANCE);
    }

    public static Stat<Identifier> skateOneCm() {
        return Stats.CUSTOM.get(SKATE_ONE_CM, StatFormatter.DISTANCE);
    }
}
