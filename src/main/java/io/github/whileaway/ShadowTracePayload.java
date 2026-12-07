package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Identity-bound server-to-client event start or cancellation. */
public record ShadowTracePayload(BlockPos origin,int turns,long token,boolean active) implements CustomPacketPayload {
    public static final Type<ShadowTracePayload> TYPE=new Type<>(WhileAway.id("wall_trace"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ShadowTracePayload> CODEC=
            StreamCodec.ofMember(ShadowTracePayload::write,ShadowTracePayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeLong(token);b.writeBoolean(active);}
    private static ShadowTracePayload read(RegistryFriendlyByteBuf b){return new ShadowTracePayload(b.readBlockPos(),b.readUnsignedByte(),b.readLong(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
