package de.unibremen.marsmod.block.entity;

import de.unibremen.marsmod.block.EnergyBlock;
import de.unibremen.marsmod.config.MarsConfig;
import de.unibremen.marsmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Produces power while the sun shines on it: the most during the middle of the day, nothing at night or under a roof. */
public class SolarPanelBlockEntity extends EnergyBlockEntity {
    private static final int INTERVAL = 20;

    private float production;
    private int wait;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
    }

    @Override
    public float production() {
        if (level != null && --wait <= 0) {
            wait = INTERVAL;
            production = level.canSeeSky(worldPosition) ? MarsConfig.SOLAR_POWER.get().floatValue() * sunlight(level, worldPosition) : 0.0F;
            show(EnergyBlock.ACTIVE, production > 0.0F);
        }
        return production;
    }

    /** From 0 at night to 1 during most of the day; it rises and falls while the sun is low. */
    public static float sunlight(Level level, BlockPos pos) {
        float angle = level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos);
        return Mth.clamp(1.5F * Mth.cos(angle * Mth.DEG_TO_RAD), 0.0F, 1.0F);
    }
}
