package de.unibremen.marsmod.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.unibremen.marsmod.world.MarsSurfaceSystem;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.SurfaceSystem;

/**
 * On Mars, the surface rule condition {@code above_preliminary_surface} also requires that the air above
 * the block is open to the sky.
 * <p>
 * Vanilla only compares the height with an estimate of the surface, which can be some blocks too low. So the
 * floors of shallow caves (the lava tubes) were covered with regolith and ice like the real surface. The Mars
 * surface rules use this condition to keep the regolith on the real surface, and underground everything stays
 * rock. Other dimensions are not changed.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$Context")
abstract class SurfaceRulesContextMixin {
    @Shadow
    @Final
    private SurfaceSystem system;
    @Shadow
    @Final
    private ChunkAccess chunk;
    @Shadow
    private int blockX;
    @Shadow
    private int blockY;
    @Shadow
    private int blockZ;
    @Shadow
    private int stoneDepthAbove;

    /** The condition is {@code blockY >= getMinSurfaceLevel()}. */
    @Inject(method = "getMinSurfaceLevel", at = @At("RETURN"), cancellable = true)
    private void marsmod$openToTheSky(CallbackInfoReturnable<Integer> cir) {
        // blocks that are too deep anyway (nearly all of them) do not need the rest
        if (blockY >= cir.getReturnValueI() && ((MarsSurfaceSystem) system).marsmod$isMars()) {
            // the air above the block starts at blockY + stoneDepthAbove; open to the sky if that is above the top block
            int topBlock = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, blockX, blockZ);
            cir.setReturnValue(Math.max(cir.getReturnValueI(), topBlock + 1 - stoneDepthAbove));
        }
    }
}
