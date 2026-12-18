package de.unibremen.marsmod.block.entity;

import de.unibremen.marsmod.block.BatteryBlock;
import de.unibremen.marsmod.block.EnergyBlock;
import de.unibremen.marsmod.config.MarsConfig;
import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Stores power. The block shows the charge in five steps, and keeps it as an item. */
public class BatteryBlockEntity extends EnergyBlockEntity {
    private static final int TICKS_PER_MINUTE = 1200;

    /** What is stored, in units of what one device needs in one tick; a double, as the change per tick is tiny. */
    private double stored;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BATTERY.get(), pos, state);
    }

    public float capacity() {
        return MarsConfig.BATTERY_MINUTES.get().floatValue() * TICKS_PER_MINUTE;
    }

    public float stored() {
        return (float) stored;
    }

    /** From 0 to 1. */
    public float charge() {
        return Mth.clamp((float) stored / capacity(), 0.0F, 1.0F);
    }

    public void add(float amount) {
        double before = stored;
        stored = Mth.clamp(stored + amount, 0.0, capacity());
        if (level != null && stored != before) {
            level.blockEntityChanged(worldPosition);
            showCharge();
        }
    }

    public void setActive(boolean active) {
        show(EnergyBlock.ACTIVE, active);
    }

    /** The step from 0 to 4 that is shown: 100 % only when it is nearly full, and 0 % only when it is nearly empty. */
    public static int chargeStep(float charge) {
        return charge <= 0.02F ? 0 : charge >= 0.98F ? 4 : Mth.clamp(Math.round(charge * 4.0F), 1, 3);
    }

    private void showCharge() {
        int step = chargeStep(charge());
        BlockState state = getBlockState();
        if (level != null && !level.isClientSide() && state.getValue(BatteryBlock.CHARGE) != step) {
            level.setBlock(worldPosition, state.setValue(BatteryBlock.CHARGE, step), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stored = input.getDoubleOr("stored", 0.0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("stored", stored);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        stored = components.getOrDefault(ModDataComponents.CHARGE.get(), 0.0F) * capacity();
        showCharge();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (stored > 0.0) {
            components.set(ModDataComponents.CHARGE.get(), charge());
        }
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        output.discard("stored");
    }
}
