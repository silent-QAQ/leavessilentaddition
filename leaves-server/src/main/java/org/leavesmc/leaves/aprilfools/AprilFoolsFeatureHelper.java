package org.leavesmc.leaves.aprilfools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.LeavesConfig;

public final class AprilFoolsFeatureHelper {

    private AprilFoolsFeatureHelper() {
    }

    public static boolean isEnabled(@NotNull AprilFoolsMode mode) {
        return switch (mode) {
            case PICKAXE -> LeavesConfig.modify.aprilFools.pickaxeBlock;
            case PLACE -> LeavesConfig.modify.aprilFools.placeBlock;
        };
    }

    public static @NotNull BlockPos frontPos(@NotNull BlockPos pos, @NotNull Direction facing) {
        return pos.relative(facing);
    }

    public static @NotNull BlockPos backPos(@NotNull BlockPos pos, @NotNull Direction facing) {
        return pos.relative(facing.getOpposite());
    }

    public static boolean shouldConsumeItemEntities() {
        return LeavesConfig.modify.aprilFools.placeBlockConsumeItemEntities;
    }

    public static boolean shouldBreakUnbreakable() {
        return LeavesConfig.modify.aprilFools.pickaxeBlockBreakUnbreakable;
    }

    public static boolean shouldUseSurvivalDrops() {
        return LeavesConfig.modify.aprilFools.useSurvivalDrops;
    }

    public static boolean canActAt(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return !level.isClientSide() && state.isSolidRender();
    }
}
