package de.unibremen.marsmod.client;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.registry.ModDataComponents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Lets the item of the battery show its charge, in the same five steps as the block. */
public record ChargeStep() implements RangeSelectItemModelProperty {
    public static final MapCodec<ChargeStep> MAP_CODEC = MapCodec.unit(new ChargeStep());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return BatteryBlockEntity.chargeStep(stack.getOrDefault(ModDataComponents.CHARGE.get(), 0.0F));
    }

    @Override
    public MapCodec<ChargeStep> type() {
        return MAP_CODEC;
    }
}
