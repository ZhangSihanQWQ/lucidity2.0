package ml.mypals.lucidity.mixin.features.betterBarrier;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import ml.mypals.lucidity.features.betterBarrier.BetterBarrier;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.StructureVoidBlock;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureVoidBlock.class)
public abstract class StructureVoidBlockMixin {
    @ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
    private RenderShape lucidity_betterBarrier$getRenderShape(RenderShape original) {
        return BetterBarrier.structureVoidInMesh() ? RenderShape.MODEL : original;
    }

    @ModifyReturnValue(method = "getShape", at = @At("RETURN"))
    private VoxelShape lucidity_betterBarrier$getShape(VoxelShape original) {
        return BetterBarrier.structureVoidVisible() ? Shapes.block() : original;
    }
}
