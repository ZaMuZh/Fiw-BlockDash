package com.fiw.miniworld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;
record MicroBreak(BlockPos host,int index) implements CustomPayload{
    static final Id<MicroBreak> ID=new Id<>(MiniWorld.id("break_cell"));
    static final PacketCodec<RegistryByteBuf,MicroBreak> CODEC=PacketCodec.of(
        (p,buf)->{buf.writeBlockPos(p.host);buf.writeVarInt(p.index);},
        buf->new MicroBreak(buf.readBlockPos(),buf.readVarInt()));
    @Override public Id<? extends CustomPayload> getId(){return ID;}
}
