package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Only the server may offer or cancel the presentation. No client acknowledgement. */
public record HorizonPayload(BlockPos origin,int turns,boolean active) implements CustomPacketPayload {
    public static final Type<HorizonPayload> TYPE=new Type<>(WhileAway.id("horizon_event"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HorizonPayload> CODEC=
            StreamCodec.ofMember(HorizonPayload::write,HorizonPayload::read);
    private void write(RegistryFriendlyByteBuf b){b.writeBlockPos(origin);b.writeByte(turns);b.writeBoolean(active);}
    private static HorizonPayload read(RegistryFriendlyByteBuf b){
        return new HorizonPayload(b.readBlockPos(),b.readUnsignedByte(),b.readBoolean());
    }
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
