package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Presentation-only packet. It grants no authority or persistent progress. */
public record HallEchoPayload(BlockPos center, boolean longZ, boolean active) implements CustomPacketPayload {
    public static final Type<HallEchoPayload> TYPE = new Type<>(WhileAway.id("hall_echo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HallEchoPayload> CODEC =
            StreamCodec.ofMember(HallEchoPayload::write, HallEchoPayload::read);
    private void write(RegistryFriendlyByteBuf b) {
        b.writeBlockPos(center); b.writeBoolean(longZ); b.writeBoolean(active);
    }
    private static HallEchoPayload read(RegistryFriendlyByteBuf b) {
        return new HallEchoPayload(b.readBlockPos(), b.readBoolean(), b.readBoolean());
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
