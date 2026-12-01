package org.beyondthesignal.cosmoslab;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class SignalWatch {
    static final long LIMIT=16L*1024*1024;
    final File file;
    private BufferedWriter out;
    private String session="";
    private final Map<String,Track> tracks=new LinkedHashMap<>();
    private final Set<String> announced=new HashSet<>();
    private final ArrayDeque<String> recent=new ArrayDeque<>();
    private int count;
    private boolean error;
    private static final class Track {
        long last, lastAnomaly;
        int disc, repeats;
        double doppler=Double.NaN,sigma;
        String signature="";
        final ArrayDeque<Double> intervals=new ArrayDeque<>();
    }
    SignalWatch(File f){file=f;}
    void begin(String id){
        close();session=id;tracks.clear();announced.clear();recent.clear();count=0;error=false;
        if(file.length()>=LIMIT){error=true;return;}
        try{boolean fresh=file.length()==0;out=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file,true),StandardCharsets.UTF_8));
            if(fresh){out.write("utc_ms,elapsed_realtime_ns,session_id,signal,event,carrier_hz,doppler_hz,detail");out.newLine();out.flush();}
        }catch(IOException e){error=true;close();}
    }
    void close(){if(out!=null){try{out.close();}catch(IOException e){error=true;}out=null;}}
    private static String num(double x){return Double.isFinite(x)?String.format(Locale.US,"%.3f",x):"";}
    private static String csv(String x){return "\""+x.replace("\"","\u0022\u0022")+"\"";}
    private boolean emit(long now,long ns,String key,String type,double hz,double doppler,String detail){
        count++;recent.addFirst(type+" • "+key+" • "+detail);while(recent.size()>6)recent.removeLast();
        if(out!=null){try{
            out.write(now+","+ns+","+session+","+csv(key)+","+type+","+num(hz)+","+num(doppler)+","+csv(detail));out.newLine();out.flush();
            if(file.length()>=LIMIT){error=true;close();}
        }catch(IOException e){error=true;close();}}
        return announced.add(key+"|"+type);
    }
    boolean observe(long now,long ns,String key,int constellation,double hz,double doppler,double sigma,int disc,String flags,String signature,boolean jump){
        boolean news=false;
        Track t=tracks.get(key);if(t==null){if(tracks.size()>=256)return false;t=new Track();tracks.put(key,t);}
        boolean suspect=flags.contains("GPS_FREQ_CHECK")||flags.contains("CLOCK_VALUE_CHECK")||flags.contains("UNKNOWN_CONSTELLATION")||flags.contains("SVID_CHECK");
        if(suspect){
            news|=emit(now,ns,key,"METADATA_CHECK",hz,doppler,flags);
            if(t.lastAnomaly>0&&ns>t.lastAnomaly){
                double dt=(ns-t.lastAnomaly)/1e9;
                if(dt>=1&&dt<=300){t.intervals.add(dt);while(t.intervals.size()>5)t.intervals.removeFirst();}
                else t.intervals.clear();
                if(t.intervals.size()>=3){
                    double mean=0;for(double a:t.intervals)mean+=a;mean/=t.intervals.size();
                    double max=0;for(double a:t.intervals)max=Math.max(max,Math.abs(a-mean));
                    if(max<=Math.max(.05,mean*.01)&&!announced.contains(key+"|PERIODIC"))
                        news|=emit(now,ns,key,"PERIODIC",hz,doppler,"interval_s="+num(mean)+"; max_deviation_s="+num(max));
                }
            }
            t.lastAnomaly=ns;
            if(signature.equals(t.signature)){t.repeats++;if(t.repeats==2)news|=emit(now,ns,key,"IDENTICAL_METADATA",hz,doppler,"3 identical reported tuples");}else t.repeats=0;
        }
        if(jump&&!announced.contains("CLOCK|CLOCK_DISCONTINUITY"))
            news|=emit(now,ns,"CLOCK","CLOCK_DISCONTINUITY",Double.NaN,Double.NaN,"hardware discontinuity="+disc);
        if(t.last>0&&ns>t.last){
            double dt=(ns-t.last)/1e9;
            if(dt>15)news|=emit(now,ns,key,"REAPPEARED",hz,doppler,"gap_s="+num(dt));
            if(dt<=5&&disc==t.disc&&flags.isEmpty()&&Double.isFinite(doppler)&&Double.isFinite(t.doppler)&&Double.isFinite(sigma)&&Double.isFinite(t.sigma)){
                double threshold=Math.max(100*dt,6*Math.hypot(sigma,t.sigma)*hz/299792458.0);
                if(Math.abs(doppler-t.doppler)>threshold)news|=emit(now,ns,key,"DOPPLER_JUMP",hz,doppler,"delta_hz="+num(doppler-t.doppler));
            }
        }
        t.last=ns;t.disc=disc;t.doppler=flags.isEmpty()?doppler:Double.NaN;t.sigma=sigma;t.signature=signature;
        return news;
    }
    String summary(){
        StringBuilder s=new StringBuilder("События сеанса: "+count+" • эвристики, не доказательство внешнего сигнала");
        if(error)s.append("\nЖурнал событий недоступен или достиг лимита 16 МиБ");
        for(String a:recent)s.append('\n').append(a);return s.toString();
    }
}
