package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Source and token bind the three visual phases and cancellation. */
public record TransferEchoPayload(BlockPos origin,int turns,long token,int phase) implements CustomPacketPayload {
    public static final Type<TransferEchoPayload> TYPE=new Type<>(WhileAway.id("transfer_echo"));
    public static final StreamCodec<RegistryFriendlyByteBuf,TransferEchoPayload> CODEC=
            StreamCodec.ofMember(TransferEchoPayload::write,TransferEchoPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeLong(token);b.writeByte(phase);}
    private static TransferEchoPayload read(RegistryFriendlyByteBuf b){return new TransferEchoPayload(b.readBlockPos(),b.readUnsignedByte(),b.readLong(),b.readUnsignedByte());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
