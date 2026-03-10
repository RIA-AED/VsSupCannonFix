package dev.ignis.vssupcannonfix.mixin.client;

import com.mojang.logging.LogUtils;
import dev.ignis.vssupcannonfix.VSUtils;
import net.mehvahdjukaar.supplementaries.client.cannon.CannonController;
import net.mehvahdjukaar.supplementaries.common.block.tiles.CannonBlockTile;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.Ship;

/**
 * 修复大炮控制器在瓦尔基里飞船上的坐标问题
 */
@Mixin(CannonController.class)
public abstract class CannonControllerMixin {

    @Unique
    private static final Logger vsSupCannonFix$LOGGER = LogUtils.getLogger();

    @Unique
    private static Vec3 vsSupCannonFix$worldCannonPos = null;

    /**
     * 在 setupCamera 开始时计算大炮的世界坐标
     */
    @Inject(
            method = "setupCamera",
            at = @At("HEAD"),
            remap = false
    )
    private static void captureWorldCannonPos(Camera camera, BlockGetter level, Entity entity,
                                               boolean detached, boolean thirdPersonReverse, float partialTick,
                                               CallbackInfoReturnable<Boolean> cir) {
        CannonBlockTile cannon = vsSupCannonFix$getCannon();
        if (cannon == null || cannon.getLevel() == null) {
            vsSupCannonFix$worldCannonPos = null;
            return;
        }

        BlockPos pos = cannon.getBlockPos();
        Ship ship = VSUtils.getShipByBlockPos(cannon.getLevel(), pos);
        if (ship != null) {
            // 使用方块中心坐标
            vsSupCannonFix$worldCannonPos = VSUtils.shipPosToWorldPos(ship, pos.getCenter());
        } else {
            vsSupCannonFix$worldCannonPos = pos.getCenter();
        }
    }

    /**
     * 修改 centerCannonPos 变量，使用世界坐标
     */
    @ModifyVariable(
            method = "setupCamera",
            at = @At(value = "STORE", ordinal = 0),
            ordinal = 0,
            remap = false
    )
    private static Vec3 modifyCenterCannonPos(Vec3 original) {
        vsSupCannonFix$LOGGER.info("[VsSupCannonFix] modifyCenterCannonPos called, original = {}, worldCannonPos = {}", original, vsSupCannonFix$worldCannonPos);
        if (vsSupCannonFix$worldCannonPos != null) {
            return vsSupCannonFix$worldCannonPos;
        }
        return original;
    }

    /**
     * 修复 onClientTick 中的距离检查
     * 在飞船上时跳过距离检查，避免误判
     */
    @Inject(
            method = "onClientTick",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void fixDistanceCheck(Minecraft mc, CallbackInfo ci) {
        if (!vsSupCannonFix$isActive()) return;

        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        CannonBlockTile cannon = vsSupCannonFix$getCannon();
        if (cannon == null || cannon.getLevel() == null) {
            vsSupCannonFix$stopControllingAndSync();
            ci.cancel();
            return;
        }

        Level level = player.level();
        BlockPos pos = cannon.getBlockPos();

        // 检查是否在飞船上
        Ship ship = VSUtils.getShipByBlockPos(cannon.getLevel(), pos);
        if (ship != null) {
            // 在飞船上，使用世界坐标进行距离检查
            Vec3 worldCannonPos = VSUtils.shipPosToWorldPos(ship, pos.getCenter());
            float maxDist = 7;
            if (!cannon.isRemoved() && worldCannonPos.distanceToSqr(player.position()) < maxDist * maxDist) {
                // 同步更新到服务器
                try {
                    java.lang.reflect.Field field = CannonController.class.getDeclaredField("needsToUpdateServer");
                    field.setAccessible(true);
                    boolean needsToUpdateServer = (boolean) field.get(null);
                    if (needsToUpdateServer) {
                        field.set(null, false);
                        CannonBlockTile.syncToServer(cannon, false, false);
                    }
                } catch (Exception ignored) {}
                // 取消原方法执行，防止原版的距离检查导致退出
                ci.cancel();
                return;
            } else {
                vsSupCannonFix$stopControllingAndSync();
                ci.cancel();
                return;
            }
        }

        // 不在飞船上，使用原版的距离检查
        Vec3 worldCannonPos = pos.getCenter();
        float maxDist = 7;
        if (level.getBlockEntity(pos) == cannon && !cannon.isRemoved() &&
                worldCannonPos.distanceToSqr(player.position()) < maxDist * maxDist) {
            // 让原方法继续执行同步逻辑
            return;
        } else {
            vsSupCannonFix$stopControllingAndSync();
            ci.cancel();
        }
    }

    @Unique
    private static CannonBlockTile vsSupCannonFix$getCannon() {
        try {
            java.lang.reflect.Field field = CannonController.class.getDeclaredField("cannon");
            field.setAccessible(true);
            return (CannonBlockTile) field.get(null);
        } catch (Exception e) {
            return null;
        }
    }

    @Unique
    private static boolean vsSupCannonFix$isActive() {
        return vsSupCannonFix$getCannon() != null;
    }

    @Unique
    private static void vsSupCannonFix$stopControllingAndSync() {
        try {
            java.lang.reflect.Method method = CannonController.class.getDeclaredMethod("stopControllingAndSync");
            method.setAccessible(true);
            method.invoke(null);
        } catch (Exception e) {
            try {
                java.lang.reflect.Method method = CannonController.class.getDeclaredMethod("stopControlling");
                method.setAccessible(true);
                method.invoke(null);
            } catch (Exception ignored) {}
        }
    }
}
