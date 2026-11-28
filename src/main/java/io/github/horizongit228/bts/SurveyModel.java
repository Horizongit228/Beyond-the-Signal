package io.github.horizongit228.bts;

/** Expanded fictional astronomy model, deterministic in game time. */
public final class SurveyModel {
    private SurveyModel(){}
    public static SignalModel.Reading observe(int channel,boolean overworld,boolean sky,boolean storm,boolean rain,
                                                boolean aligned,boolean powered,boolean filter,boolean amplifier,long day,long time){
        var basic=SignalModel.observe(channel,overworld,sky,storm,aligned && powered,day,time);
        if(basic==SignalModel.Reading.NO_SKY || basic==SignalModel.Reading.NO_SOURCE || basic==SignalModel.Reading.INTERFERENCE)return basic;
        if(rain && !filter && channel!=5 && channel!=SignalModel.rareChannel(day))return SignalModel.Reading.INTERFERENCE;
        if(basic!=SignalModel.Reading.NOISE)return basic;
        if(channel==0 && Math.floorMod(time,80)<40)return SignalModel.Reading.NATURAL_PULSAR;
        if(channel==1 && Math.floorMod(day,4)==2 && Math.floorMod(time,24000)<12000)return SignalModel.Reading.SOLAR_BURST;
        if(channel==3 && (powered || amplifier))return SignalModel.Reading.HYDROGEN_LINE;
        return basic;
    }
    public static int strength(SignalModel.Reading reading,int channel,long seed,boolean amplifier){
        int base=SignalModel.observedPower(reading,channel,seed);
        if(reading==SignalModel.Reading.NO_SKY || reading==SignalModel.Reading.NO_SOURCE || reading==SignalModel.Reading.INTERFERENCE)return base;
        return Math.min(100,base+(amplifier?12:0));
    }
    public static boolean recordable(SignalModel.Reading r){
        return switch(r){case REPEATING_SIGNAL,RARE_SIGNAL,NATURAL_PULSAR,SOLAR_BURST,HYDROGEN_LINE -> true;default -> false;};
    }
    public static String checksum(String bits){
        java.util.zip.CRC32 crc=new java.util.zip.CRC32();
        crc.update(bits.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        return String.format(java.util.Locale.ROOT,"%08X",crc.getValue());
    }
    public static int targetDirection(long day){return Math.floorMod(day,4);}
    public static int targetTilt(long day){return Math.floorMod(day/4,3);}
}
