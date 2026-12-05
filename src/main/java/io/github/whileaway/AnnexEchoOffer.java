package io.github.whileaway;

import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.core.AnnexParadoxLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-main-thread, session-only rate limit for optional visual cues. */
public final class AnnexEchoOffer {
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private AnnexEchoOffer(){}
    public static boolean offer(ServerPlayer p,AnnexObservation.Site site){
        if(!EncounterCoordinator.mayOffer(p)||!p.isAlive()||p.isCreative()||p.isSpectator()||p.isSleeping()
                ||!p.level().dimension().equals(Level.OVERWORLD)
                ||!StoryStorage.available(p.getServer())||SceneRecovery.busy(p)
                ||!StoryConfig.ENCOUNTERS.get()||!AnnexObservation.intact(p.serverLevel(),site)
                ||!site.inCorridor(p.blockPosition())
                ||!AnnexObservation.paradoxSpaceClear(p.serverLevel(),site))return false;
        long now=p.serverLevel().getGameTime();
        if(!AnnexParadoxLogic.canOffer(now,LAST.getOrDefault(p,-1L)))return false;
        if(!EncounterCoordinator.reserve(p,Kind.ANNEX))return false;
        LAST.put(p,now);
        PacketDistributor.sendToPlayer(p,new AnnexEchoPayload(site.origin(),site.turns()));
        return true;
    }
}
