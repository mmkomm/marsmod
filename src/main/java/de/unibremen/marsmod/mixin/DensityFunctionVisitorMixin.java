package de.unibremen.marsmod.mixin;

import java.util.IdentityHashMap;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Faster world generation, with the same result.
 * <p>
 * For every chunk, vanilla walks through the formulas of the terrain (the noise router) to prepare them. A part that
 * is used in several places is walked through again each time, with everything below it. The Mars terrain uses its
 * height in many places (the mountains, the huge canyon, the caves), so this took about a quarter of the generation
 * time. Here each part is prepared only once per walk and then reused.
 * <p>
 * The visitor gives the same result for the same part, as vanilla itself relies on when it reuses equal parts.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunction$1RecursiveVisitor")
abstract class DensityFunctionVisitorMixin {
    @Unique
    private final Map<DensityFunction, DensityFunction> marsmod$done = new IdentityHashMap<>();

    @WrapMethod(method = "apply")
    private DensityFunction marsmod$onlyOnce(DensityFunction input, Operation<DensityFunction> original) {
        DensityFunction done = marsmod$done.get(input);
        if (done == null) {
            done = original.call(input);
            marsmod$done.put(input, done);
        }
        return done;
    }
}
