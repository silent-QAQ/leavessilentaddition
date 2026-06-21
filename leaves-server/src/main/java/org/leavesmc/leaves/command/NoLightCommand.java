package org.leavesmc.leaves.command;

import ca.spottedleaf.moonrise.patches.starlight.light.StarLightLightingProvider;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.papermc.paper.FeatureHooks;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.bukkit.entity.Player;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.util.PortalNoLightSavedData;

import java.util.Set;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;
import static net.kyori.adventure.text.format.NamedTextColor.YELLOW;

public final class NoLightCommand extends RootNode {

    public static final NoLightCommand INSTANCE = new NoLightCommand();
    public static final String PERMISSION = "leaves.command.nolight";

    private NoLightCommand() {
        super("nolight", PERMISSION);
        children(X1Node::new);
    }

    private static void refreshRegion(ServerLevel level, Set<ChunkPos> chunks) {
        ThreadedLevelLightEngine lightEngine = level.getChunkSource().getLightEngine();
        ((StarLightLightingProvider) lightEngine).starlight$serverRelightChunks(chunks, pos -> {
            LevelChunk chunk = level.getChunkSource().getChunk(pos.x(), pos.z(), false);
            if (chunk != null) {
                FeatureHooks.sendChunkRefreshPackets(level.getChunkSource().chunkMap.getPlayers(pos, false), chunk);
            }
        }, ignored -> {});
    }

    private static final class X1Node extends ArgumentNode<Integer> {
        private X1Node() {
            super("x1", IntegerArgumentType.integer());
            children(Y1Node::new);
        }
    }

    private static final class Y1Node extends ArgumentNode<Integer> {
        private Y1Node() {
            super("y1", IntegerArgumentType.integer());
            children(Z1Node::new);
        }
    }

    private static final class Z1Node extends ArgumentNode<Integer> {
        private Z1Node() {
            super("z1", IntegerArgumentType.integer());
            children(X2Node::new);
        }
    }

    private static final class X2Node extends ArgumentNode<Integer> {
        private X2Node() {
            super("x2", IntegerArgumentType.integer());
            children(Y2Node::new);
        }
    }

    private static final class Y2Node extends ArgumentNode<Integer> {
        private Y2Node() {
            super("y2", IntegerArgumentType.integer());
            children(Z2Node::new);
        }
    }

    private static final class Z2Node extends ArgumentNode<Integer> {
        private Z2Node() {
            super("z2", IntegerArgumentType.integer());
            children(DisabledNode::new);
        }
    }

    private static final class DisabledNode extends ArgumentNode<Boolean> {
        private DisabledNode() {
            super("disabled", BoolArgumentType.bool());
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            if (!(context.getSender() instanceof Player player)) {
                context.getSender().sendMessage(text("Only players can run /nolight", RED));
                return false;
            }

            ServerPlayer serverPlayer = ((CraftPlayer) player).getHandle();
            ServerLevel level = serverPlayer.level();
            int minBuildHeight = level.getMinY();
            int maxBuildHeight = level.getMaxY();
            int y1 = context.getInteger("y1");
            int y2 = context.getInteger("y2");
            if (y1 < minBuildHeight || y1 > maxBuildHeight || y2 < minBuildHeight || y2 > maxBuildHeight) {
                context.getSender().sendMessage(text("Y is out of build height range: " + minBuildHeight + " ~ " + maxBuildHeight, RED));
                return false;
            }

            net.minecraft.core.BlockPos first = new net.minecraft.core.BlockPos(context.getInteger("x1"), y1, context.getInteger("z1"));
            net.minecraft.core.BlockPos second = new net.minecraft.core.BlockPos(context.getInteger("x2"), y2, context.getInteger("z2"));
            boolean disabled = context.getBoolean("disabled");
            PortalNoLightSavedData data = PortalNoLightSavedData.get(level);
            int changed = data.setRegion(first, second, disabled);
            if (changed == 0) {
                context.getSender().sendMessage(text(disabled ? "That region is already no-light" : "That region has no saved no-light rule", YELLOW));
                return true;
            }

            refreshRegion(level, data.getTouchedChunks(first, second));
            context.getSender().sendMessage(
                text(disabled ? "Disabled Nether portal and End portal light in region" : "Restored Nether portal and End portal light in region", GREEN)
                    .append(text(", saved regions: " + data.getRegionCount(), GRAY))
            );
            return true;
        }
    }

    @Override
    public boolean requires(@NotNull CommandSourceStack source) {
        return hasPermission(source.getSender(), "use", PERMISSION) || source.getSender().hasPermission(PERMISSION);
    }
}
