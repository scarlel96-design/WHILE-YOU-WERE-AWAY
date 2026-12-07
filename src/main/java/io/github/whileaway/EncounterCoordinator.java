package io.github.whileaway;

import io.github.whileaway.core.EncounterTempo;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.EncounterTempo.Window;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Main-server-thread exclusion for optional authored events, not campaign authority. */
public final class EncounterCoordinator {
    private static final Map<ServerPlayer,Window> WINDOWS=new WeakHashMap<>();
    private EncounterCoordinator(){}
    private static long now(ServerPlayer p){return p.getServer().overworld().getGameTime();}
    public static boolean context(ServerPlayer p){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isSleeping()
                &&p.level().dimension().equals(Level.OVERWORLD)&&StoryConfig.ENCOUNTERS.get()
                &&StoryStorage.available(p.getServer())&&!SceneRecovery.busy(p)
                &&NarrativeData.get(p.getServer()).optionalEncounterAllowed(p.getUUID(),now(p));
    }
    public static boolean blocked(ServerPlayer p){return EncounterTempo.blocked(WINDOWS.get(p),now(p));}
    public static boolean mayOffer(ServerPlayer p){return context(p)&&!blocked(p);}
    public static boolean reserve(ServerPlayer p,Kind kind){
        if(!context(p))return false;
        var w=EncounterTempo.claim(WINDOWS.get(p),kind,now(p));
        if(w==null)return false;
        WINDOWS.put(p,w);return true;
    }
    public static boolean active(ServerPlayer p,Kind kind){
        return context(p)&&EncounterTempo.active(WINDOWS.get(p),kind,now(p));
    }
}
