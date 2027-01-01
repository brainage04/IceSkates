package io.github.brainage04.ice_skates;

import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    /** Not registered: the game sends such a sound by its name (SoundEvent.STREAM_CODEC). */
    public static final SoundEvent SKATE =
            SoundEvent.createVariableRangeEvent(IceSkatesCommon.id("skate"));

    private ModSounds() {}
}
