package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Identity-bound server-to-client event start or cancellation. */
public record MemoryFragmentPayload(BlockPos origin,int turns,long token,boolean active) implements CustomPacketPayload {
    public static final Type<MemoryFragmentPayload> TYPE=new Type<>(WhileAway.id("memory_fragment"));
    public static final StreamCodec<RegistryFriendlyByteBuf,MemoryFragmentPayload> CODEC=
            StreamCodec.ofMember(MemoryFragmentPayload::write,MemoryFragmentPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeLong(token);b.writeBoolean(active);}
    private static MemoryFragmentPayload read(RegistryFriendlyByteBuf b){return new MemoryFragmentPayload(b.readBlockPos(),b.readUnsignedByte(),b.readLong(),b.readBoolean());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
