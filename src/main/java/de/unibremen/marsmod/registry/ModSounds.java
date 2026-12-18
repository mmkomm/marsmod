package de.unibremen.marsmod.registry;

import java.util.function.BiConsumer;

import de.unibremen.marsmod.MarsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sounds of the mod (assets/marsmod/sounds.json). Created at once, because the door type needs them before the registries are filled. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MarsMod.MODID);

    /** Pressure sounds of the doors and trapdoors. */
    public static final SoundEvent DOOR_OPEN = register("block.door.open");
    public static final SoundEvent DOOR_CLOSE = register("block.door.close");

    /** Buzzing of solar panels and batteries. */
    public static final SoundEvent POWER_LOOP = register("block.power");

    /** Plays the loop of a working device; set on the client. */
    private static BiConsumer<SoundEvent, BlockEntity> loopPlayer = (sound, source) -> { };

    public static void playLoop(SoundEvent sound, BlockEntity source) {
        loopPlayer.accept(sound, source);
    }

    public static void setLoopPlayer(BiConsumer<SoundEvent, BlockEntity> player) {
        loopPlayer = player;
    }

    private static SoundEvent register(String name) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MarsMod.MODID, name));
        SOUNDS.register(name, () -> sound);
        return sound;
    }

    private ModSounds() {
    }
}
