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
 * <li>jump: the jump force is set so that a jump reaches MarsConfig.JUMP_HEIGHT blocks. With the same force
 * as on Earth, the air drag of Minecraft would keep it at about 2.7 blocks.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MarsMod.MODID)
public final class MarsGravity {
    private static final Identifier MODIFIER = Identifier.fromNamespaceAndPath(MarsMod.MODID, "mars_gravity");
    /** Vanilla values: gravity and jump force of players and most mobs. */
    private static final double EARTH_GRAVITY = 0.08;
    private static final double EARTH_JUMP_STRENGTH = 0.42;
    /** The feet must get a little above the top of a wall to land on it. */
    private static final double JUMP_MARGIN = 0.05;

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
        double jump = jumpStrength(EARTH_GRAVITY * g, MarsConfig.JUMP_HEIGHT.get() + JUMP_MARGIN);
        set(entity, Attributes.JUMP_STRENGTH, onMars ? jump / EARTH_JUMP_STRENGTH - 1.0 : null);
    }

    /** The jump force that reaches the given height, by trying out the vanilla movement of a jump. */
    static double jumpStrength(double gravity, double height) {
        double low = 0.0;
        double high = 2.0;
        for (int i = 0; i < 40; i++) {
            double mid = (low + high) / 2.0;
            if (jumpHeight(mid, gravity) >= height) {
                high = mid;
            } else {
                low = mid;
            }
        }
        return high;
    }

    /** Highest point of a jump: each tick the entity moves up by its speed, then gravity and air drag (0.98) act. */
    private static double jumpHeight(double speed, double gravity) {
        double y = 0.0;
        double highest = 0.0;
        while (speed > 0.0) {
            y += speed;
            highest = Math.max(highest, y);
            speed = (speed - gravity) * 0.98;
        }
        return highest;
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
