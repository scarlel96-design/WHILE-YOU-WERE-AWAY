package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-to-client visual offer or cancellation. */
public record CollapsePayload(BlockPos origin,int turns,boolean active) implements CustomPacketPayload {
    public static final Type<CollapsePayload> TYPE=new Type<>(WhileAway.id("collapse_event"));
    public static final StreamCodec<RegistryFriendlyByteBuf,CollapsePayload> CODEC=
            StreamCodec.ofMember(CollapsePayload::write,CollapsePayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeBoolean(active);}
    private static CollapsePayload read(RegistryFriendlyByteBuf b){return new CollapsePayload(b.readBlockPos(),b.readUnsignedByte(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
