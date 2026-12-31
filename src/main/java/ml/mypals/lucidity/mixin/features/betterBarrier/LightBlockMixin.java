package ml.mypals.lucidity.mixin.features.betterBarrier;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import ml.mypals.lucidity.features.betterBarrier.BetterBarrier;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RenderShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightBlock.class)
public abstract class LightBlockMixin {
    @ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
    private RenderShape lucidity_betterBarrier$getRenderShape(RenderShape original) {
        return BetterBarrier.lightInMesh() ? RenderShape.MODEL : original;
    }
}
