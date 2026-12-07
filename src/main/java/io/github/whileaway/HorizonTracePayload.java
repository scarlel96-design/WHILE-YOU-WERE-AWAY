package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-selected, short, non-physical revisit cue. */
public record HorizonTracePayload(BlockPos origin,int turns) implements CustomPacketPayload {
    public static final Type<HorizonTracePayload> TYPE=new Type<>(WhileAway.id("horizon_trace"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HorizonTracePayload> CODEC=
            StreamCodec.ofMember(HorizonTracePayload::write,HorizonTracePayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);}
    private static HorizonTracePayload read(RegistryFriendlyByteBuf b){
        return new HorizonTracePayload(b.readBlockPos(),b.readUnsignedByte());
    }
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
