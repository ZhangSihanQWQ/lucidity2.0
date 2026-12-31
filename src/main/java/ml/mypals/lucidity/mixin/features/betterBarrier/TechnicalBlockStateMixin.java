package ml.mypals.lucidity.mixin.features.betterBarrier;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import ml.mypals.lucidity.features.betterBarrier.BetterBarrier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class TechnicalBlockStateMixin {
    @Shadow
    public abstract Block getBlock();

    // Keep block-specific rules (including Axiom's light levels) and only cull extra faces for our models.
    @ModifyReturnValue(method = "skipRendering", at = @At("RETURN"), require = 1)
    private boolean lucidity_betterBarrier$skipInternalFace(boolean original, BlockState neighbor) {
        if (original) return true;
        Block block = getBlock();
        if (block != neighbor.getBlock()) return false;

        if (block == Blocks.LIGHT) return BetterBarrier.lightInMesh();
        if (block == Blocks.BARRIER) return BetterBarrier.barrierInMesh();
        if (block == Blocks.STRUCTURE_VOID) return BetterBarrier.structureVoidInMesh();
        return false;
    }
}
