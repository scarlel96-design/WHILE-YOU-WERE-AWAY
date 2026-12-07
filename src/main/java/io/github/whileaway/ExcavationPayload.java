package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ExcavationPayload(BlockPos origin,int turns) implements CustomPacketPayload {
    public static final Type<ExcavationPayload> TYPE=new Type<>(WhileAway.id("excavation"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ExcavationPayload> CODEC=
            StreamCodec.ofMember(ExcavationPayload::write,ExcavationPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);}
    private static ExcavationPayload read(RegistryFriendlyByteBuf b){return new ExcavationPayload(b.readBlockPos(),b.readUnsignedByte());}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
