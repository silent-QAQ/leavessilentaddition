package org.leavesmc.leaves.protocol.aprilfools;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.aprilfools.AprilFoolsPlayerState;
import org.leavesmc.leaves.LeavesConfig;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.core.LeavesProtocol;
import org.leavesmc.leaves.protocol.core.ProtocolHandler;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;

@LeavesProtocol.Register(namespace = "aprilfools")
public class AprilFoolsProtocol implements LeavesProtocol {

    public static final String PROTOCOL_ID = "aprilfools";
    public static final String PROTOCOL_VERSION = ProtocolUtils.buildProtocolVersion(PROTOCOL_ID);

    @Contract("_ -> new")
    public static Identifier id(String path) {
        return Identifier.tryBuild(PROTOCOL_ID, path);
    }

    private static @NotNull CompoundTag createConfigTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("protocol_version", PROTOCOL_VERSION);
        tag.putBoolean("pickaxe_block", LeavesConfig.modify.aprilFools.pickaxeBlock);
        tag.putBoolean("place_block", LeavesConfig.modify.aprilFools.placeBlock);
        tag.putBoolean("survival_drops", LeavesConfig.modify.aprilFools.useSurvivalDrops);
        tag.putBoolean("place_block_consume_item_entities", LeavesConfig.modify.aprilFools.placeBlockConsumeItemEntities);
        tag.putBoolean("pickaxe_block_break_unbreakable", LeavesConfig.modify.aprilFools.pickaxeBlockBreakUnbreakable);
        return tag;
    }

    @ProtocolHandler.PlayerJoin
    public static void onPlayerJoin(@NotNull ServerPlayer player) {
        sendState(player);
    }

    @ProtocolHandler.PayloadReceiver(payload = AprilFoolsClientHelloPayload.class)
    private static void handleClientHello(@NotNull ServerPlayer player, @NotNull AprilFoolsClientHelloPayload payload) {
        AprilFoolsPlayerState.setSupport(player, payload.version(), payload.nbt());
    }

    @ProtocolHandler.PlayerLeave
    public static void onPlayerLeave(@NotNull ServerPlayer player) {
        AprilFoolsPlayerState.remove(player);
    }

    public static void sendState(@NotNull ServerPlayer player) {
        ProtocolUtils.sendPayloadPacket(player, new AprilFoolsHelloPayload(PROTOCOL_VERSION, createConfigTag()));
    }

    public static void broadcastState() {
        for (ServerPlayer player : MinecraftServer.getServer().getPlayerList().getPlayers()) {
            if (AprilFoolsPlayerState.supportsAprilFoolsBlocks(player)) {
                sendState(player);
            }
        }
    }

    @Override
    public boolean isActive() {
        return LeavesConfig.protocol.aprilFools.enable;
    }

    public record AprilFoolsHelloPayload(String version, CompoundTag nbt) implements LeavesCustomPayload {

        @ID
        private static final Identifier HELLO_ID = id("hello");

        @Codec
        private static final StreamCodec<FriendlyByteBuf, AprilFoolsHelloPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.version());
                buf.writeNbt(payload.nbt());
            },
            buffer -> new AprilFoolsHelloPayload(buffer.readUtf(64), buffer.readNbt())
        );
    }

    public record AprilFoolsClientHelloPayload(String version, CompoundTag nbt) implements LeavesCustomPayload {

        @ID
        private static final Identifier CLIENT_HELLO_ID = id("client_hello");

        @Codec
        private static final StreamCodec<FriendlyByteBuf, AprilFoolsClientHelloPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.version());
                buf.writeNbt(payload.nbt());
            },
            buffer -> new AprilFoolsClientHelloPayload(buffer.readUtf(64), buffer.readNbt())
        );
    }
}
