package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-to-client presentation cue only. */
public record AnnexEchoPayload(BlockPos origin,int turns) implements CustomPacketPayload {
    public static final Type<AnnexEchoPayload> TYPE=new Type<>(WhileAway.id("annex_echo"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AnnexEchoPayload> CODEC=
            StreamCodec.ofMember(AnnexEchoPayload::write,AnnexEchoPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);}
    private static AnnexEchoPayload read(RegistryFriendlyByteBuf b){
        return new AnnexEchoPayload(b.readBlockPos(),b.readUnsignedByte());
    }
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
