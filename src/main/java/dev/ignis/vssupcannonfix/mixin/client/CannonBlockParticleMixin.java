package dev.ignis.vssupcannonfix.mixin.client;

import net.mehvahdjukaar.supplementaries.common.block.blocks.CannonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 禁用大炮的火焰粒子效果
 */
@Mixin(CannonBlock.class)
public abstract class CannonBlockParticleMixin {

    /**
     * 禁用 triggerEvent 中的粒子效果
     */
    @Inject(
            method = "m_8133_",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void disableParticles(BlockState state, Level level, BlockPos pos, int id, int param, CallbackInfoReturnable<Boolean> cir) {
        // id 0 = 点燃效果, id 1 = 发射效果
        // 取消原方法执行，禁用所有粒子效果
        if (level.isClientSide()) {
            cir.setReturnValue(false);
        }
    }
}
