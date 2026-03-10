package dev.ignis.vssupcannonfix.mixin;

import dev.ignis.vssupcannonfix.VSUtils;
import net.mehvahdjukaar.supplementaries.common.block.fire_behaviors.IFireItemBehavior;
import net.mehvahdjukaar.supplementaries.common.block.tiles.CannonBlockTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.valkyrienskies.core.api.ships.Ship;

/**
 * 修复大炮在瓦尔基里飞船上的坐标问题
 * 将船坞坐标转换为世界坐标
 */
@Mixin(CannonBlockTile.class)
public abstract class CannonBlockTileMixin {

    /**
     * 重定向 shootProjectile 方法中的 behavior.fire 调用
     * 将 worldPosition 和 direction 转换为世界坐标后再传递
     * 使用 Vec3 版本的 fire 方法以实现精确坐标发射
     */
    @Redirect(
            method = "shootProjectile",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mehvahdjukaar/supplementaries/common/block/fire_behaviors/IFireItemBehavior;fire(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FLnet/minecraft/world/phys/Vec3;FILnet/minecraft/world/entity/player/Player;)Z"
            ),
            remap = false
    )
    private boolean redirectFire(IFireItemBehavior behavior, ItemStack stack, ServerLevel level, BlockPos pos, 
                                 float fireOffset, Vec3 direction, float power, int inaccuracy, Player owner) {
        Vec3 worldPos = pos.getCenter();
        Vec3 worldDirection = direction;
        
        Ship ship = VSUtils.getShipByBlockPos(level, pos);
        if (ship != null) {
            // 转换位置为精确的世界坐标
            // 使用方块中心坐标进行转换
            Vec3 shipCenterPos = pos.getCenter();
            Vec3 worldVec3 = VSUtils.shipPosToWorldPos(ship, shipCenterPos);
            if (worldVec3 != null) {
                worldPos = worldVec3;
            }
            // 转换方向
            worldDirection = VSUtils.shipDirectionToWorldDirection(ship, direction);
        }
        
        // 应用 fireOffset
        Vec3 firePos = worldPos.add(worldDirection.scale(fireOffset));
        
        // 调用 Vec3 版本的 fire 方法，实现精确坐标发射
        return behavior.fire(stack, level, firePos, worldDirection, power, inaccuracy, owner);
    }
}
