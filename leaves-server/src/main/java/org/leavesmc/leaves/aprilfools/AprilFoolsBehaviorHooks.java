package org.leavesmc.leaves.aprilfools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public final class AprilFoolsBehaviorHooks {

    private AprilFoolsBehaviorHooks() {
    }

    public static boolean shouldSchedule(@NotNull AprilFoolsMode mode, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return AprilFoolsFeatureHelper.isEnabled(mode) && AprilFoolsFeatureHelper.canActAt(level, pos, state);
    }

    public static @NotNull BlockPos getTargetPos(@NotNull BlockPos pos, @NotNull Direction facing) {
        return AprilFoolsFeatureHelper.frontPos(pos, facing);
    }

    public static @NotNull BlockPos getSourcePos(@NotNull BlockPos pos, @NotNull Direction facing) {
        return AprilFoolsFeatureHelper.backPos(pos, facing);
    }
}
