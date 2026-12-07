package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Identity-bound server-to-client event start or cancellation. */
public record HomeEchoPayload(BlockPos origin,int turns,long token,boolean active) implements CustomPacketPayload {
    public static final Type<HomeEchoPayload> TYPE=new Type<>(WhileAway.id("home_echo"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HomeEchoPayload> CODEC=
            StreamCodec.ofMember(HomeEchoPayload::write,HomeEchoPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeLong(token);b.writeBoolean(active);}
    private static HomeEchoPayload read(RegistryFriendlyByteBuf b){return new HomeEchoPayload(b.readBlockPos(),b.readUnsignedByte(),b.readLong(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
