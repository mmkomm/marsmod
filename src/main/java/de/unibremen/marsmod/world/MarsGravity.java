package de.unibremen.marsmod.world;

import org.jspecify.annotations.Nullable;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.config.MarsConfig;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Reduced gravity on Mars, with the vanilla attributes of living entities.
 * <p>
 * When a living entity enters a level (on arrival, after a teleport to another dimension, after respawning
 * and when the world is loaded), it gets the Mars modifiers in the Mars dimension and loses them elsewhere.
 * The modifiers are not saved with the entity and are sent to the client by vanilla, so that the player
 * moves the same on both sides.
 * <ul>
 * <li>gravity: multiplied by g (MarsConfig.GRAVITY);</li>
 * <li>fall damage: a fall of H blocks hurts like a fall of g * H blocks on Earth. Vanilla deals
 * (fall distance - safe fall distance) * multiplier, so the safe fall distance is divided by g and the
 * multiplier is multiplied by g: (H - 3 / g) * g = g * H - 3.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MarsMod.MODID)
public final class MarsGravity {
    private static final Identifier MODIFIER = Identifier.fromNamespaceAndPath(MarsMod.MODID, "mars_gravity");

    private MarsGravity() {
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living) {
            apply(living, event.getLevel().dimension() == ModDimensions.MARS);
        }
    }

    private static void apply(LivingEntity entity, boolean onMars) {
        double g = MarsConfig.GRAVITY.get();
        set(entity, Attributes.GRAVITY, onMars ? g - 1.0 : null);
        set(entity, Attributes.FALL_DAMAGE_MULTIPLIER, onMars ? g - 1.0 : null);
        set(entity, Attributes.SAFE_FALL_DISTANCE, onMars ? 1.0 / g - 1.0 : null);
    }

    /** Multiplies the attribute by (1 + amount), or removes the Mars modifier when amount is null. */
    private static void set(LivingEntity entity, Holder<Attribute> attribute, @Nullable Double amount) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount == null) {
            instance.removeModifier(MODIFIER);
        } else {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
