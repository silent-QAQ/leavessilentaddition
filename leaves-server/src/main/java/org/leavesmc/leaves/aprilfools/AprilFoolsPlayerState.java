package org.leavesmc.leaves.aprilfools;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AprilFoolsPlayerState {

    private static final Map<UUID, ClientSupport> CLIENT_SUPPORT = new ConcurrentHashMap<>();

    private AprilFoolsPlayerState() {
    }

    public static void setSupport(@NotNull ServerPlayer player, @NotNull String version, @Nullable CompoundTag nbt) {
        CLIENT_SUPPORT.put(player.getUUID(), ClientSupport.from(version, nbt));
    }

    public static void remove(@NotNull ServerPlayer player) {
        CLIENT_SUPPORT.remove(player.getUUID());
    }

    public static boolean supportsAprilFoolsBlocks(@NotNull ServerPlayer player) {
        return CLIENT_SUPPORT.containsKey(player.getUUID());
    }

    public static @Nullable ClientSupport getSupport(@NotNull ServerPlayer player) {
        return CLIENT_SUPPORT.get(player.getUUID());
    }

    public record ClientSupport(
        @NotNull String version,
        boolean pickaxeBlock,
        boolean placeBlock,
        boolean placeBlockConsumeItemEntities,
        boolean pickaxeBlockBreakUnbreakable,
        boolean useSurvivalDrops
    ) {
        public static @NotNull ClientSupport from(@NotNull String version, @Nullable CompoundTag nbt) {
            if (nbt == null) {
                return new ClientSupport(version, true, true, true, true, true);
            }
            return new ClientSupport(
                version,
                nbt.getBooleanOr("pickaxe_block", true),
                nbt.getBooleanOr("place_block", true),
                nbt.getBooleanOr("place_block_consume_item_entities", true),
                nbt.getBooleanOr("pickaxe_block_break_unbreakable", true),
                nbt.getBooleanOr("survival_drops", true)
            );
        }
    }
}
