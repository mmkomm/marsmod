package de.unibremen.marsmod.client;

import java.util.ArrayList;
import java.util.List;

import de.unibremen.marsmod.block.EnergyBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The quiet sounds of working devices. Devices of the same kind that stand together share one sound, so that they do not add up. */
public final class LoopSounds {
    private static final int INTERVAL = 10;
    private static final double SHARED_DISTANCE = 6.0;
    private static final double HEARD_DISTANCE = 16.0;
    private static final List<Loop> PLAYING = new ArrayList<>();

    static void play(SoundEvent sound, BlockEntity source) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockPos pos = source.getBlockPos();
        if (minecraft.player == null || source.getLevel().getGameTime() % INTERVAL != 0 || !pos.closerToCenterThan(minecraft.player.position(), HEARD_DISTANCE)) {
            return;
        }
        PLAYING.removeIf(loop -> !minecraft.getSoundManager().isActive(loop));
        for (Loop loop : PLAYING) {
            if (loop.sound == sound && loop.source.getBlockPos().closerThan(pos, SHARED_DISTANCE)) {
                return;
            }
        }
        Loop loop = new Loop(sound, source);
        if (minecraft.getSoundManager().play(loop) != SoundEngine.PlayResult.NOT_STARTED) {     // not started: the volume is at 0
            PLAYING.add(loop);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float VOLUME = 0.25F;

        private final SoundEvent sound;
        private final BlockEntity source;

        private Loop(SoundEvent sound, BlockEntity source) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.sound = sound;
            this.source = source;
            BlockPos pos = source.getBlockPos();
            x = pos.getX() + 0.5;
            y = pos.getY() + 0.5;
            z = pos.getZ() + 0.5;
            looping = true;
            delay = 0;
            volume = 0.02F;
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            BlockState state = source.getBlockState();
            boolean active = !source.isRemoved() && source.getLevel() == minecraft.level && state.hasProperty(EnergyBlock.ACTIVE) && state.getValue(EnergyBlock.ACTIVE)
                    && minecraft.player != null && source.getBlockPos().closerToCenterThan(minecraft.player.position(), HEARD_DISTANCE + 4.0);
            volume = Mth.clamp(volume + (active ? 0.02F : -0.04F), 0.0F, VOLUME);      // fades in and out
            if (volume <= 0.0F) {
                stop();
            }
        }
    }

    private LoopSounds() {
    }
}
