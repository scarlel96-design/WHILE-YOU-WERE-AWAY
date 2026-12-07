package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Identity-bound server-to-client event start or cancellation. */
public record EmptyTrainPayload(BlockPos origin,int turns,long token,boolean active) implements CustomPacketPayload {
    public static final Type<EmptyTrainPayload> TYPE=new Type<>(WhileAway.id("empty_train"));
    public static final StreamCodec<RegistryFriendlyByteBuf,EmptyTrainPayload> CODEC=
            StreamCodec.ofMember(EmptyTrainPayload::write,EmptyTrainPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeLong(token);b.writeBoolean(active);}
    private static EmptyTrainPayload read(RegistryFriendlyByteBuf b){return new EmptyTrainPayload(b.readBlockPos(),b.readUnsignedByte(),b.readLong(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
