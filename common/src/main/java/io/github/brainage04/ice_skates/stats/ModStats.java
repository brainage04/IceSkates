package io.github.brainage04.ice_skates.stats;

import io.github.brainage04.ice_skates.IceSkatesCommon;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;

public enum ModStats {
    ;

    public static final Identifier SKATE_ONE_CM = IceSkatesCommon.id("skate_one_cm");

    public static Stat<Identifier> skateOneCm() {
        return Stats.CUSTOM.get(SKATE_ONE_CM, StatFormatter.DISTANCE);
    }
}
