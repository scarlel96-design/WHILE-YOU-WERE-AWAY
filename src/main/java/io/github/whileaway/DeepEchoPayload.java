package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DeepEchoPayload(BlockPos origin,int turns,boolean active) implements CustomPacketPayload {
    public static final Type<DeepEchoPayload> TYPE=new Type<>(WhileAway.id("deep_echo"));
    public static final StreamCodec<RegistryFriendlyByteBuf,DeepEchoPayload> CODEC=
            StreamCodec.ofMember(DeepEchoPayload::write,DeepEchoPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeBoolean(active);}
    private static DeepEchoPayload read(RegistryFriendlyByteBuf b){
        return new DeepEchoPayload(b.readBlockPos(),b.readUnsignedByte(),b.readBoolean());
    }
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
