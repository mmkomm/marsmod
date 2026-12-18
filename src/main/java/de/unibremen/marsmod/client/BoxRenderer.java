package de.unibremen.marsmod.client;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.block.entity.BoxBlockEntity;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/** The vanilla chest with the textures of the box. */
public class BoxRenderer extends ChestRenderer<BoxBlockEntity> {
    private static final MultiblockChestResources<SpriteId> SPRITES = new MultiblockChestResources<>("box", "box_left", "box_right")
            .map(name -> Sheets.CHEST_MAPPER.apply(Identifier.fromNamespaceAndPath(MarsMod.MODID, name)));

    public BoxRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SpriteId getCustomSprite(BoxBlockEntity box, ChestRenderState state) {
        return SPRITES.select(state.type);
    }
}
