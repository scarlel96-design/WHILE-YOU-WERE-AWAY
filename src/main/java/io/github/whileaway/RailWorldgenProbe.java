package io.github.whileaway;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Opt-in developer probe. Generates only a bounded region in a disposable world.
 * Never enable this command on an existing player save.
 */
public final class RailWorldgenProbe {
    public static final int MAX_RADIUS_CHUNKS = 4;

    private RailWorldgenProbe() {}

    public static int run(ServerPlayer player, int radius) {
        if (!Boolean.getBoolean("whileaway.debug")
                || !Boolean.getBoolean("whileaway.worldgenProbe")
                || !player.serverLevel().dimension().equals(Level.OVERWORLD)
                || radius < 0 || radius > MAX_RADIUS_CHUNKS) {
            return 0;
        }

        ServerLevel level = player.serverLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure office = registry.get(WhileAway.id("rail_signal_office"));
        Structure passage = registry.get(WhileAway.id("rail_maintenance_passage"));
        if (office == null || passage == null) {
            player.sendSystemMessage(Component.literal("WORLDGEN_PROBE missing registered rail structure"));
            return 0;
        }

        int chunkX = player.chunkPosition().x;
        int chunkZ = player.chunkPosition().z;
        int scanned = 0;
        var officeStarts = new ArrayList<StructureStart>();
        var passageStarts = new ArrayList<StructureStart>();

        // getChunk generates terrain. This command is intentionally opt-in and bounded.
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                LevelChunk chunk = level.getChunk(chunkX + dx, chunkZ + dz);
                scanned++;
                StructureStart a = chunk.getStartForStructure(office);
                StructureStart b = chunk.getStartForStructure(passage);
                if (a != null && a.isValid()) {
                    officeStarts.add(a);
                    System.out.println("WORLDGEN_START seed=" + level.getSeed()
                            + " type=rail_signal_office chunk=" + (chunkX + dx) + "," + (chunkZ + dz));
                }
                if (b != null && b.isValid()) {
                    passageStarts.add(b);
                    System.out.println("WORLDGEN_START seed=" + level.getSeed()
                            + " type=rail_maintenance_passage chunk=" + (chunkX + dx) + "," + (chunkZ + dz));
                }
            }
        }

        int officePlaced = 0;
        int passagePlaced = 0;
        for (StructureStart start : officeStarts) {
            if (containsBeam(level, start)) officePlaced++;
        }
        for (StructureStart start : passageStarts) {
            if (containsMaintenanceFurniture(level, start)) passagePlaced++;
        }

        String centerBiome = level.getBiome(player.blockPosition()).unwrapKey()
                .map(key -> key.location().toString()).orElse("unknown");
        String report = "WORLDGEN_PROBE seed=" + level.getSeed()
                + " centerBiome=" + centerBiome
                + " chunkCenter=" + chunkX + "," + chunkZ
                + " radius=" + radius + " scanned=" + scanned
                + " officeStarts=" + officeStarts.size()
                + " officeBlocksFound=" + officePlaced
                + " passageStarts=" + passageStarts.size()
                + " passageBlocksFound=" + passagePlaced;
        System.out.println(report);
        player.sendSystemMessage(Component.literal(report));
        return scanned;
    }

    /** Survey exact story object coordinates in each possible station rotation. */
    static boolean containsStationStoryObjects(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=19||box.getYSpan()!=10||box.getZSpan()!=19)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            for(int turn=0;turn<4;turn++){
                var origin=new BlockPos(turn==1||turn==2?box.maxX():box.minX(),box.minY(),
                        turn==2||turn==3?box.maxZ():box.minZ());
                int[][] offsets={{6,9},{8,6},{3,6},{3,11},{8,13}};
                String[] ids={"station_anchor","signal_relay","warning_note","evacuation_note","personal_note"};
                boolean matches=true;
                for(int i=0;i<offsets.length;i++){
                    int x=offsets[i][0],z=offsets[i][1];
                    var p=switch(turn){case 1->origin.offset(-z,1,x);case 2->origin.offset(-x,1,-z);case 3->origin.offset(z,1,-x);default->origin.offset(x,1,z);};
                    var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock());
                    if(!id.equals(WhileAway.id(ids[i]))||(i==0&&!(level.getBlockEntity(p) instanceof io.github.whileaway.content.StationEntity))){matches=false;break;}
                }
                if(matches)return true;
            }
        }
        return false;
    }

    static boolean containsBeam(ServerLevel level, StructureStart start) {
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if (!bounded(box.getXSpan(), box.getYSpan(), box.getZSpan())) continue;
            var cursor = new BlockPos.MutableBlockPos();
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    for (int y = box.minY(); y <= box.maxY(); y++) {
                        if (level.getBlockState(cursor.set(x, y, z)).is(WhileAway.RAIL_BEAM.get())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    static boolean containsMaintenanceFurniture(ServerLevel level, StructureStart start) {
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if (!bounded(box.getXSpan(), box.getYSpan(), box.getZSpan())) continue;
            boolean table = false, barrel = false;
            var cursor = new BlockPos.MutableBlockPos();
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    for (int y = box.minY(); y <= box.maxY(); y++) {
                        var state = level.getBlockState(cursor.set(x, y, z));
                        if (state.is(Blocks.CRAFTING_TABLE)) table = true;
                        if (state.is(Blocks.BARREL)) barrel = true;
                        if (table && barrel) return true;
                    }
                }
            }
        }
        return false;
    }

    static boolean containsWaitingHall(ServerLevel level, StructureStart start) {
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if (!bounded(box.getXSpan(), box.getYSpan(), box.getZSpan())) continue;
            int magma = 0, repeated = 0;
            var cursor = new BlockPos.MutableBlockPos();
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    for (int y = box.minY(); y <= box.maxY(); y++) {
                        cursor.set(x, y, z);
                        if (level.getBlockState(cursor).is(Blocks.MAGMA_BLOCK)) magma++;
                        if (level.getBlockEntity(cursor) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
                                && sign.getFrontText().getMessage(0, false).getString().equals("02")) repeated++;
                    }
                }
            }
            if (magma >= 15 && repeated >= 2) return true;
        }
        return false;
    }

    static boolean containsObservationAnnex(ServerLevel level, StructureStart start) {
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(!bounded(box.getXSpan(),box.getYSpan(),box.getZSpan()))continue;
            int bulbs=0,levers=0;boolean occupied=false,empty=false;
            var p=new BlockPos.MutableBlockPos();
            for(int x=box.minX();x<=box.maxX();x++)
                for(int z=box.minZ();z<=box.maxZ();z++)
                    for(int y=box.minY();y<=box.maxY();y++){
                        p.set(x,y,z);
                        var state=level.getBlockState(p);
                        if(state.is(Blocks.COPPER_BULB))bulbs++;
                        if(state.is(Blocks.LEVER))levers++;
                        if(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
                                && sign.getFrontText().getMessage(0,false).getString().equals("03")
                                && sign.getFrontText().getMessage(1,false).getString().equals("06:10")){
                            var status=sign.getFrontText().getMessage(2,false).getString();
                            occupied|=status.equals("OCCUPIED");
                            empty|=status.equals("EMPTY");
                        }
                    }
            if(bulbs>=2&&levers>=2&&occupied&&empty)return true;
        }
        return false;
    }

    static boolean containsMuster(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getYSpan()!=8||!((box.getXSpan()==13&&box.getZSpan()==15)||(box.getXSpan()==15&&box.getZSpan()==13)))continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.MusterObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }
    static boolean containsTransfer(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getYSpan()!=9||!((box.getXSpan()==13&&box.getZSpan()==15)||(box.getXSpan()==15&&box.getZSpan()==13)))continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.TransferObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }
    static boolean containsKitchen(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=15||box.getYSpan()!=9||box.getZSpan()!=15)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.KitchenObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }
    static boolean containsWaterworks(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=11||box.getYSpan()!=8||box.getZSpan()!=11)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.WaterworksObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }
    static boolean containsLostProperty(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=13||box.getYSpan()!=8||box.getZSpan()!=13)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.LostPropertyObservation.inspect(level,box)!=null)return true;
            for(int t=0;t<4;t++){
                var s=new io.github.whileaway.content.LostPropertyObservation.Site(new BlockPos(
                        t==1||t==2?box.maxX():box.minX(),box.minY(),t==2||t==3?box.maxZ():box.minZ()),t);
                System.out.println("RAIL_LOST_SIGNATURE_DIAGNOSTIC seed="+level.getSeed()+" "+io.github.whileaway.content.LostPropertyObservation.diagnose(level,s));
            }
        }
        return false;
    }
    static boolean containsPostOffice(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=15||box.getYSpan()!=10||box.getZSpan()!=15)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.PostObservation.inspect(level,box)!=null)return true;
            for(int t=0;t<4;t++){
                var s=new io.github.whileaway.content.PostObservation.Site(new BlockPos(
                        t==1||t==2?box.maxX():box.minX(),box.minY(),t==2||t==3?box.maxZ():box.minZ()),t);
                System.out.println("RAIL_POST_SIGNATURE_DIAGNOSTIC seed="+level.getSeed()+" "+io.github.whileaway.content.PostObservation.diagnose(level,s));
            }
        }
        return false;
    }
    static boolean containsWeatherStation(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=13||box.getYSpan()!=9||box.getZSpan()!=13)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.WeatherObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }

    static boolean containsDispatchArchive(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.getXSpan()!=13||box.getYSpan()!=8||box.getZSpan()!=13)continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.DispatchObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }

    static boolean containsReturnShelter(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(!bounded(box.getXSpan(),box.getYSpan(),box.getZSpan()))continue;
            // This opt-in disposable-world probe may load the intersecting chunks.
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.ShelterObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }

    static boolean containsExcavation(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(!bounded(box.getXSpan(),box.getYSpan(),box.getZSpan()))continue;
            for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)
                for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)level.getChunk(x,z);
            if(io.github.whileaway.content.ExcavationObservation.inspect(level,box)!=null)return true;
        }
        return false;
    }
    /** Survey-only diagnosis. Read final block states; do not repair failed sites. */
    static void diagnoseExcavation(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            int w=box.getXSpan(),d=box.getZSpan();
            if(box.getYSpan()!=6||!((w==9&&d==11)||(w==11&&d==9)))continue;
            var p=new BlockPos.MutableBlockPos();
            for(int t=0;t<4;t++){
                if(w!=(t%2==0?9:11))continue;
                var s=new io.github.whileaway.content.ExcavationObservation.Site(
                        new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                                t==2||t==3?box.maxZ():box.minZ()),t);
                int records=0;int badFloor=0,badAir=0;
                var kinds=new java.util.TreeMap<String,Integer>();
                for(var pos:new BlockPos[]{s.at(2,2,1),s.stopped(),s.absent()})
                    if(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity)records++;
                for(int x=3;x<=5;x++)for(int z=0;z<=10;z++){
                    var floor=level.getBlockState(s.at(x,0,z));
                    if(!floor.is(Blocks.POLISHED_DEEPSLATE)){badFloor++;kinds.merge(floor.getBlock().toString(),1,Integer::sum);}
                    for(int y=1;y<=3;y++){
                        var state=level.getBlockState(s.at(x,y,z));
                        if(!state.isAir()||!state.getFluidState().isEmpty()){badAir++;kinds.merge(state.getBlock().toString(),1,Integer::sum);}
                    }
                }
                for(int end:new int[]{-1,1}){
                    int badRock=0,badHeadroom=0;var mouth=new java.util.TreeMap<String,Integer>();
                    for(int side=-1;side<=1;side++)for(int step=1;step<=2;step++){
                        int x=w==9?box.minX()+4+side:end<0?box.minX()-step:box.maxX()+step;
                        int z=d==9?box.minZ()+4+side:end<0?box.minZ()-step:box.maxZ()+step;
                        var floor=level.getBlockState(p.set(x,box.minY(),z));
                        if(!floor.getFluidState().isEmpty()||!io.github.whileaway.content.DeepEchoSpace.rock(floor)){
                            badRock++;mouth.merge(floor.getBlock().toString(),1,Integer::sum);}
                        for(int y=1;y<=2;y++){
                            var state=level.getBlockState(p.set(x,box.minY()+y,z));
                            if(!state.isAir()||!state.getFluidState().isEmpty()){
                                badHeadroom++;mouth.merge(state.getBlock().toString(),1,Integer::sum);}
                        }
                    }
                    System.out.println("EXCAVATION_FINAL_DETAIL box="+box+" rotation="+t+" signEntities="+records+
                            " badFloor="+badFloor+" badAir="+badAir+" interior="+kinds+
                            " end="+end+" badMouthFloor="+badRock+" badMouthAir="+badHeadroom+" mouth="+mouth);
                }
            }
        }
    }

    /** Disposable survey only. Compare the exact final mouth columns with the original noise model.
     * The difference alone cannot establish whether carving, surface rules or features caused it.
     */
    static void profileExcavation(ServerLevel level,StructureStart start,int rx,int rz){
        var pieces=start.getPieces();
        if(pieces.size()!=1)throw new IllegalStateException("Excavation profile requires one piece");
        var box=pieces.getFirst().getBoundingBox();
        int w=box.getXSpan(),d=box.getZSpan(),y=box.minY();
        if(box.getYSpan()!=6||!((w==9&&d==11)||(w==11&&d==9)))
            throw new IllegalStateException("Excavation profile requires original extent");
        var generator=level.getChunkSource().getGenerator();
        var random=level.getChunkSource().randomState();
        for(int end:new int[]{-1,1})for(int side=-1;side<=1;side++)for(int step=1;step<=2;step++){
            int x=w==9?box.minX()+4+side:end<0?box.minX()-step:box.maxX()+step;
            int z=d==9?box.minZ()+4+side:end<0?box.minZ()-step:box.maxZ()+step;
            if(level.getChunkSource().getChunkNow(x>>4,z>>4)==null)
                throw new IllegalStateException("Excavation profile chunk unavailable");
            var noise=generator.getBaseColumn(x,z,level,random);
            var predicted=new StringBuilder();var actual=new StringBuilder();
            for(int dy=-12;dy<=2;dy++){
                int yy=y+dy;
                if(yy<level.getMinBuildHeight()||yy>=level.getMaxBuildHeight()){
                    predicted.append('X');actual.append('X');continue;
                }
                predicted.append(profileCell(noise.getBlock(yy)));
                actual.append(profileCell(level.getBlockState(new BlockPos(x,yy,z))));
            }
            System.out.println("RAIL_BATCH_EXCAVATION_COLUMN seed="+level.getSeed()+" region="+rx+","+rz+
                    " end="+end+" side="+side+" step="+step+" x="+x+" y="+y+" z="+z+
                    " noise="+predicted+" final="+actual);
        }
    }
    private static char profileCell(net.minecraft.world.level.block.state.BlockState s){
        if(!s.getFluidState().isEmpty())return 'X';
        if(s.isAir())return 'A';
        return io.github.whileaway.content.DeepEchoSpace.rock(s)?'R':'X';
    }

    /** Disposable survey only. Inspect the actual dry approach after full generation. */
    static boolean containsExcavationApproach(ServerLevel level,StructureStart start){
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            int width=box.getXSpan(),depth=box.getZSpan();
            if(box.getYSpan()!=6||!((width==9&&depth==11)||(width==11&&depth==9)))continue;
            for(int x=(box.minX()-2)>>4;x<=(box.maxX()+2)>>4;x++)
                for(int z=(box.minZ()-2)>>4;z<=(box.maxZ()+2)>>4;z++)level.getChunk(x,z);
            var cursor=new BlockPos.MutableBlockPos();
            if(io.github.whileaway.core.ExcavationTerrain.mouthOpen(box.minX(),box.minY(),box.minZ(),width,depth,(x,y,z)->{
                var state=level.getBlockState(cursor.set(x,y,z));
                var cell=io.github.whileaway.core.ExcavationTerrain.Cell.OTHER;
                if(state.getFluidState().isEmpty()){
                    if(state.isAir())cell=io.github.whileaway.core.ExcavationTerrain.Cell.AIR;
                    else if(io.github.whileaway.content.DeepEchoSpace.rock(state))
                        cell=io.github.whileaway.core.ExcavationTerrain.Cell.ROCK;
                }
                return cell;
            }))return true;
        }
        return false;
    }
    private static boolean bounded(int x, int y, int z) {
        return x > 0 && z > 0 && y > 0 && x <= 32 && z <= 32 && y <= 24;
    }
}
