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
        BlockPos worldPos = pos;
        Vec3 worldDirection = direction;
        
        Ship ship = VSUtils.getShipByBlockPos(level, pos);
        if (ship != null) {
            // 转换位置
            Vec3 worldVec3 = VSUtils.shipBlockPosToWorldVec3(ship, pos);
            if (worldVec3 != null) {
                worldPos = BlockPos.containing(worldVec3.x, worldVec3.y, worldVec3.z);
            }
            // 转换方向
            worldDirection = VSUtils.shipDirectionToWorldDirection(ship, direction);
        }
        
        return behavior.fire(stack, level, worldPos, fireOffset, worldDirection, power, inaccuracy, owner);
    }
}
