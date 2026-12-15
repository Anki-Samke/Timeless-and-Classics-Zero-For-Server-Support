package com.tacz.guns.util.block;

import com.tacz.guns.config.util.AmmoBlockConfigRead;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.function.Predicate;

public final class BlockRayTrace {
    private static final Predicate<BlockState> IGNORES = input -> input != null &&
            input.is(ModBlocks.BULLET_IGNORE_BLOCKS);

    /**
     * 通用射线追踪入口（保留原有 ClipContext 语义）。
     */
    public static BlockHitResult rayTraceBlocks(Level level, ClipContext context) {
        return rayTrace(level, context.getFrom(), context.getTo(), context);
    }

    /**
     * 子弹 / 爆炸专用的快速入口：等价于
     * {@code ClipContext.Block.COLLIDER + ClipContext.Fluid.NONE}。
     * <p>
     * 该组合下流体形状恒为空、流体判定不可能命中，因此跳过每步一次流体状态查询与流体形状计算，
     * 同时省去 ClipContext 的构造。子弹每 tick 都会走一次，方块步进几步到几十步不等，
     * 这是该路径的主要收益来源。遍历顺序与命中判定与原实现逐行一致。
     */
    public static BlockHitResult rayTraceBlocks(Level level, Vec3 from, Vec3 to) {
        return rayTrace(level, from, to, null);
    }

    private static BlockHitResult rayTrace(Level level, Vec3 startVec, Vec3 endVec, @Nullable ClipContext context) {
        if (!startVec.equals(endVec)) {
            double startX = Mth.lerp(-0.0000001, endVec.x, startVec.x);
            double startY = Mth.lerp(-0.0000001, endVec.y, startVec.y);
            double startZ = Mth.lerp(-0.0000001, endVec.z, startVec.z);
            double endX = Mth.lerp(-0.0000001, startVec.x, endVec.x);
            double endY = Mth.lerp(-0.0000001, startVec.y, endVec.y);
            double endZ = Mth.lerp(-0.0000001, startVec.z, endVec.z);

            int blockX = Mth.floor(endX);
            int blockY = Mth.floor(endY);
            int blockZ = Mth.floor(endZ);

            BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos(blockX, blockY, blockZ);
            BlockHitResult hitResult = hitBlock(level, startVec, endVec, mutablePos, context);
            if (hitResult != null) {
                return hitResult;
            }

            double deltaX = startX - endX;
            double deltaY = startY - endY;
            double deltaZ = startZ - endZ;
            int signX = Mth.sign(deltaX);
            int signY = Mth.sign(deltaY);
            int signZ = Mth.sign(deltaZ);
            double d9 = signX == 0 ? Double.MAX_VALUE : (double) signX / deltaX;
            double d10 = signY == 0 ? Double.MAX_VALUE : (double) signY / deltaY;
            double d11 = signZ == 0 ? Double.MAX_VALUE : (double) signZ / deltaZ;
            double d12 = d9 * (signX > 0 ? 1.0D - Mth.frac(endX) : Mth.frac(endX));
            double d13 = d10 * (signY > 0 ? 1.0D - Mth.frac(endY) : Mth.frac(endY));
            double d14 = d11 * (signZ > 0 ? 1.0D - Mth.frac(endZ) : Mth.frac(endZ));

            while (d12 <= 1.0D || d13 <= 1.0D || d14 <= 1.0D) {
                if (d12 < d13) {
                    if (d12 < d14) {
                        blockX += signX;
                        d12 += d9;
                    } else {
                        blockZ += signZ;
                        d14 += d11;
                    }
                } else if (d13 < d14) {
                    blockY += signY;
                    d13 += d10;
                } else {
                    blockZ += signZ;
                    d14 += d11;
                }

                BlockHitResult result = hitBlock(level, startVec, endVec, mutablePos.set(blockX, blockY, blockZ), context);
                if (result != null) {
                    return result;
                }
            }
        }
        Vec3 vec3 = startVec.subtract(endVec);
        return BlockHitResult.miss(endVec, Direction.getNearest(vec3.x, vec3.y, vec3.z), BlockPos.containing(endVec));
    }

    /**
     * 单个方块的命中判定。返回 null 表示该方块可穿透，需要继续遍历。
     *
     * @param context 为 null 时走 COLLIDER + Fluid.NONE 的快速路径
     */
    @Nullable
    private static BlockHitResult hitBlock(Level level, Vec3 startVec, Vec3 endVec, BlockPos blockPos, @Nullable ClipContext context) {
        BlockState blockState = level.getBlockState(blockPos);
        // 这里添加判断方块是否可以穿透，如果可以穿透则返回 null
        if (AmmoBlockConfigRead.canPassThrough(blockState)) {
            return null;
        }
        // tag
        if (IGNORES.test(blockState)) {
            return null;
        }
        if (context == null) {
            // Fluid.NONE：流体形状恒为空，流体判定不可能命中，直接返回方块结果
            VoxelShape blockShape = blockState.getCollisionShape(level, blockPos);
            return level.clipWithInteractionOverride(startVec, endVec, blockPos, blockShape, blockState);
        }
        FluidState fluidState = level.getFluidState(blockPos);
        VoxelShape blockShape = context.getBlockShape(blockState, level, blockPos);
        BlockHitResult blockResult = level.clipWithInteractionOverride(startVec, endVec, blockPos, blockShape, blockState);
        VoxelShape fluidShape = context.getFluidShape(fluidState, level, blockPos);
        BlockHitResult fluidResult = fluidShape.clip(startVec, endVec, blockPos);
        double blockDistance = blockResult == null ? Double.MAX_VALUE : startVec.distanceToSqr(blockResult.getLocation());
        double fluidDistance = fluidResult == null ? Double.MAX_VALUE : startVec.distanceToSqr(fluidResult.getLocation());
        return blockDistance <= fluidDistance ? blockResult : fluidResult;
    }
}
