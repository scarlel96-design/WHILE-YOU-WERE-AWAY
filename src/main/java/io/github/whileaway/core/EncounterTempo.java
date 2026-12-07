package io.github.whileaway.core;

/** Fixed, session-local exclusion windows. Failed offers do not spend a window. */
public final class EncounterTempo {
    public static final int REST=200;
    public enum Kind {
        HALL(1400), ANNEX(160), HORIZON(300), TRACE(60), LISTENER(240), DEEP_ECHO(180), EXCAVATION(80), UMBRA(260), DISPATCH(DispatchEchoLogic.TOTAL+1), COLLAPSE(CollapseLogic.TOTAL+1), COLLAPSE_RETURN(CollapseReturnLogic.TOTAL+1), AFTERIMAGE(AfterimageLogic.LIFE), EMPTY_TRAIN(EmptyTrainLogic.TOTAL+1), WEATHER(WeatherAnomalyLogic.TOTAL+1), POST(PostEchoLogic.TOTAL+1), UNCLAIMED(UnclaimedLogic.TOTAL+1), BACKFLOW(BackflowLogic.TOTAL+1), FOREST_ECHO(ForestEchoLogic.TOTAL+1), THICKET(ThicketLogic.LIFE+1), THRESHOLD(ThresholdLogic.TOTAL+1), HOME_ECHO(HomeEchoLogic.TOTAL+1), MEMORY_FRAGMENT(MemoryFragmentLogic.TOTAL+1), WALL_TRACE(ShadowTraceLogic.TOTAL+1), SUPPER(SupperEchoLogic.TOTAL+1), MUSTER(MusterEchoLogic.TOTAL+1), TRANSFER(TransferEchoLogic.TOTAL+1), FISHING(FishingEchoLogic.TOTAL+1), SILTJAW(SiltjawLogic.LIFE+1);
        public final int duration;
        Kind(int duration){this.duration=duration;}
    }
    public record Window(Kind kind,long start,long activeUntil,long restUntil){}
    private EncounterTempo(){}
    public static boolean blocked(Window w,long now){
        return now<0||(w!=null&&(now<w.start()||now<w.restUntil()));
    }
    public static Window claim(Window previous,Kind kind,long now){
        if(kind==null||blocked(previous,now)||now>Long.MAX_VALUE-kind.duration-REST)return null;
        return new Window(kind,now,now+kind.duration,now+kind.duration+REST);
    }
    public static boolean active(Window w,Kind kind,long now){
        return w!=null&&w.kind()==kind&&now>=w.start()&&now<w.activeUntil();
    }
}
