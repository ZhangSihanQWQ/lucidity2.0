package ml.mypals.lucidity.selectiverendering.mixin.hiding.compat.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import ml.mypals.lucidity.selectiverendering.render.hiding.AlphaGetter;
import ml.mypals.lucidity.selectiverendering.render.hiding.TerrainTranslucency;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildContext;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import net.caffeinemc.mods.sodium.client.util.task.CancellationToken;
import net.caffeinemc.mods.sodium.client.world.cloned.ChunkRenderContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 将隐藏方块从 Sodium 的区块遮挡图中排除。 */
@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
public class ChunkBuilderMeshingTaskMixin {
	@Shadow @Final
	private ChunkRenderContext renderContext;

	// 完整描述符排除合成桥方法，并要求遮挡图注入成功。
	@Inject(
		method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
		at = @At("HEAD"),
		remap = false,
		require = 1
	)
	private void selectiveRendering$beginExecute(ChunkBuildContext buildContext, CancellationToken cancellationToken, CallbackInfoReturnable<ChunkBuildOutput> cir) {
		TerrainTranslucency.begin(renderContext.getOrigin().asLong());
	}

	@Inject(
		method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
		at = @At("RETURN"),
		remap = false,
		require = 1
	)
	private void selectiveRendering$endExecute(ChunkBuildContext buildContext, CancellationToken cancellationToken, CallbackInfoReturnable<ChunkBuildOutput> cir) {
		TerrainTranslucency.finish(cir.getReturnValue() != null);
	}

	// Sodium 0.8 和 0.9 使用不同的遮挡图，但都先检查 isSolidRender。第一个可变坐标是世界坐标，第二个是模型偏移。
	@WrapOperation(
		method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"
		),
		remap = false,
		require = 1
	)
	private boolean selectiveRendering$isOpaque(BlockState state, Operation<Boolean> original,
			@Local(ordinal = 0) BlockPos.MutableBlockPos blockPos) {
		return original.call(state) && !AlphaGetter.isFaded(state, blockPos);
	}
}
