package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.state.BlockState;

/** Isolated single-seed experiment. Called only after the disposable batch guard consumes its marker. */
final class ExcavationStageProbe {
    private static final int FLOOR=-13;
    private static final int[] XS={99,100,101}, ZS={850,851,863,864};
    private ExcavationStageProbe(){}
    static void run(ServerLevel level){
        if(level.getSeed()!=203||!level.getServer().isDedicatedServer()
                ||!level.getServer().getPlayerList().getPlayers().isEmpty())
            throw new IllegalStateException("Stage experiment requires isolated seed 203");
        for(var status:new ChunkStatus[]{ChunkStatus.NOISE,ChunkStatus.SURFACE,ChunkStatus.CARVERS,ChunkStatus.FULL}){
            // Request only the two chunks that contain the previously observed mouth cells.
            var a=level.getChunkSource().getChunk(6,53,status,true);
            var b=level.getChunkSource().getChunk(6,54,status,true);
            if(a==null||b==null||a.getPersistedStatus()!=status||b.getPersistedStatus()!=status)
                throw new IllegalStateException("Stage experiment lost exact stage: "+status+
                        " actual="+(a==null?"null":a.getPersistedStatus())+","+
                        (b==null?"null":b.getPersistedStatus()));
            for(int x:XS)for(int z:ZS){
                ChunkAccess chunk=(z>>4)==53?a:b;
                var profile=new StringBuilder();
                for(int dy=-12;dy<=2;dy++)profile.append(cell(chunk.getBlockState(new BlockPos(x,FLOOR+dy,z))));
                System.out.println("EXC_STAGE seed=203 stage="+status.getName()+" x="+x+
                        " y="+FLOOR+" z="+z+" profile="+profile);
            }
            // A later request may mutate these same proto-chunks. Only emitted strings are snapshots.
            if(a.getPersistedStatus()!=status||b.getPersistedStatus()!=status)
                throw new IllegalStateException("Stage changed during sampling");
        }
        var type=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("abandoned_excavation"));
        var start=type==null?null:level.getChunk(6,53).getStartForStructure(type);
        if(start==null||!start.isValid()||start.getPieces().size()!=1)
            throw new IllegalStateException("Known excavation start not reproduced");
        var box=start.getPieces().getFirst().getBoundingBox();
        if(box.minX()!=96||box.minY()!=-13||box.minZ()!=852||box.maxX()!=104||box.maxY()!=-8||box.maxZ()!=862)
            throw new IllegalStateException("Known excavation bounds changed");
        boolean physical=RailWorldgenProbe.containsExcavation(level,start);
        boolean open=RailWorldgenProbe.containsExcavationApproach(level,start);
        System.out.println("EXC_STAGE_DONE seed=203 physical="+(physical?1:0)+" open="+(open?1:0));
    }
    private static char cell(BlockState state){
        if(!state.getFluidState().isEmpty())return 'X';
        if(state.isAir())return 'A';
        return io.github.whileaway.content.DeepEchoSpace.rock(state)?'R':'X';
    }
}
