package io.github.horizongit228.bts;

/** Pure, deterministic prototype simulation; no network or external radio data. */
public final class SignalModel {
    private static final String[] FREQUENCIES = {
        "1418.0", "1418.5", "1419.0", "1419.5", "1420.0", "1420.4", "1420.8", "1421.2"
    };
    public static final int CHANNEL_COUNT = FREQUENCIES.length;

    public enum Reading { NO_SKY, NO_SOURCE, INTERFERENCE, NOISE, CANDIDATE, REPEATING_SIGNAL, RARE_SIGNAL, NATURAL_PULSAR, SOLAR_BURST, HYDROGEN_LINE }

    private SignalModel() {}

    public static String frequency(int channel) {
        return FREQUENCIES[channel];
    }

    public static int nextChannel(int channel) {
        return (channel + 1) % CHANNEL_COUNT;
    }

    /** Relative spectral power 0..100. Noise is reproducible for a given sample seed. */
    public static int power(int channel, boolean overworld, boolean openSky, boolean thunder, long seed) {
        Reading reading = scan(channel, overworld, openSky, thunder);
        int noise = new java.util.Random(seed + channel * 92821L).nextInt(19);
        return switch (reading) {
            case NO_SKY, NO_SOURCE -> noise / 4;
            case INTERFERENCE -> 48 + noise * 2;
            case NOISE -> 8 + noise;
            case CANDIDATE -> 40 + noise;
            case NATURAL_PULSAR -> 32 + noise;
            case SOLAR_BURST -> 45 + noise;
            case HYDROGEN_LINE -> 25 + noise;
            case REPEATING_SIGNAL, RARE_SIGNAL -> 82 + noise;
        };
    }

    public static boolean aligned(int direction,int tilt,long day){
        return direction==Math.floorMod(day,4) && tilt==Math.floorMod(day/4,3);
    }
    public static boolean rareWindow(long day,long time){
        return Math.floorMod(day,3)==1 && Math.floorMod(time,24000)>=13000 && Math.floorMod(time,24000)<19000;
    }
    public static int rareChannel(long day){return Math.floorMod(day/3,2)==0?2:7;}
    public static Reading observe(int channel,boolean overworld,boolean sky,boolean storm,boolean aligned,long day,long time){
        Reading basic=scan(channel,overworld,sky,storm);
        if(basic==Reading.NO_SKY || basic==Reading.NO_SOURCE || basic==Reading.INTERFERENCE)return basic;
        if(aligned && rareWindow(day,time) && channel==rareChannel(day))return Reading.RARE_SIGNAL;
        return basic==Reading.REPEATING_SIGNAL && !aligned?Reading.CANDIDATE:basic;
    }
    public static int observedPower(Reading reading,int channel,long seed){
        int noise=new java.util.Random(seed+channel*92821L).nextInt(19);
        return switch(reading){
            case NO_SKY, NO_SOURCE -> noise/4;
            case INTERFERENCE -> 48+noise*2;
            case NOISE -> 8+noise;
            case CANDIDATE -> 40+noise;
            case NATURAL_PULSAR -> 32+noise;
            case SOLAR_BURST -> 45+noise;
            case HYDROGEN_LINE -> 25+noise;
            case REPEATING_SIGNAL, RARE_SIGNAL -> 82+noise;
        };
    }

    public static Reading scan(int channel, boolean overworld, boolean openSky, boolean thunder) {
        if (channel < 0 || channel >= CHANNEL_COUNT) throw new IllegalArgumentException("Invalid channel");
        if (!overworld) return Reading.NO_SOURCE;
        if (!openSky) return Reading.NO_SKY;
        if (thunder) return Reading.INTERFERENCE;
        if (channel == 5) return Reading.REPEATING_SIGNAL;
        if (channel == 4 || channel == 6) return Reading.CANDIDATE;
        return Reading.NOISE;
    }
}
