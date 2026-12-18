package de.unibremen.marsmod.block;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.block.entity.LampBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** A full block that gives light while it has power. */
public class LampBlock extends EnergyBlock {
    public static final MapCodec<LampBlock> CODEC = simpleCodec(LampBlock::new);

    public LampBlock(BlockBehaviour.Properties properties) {
        super(LampBlockEntity::new, properties);
    }

    @Override
    protected MapCodec<? extends LampBlock> codec() {
        return CODEC;
    }
}
