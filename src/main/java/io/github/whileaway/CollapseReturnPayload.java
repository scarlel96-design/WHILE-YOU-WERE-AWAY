package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Separate packet type. A return cancellation cannot cancel the original collapse. */
public record CollapseReturnPayload(BlockPos origin,int turns,boolean active) implements CustomPacketPayload {
    public static final Type<CollapseReturnPayload> TYPE=new Type<>(WhileAway.id("collapse_return"));
    public static final StreamCodec<RegistryFriendlyByteBuf,CollapseReturnPayload> CODEC=
            StreamCodec.ofMember(CollapseReturnPayload::write,CollapseReturnPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeBoolean(active);}
    private static CollapseReturnPayload read(RegistryFriendlyByteBuf b){return new CollapseReturnPayload(b.readBlockPos(),b.readUnsignedByte(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
