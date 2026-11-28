package io.github.horizongit228.bts;

/** A completely local fictional exchange; no networking or external services. */
public final class ContactProtocol {
    public static final int STAGES=5;
    private static final String[] REPLIES={
        "YOUR CARRIER IS STABLE",
        "YOUR SKY IS NOT OUR SKY",
        "YOUR WORLD HAS A BOUNDARY WE CANNOT CROSS",
        "WE OBSERVE THE GRID NOT THE STARS",
        "DO NOT STOP LISTENING"
    };
    private ContactProtocol(){}
    public static boolean validStage(int stage){return stage>=1 && stage<=STAGES;}
    public static int nextStage(int completed){return completed>=0 && completed<STAGES?completed+1:0;}
    public static long delay(int stage){
        if(!validStage(stage))throw new IllegalArgumentException("Invalid stage");
        return 600L+400L*(stage-1);
    }
    public static String reply(int stage){
        if(!validStage(stage))throw new IllegalArgumentException("Invalid stage");
        return REPLIES[stage-1];
    }
    public static boolean ready(long now,long sent,int stage){
        return validStage(stage) && sent>=0 && now>=sent && now-sent>=delay(stage);
    }
}
