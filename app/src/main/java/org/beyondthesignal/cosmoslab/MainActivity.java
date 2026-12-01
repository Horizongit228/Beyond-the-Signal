package org.beyondthesignal.cosmoslab;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.location.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final double C = 299792458.0;
    private static final int MAX_ROWS = 100000;
    private static final String HEADER = "utc_ms,elapsed_realtime_ns,kind,constellation,svid,azimuth_deg,elevation_deg,cn0_dbhz,carrier_hz,used_in_fix,pseudorange_rate_mps,rate_uncertainty_mps,doppler_est_hz";
    private final ArrayList<String> rows = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LocationManager lm;
    private boolean running;
    private boolean statusRegistered, rawRegistered;
    private long rawCount, dropped;
    private TextView state, info, satText, rawText;
    private Button start, export;
    private Sky sky;
    private GnssStatus latest;
    private String fix = "—";
    private final int bg = Color.rgb(7,16,25), cyan = Color.rgb(103,232,249);
    private int dp(float x) { return (int)(getResources().getDisplayMetrics().density*x+0.5f); }
    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); t.setPadding(0,dp(5),0,dp(5)); return t;
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        lm = (LocationManager)getSystemService(LOCATION_SERVICE);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(16),dp(16),dp(20));
        scroll.addView(root);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets a = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(a.left,a.top,a.right,a.bottom); return insets;
            });
        }
        root.addView(text("COSMOS LAB / BEYOND THE SIGNAL",22,cyan));
        root.addView(text("Пассивная GNSS-обсерватория · реальные данные · офлайн",14,Color.LTGRAY));
        state=text("Ожидание запуска",16,cyan); root.addView(state);
        LinearLayout controls = new LinearLayout(this);
        start=new Button(this); start.setText("Начать"); controls.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        export=new Button(this); export.setText("CSV"); controls.addView(export,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(controls);
        info=text("Спутники: —",16,Color.WHITE); root.addView(info);
        sky=new Sky(); root.addView(sky,new LinearLayout.LayoutParams(-1,dp(290)));
        root.addView(text("GPS • Galileo • ГЛОНАСС • BeiDou • другие",12,Color.LTGRAY));
        root.addView(text("Сигналы: C/N₀ (дБ-Гц), частота (МГц)",15,cyan));
        satText=text("Нет измерений",13,Color.WHITE); root.addView(satText);
        root.addView(text("Сырые измерения и оценка Доплера (Гц)",15,cyan));
        rawText=text("Нет измерений",13,Color.WHITE); root.addView(rawText);
        root.addView(text("Доплер рассчитан из скорости псевдодальности; включает дрейф часов приёмника. Отсутствие данных не означает помехи. CSV без широты/долготы; хранится в памяти до экспорта.",12,Color.LTGRAY));
        setContentView(scroll);
        start.setOnClickListener(v->{ if(running) stop(); else requestStart(); });
        export.setOnClickListener(v->{
            if(rows.isEmpty()){ Toast.makeText(this,"Нет данных для экспорта",Toast.LENGTH_SHORT).show(); return; }
            stop();
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE,"cosmos-lab-"+System.currentTimeMillis()+".csv"); startActivityForResult(i,42);
        });
    }
    private void requestStart(){
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},7);
        } else begin();
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){
        super.onRequestPermissionsResult(code,p,g);
        if(code==7 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) begin();
        else if(code==7) state.setText("Нужно разрешение на точную геолокацию.");
    }
    private void begin(){
        if(running) return;
        try {
            if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){ state.setText("Включи геолокацию в настройках."); return; }
            latest=null; fix="—"; rawCount=0; rawText.setText("Ожидаем сырые измерения"); satText.setText("Ожидаем спутники"); sky.invalidate();
            running=true;
            statusRegistered=lm.registerGnssStatusCallback(statusCb,handler);
            try { rawRegistered=lm.registerGnssMeasurementsCallback(rawCb,handler); }
            catch(RuntimeException e){ rawRegistered=false; }
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,loc,Looper.getMainLooper());
            state.setText("Наблюдение • статус "+(statusRegistered?"OK":"недоступен")+" • raw "+(rawRegistered?"ожидание":"недоступен"));
            start.setText("Стоп"); updateInfo();
        } catch(RuntimeException e){ stop(); state.setText("Ошибка запуска: "+e.getClass().getSimpleName()); }
    }
    private void stop(){
        if(running){
            running=false;
            try { lm.removeUpdates(loc); } catch(RuntimeException ignored){}
            if(statusRegistered) try { lm.unregisterGnssStatusCallback(statusCb); } catch(RuntimeException ignored){}
            if(rawRegistered) try { lm.unregisterGnssMeasurementsCallback(rawCb); } catch(RuntimeException ignored){}
            statusRegistered=false; rawRegistered=false;
            start.setText("Начать"); state.setText("Остановлено • данные сохранены в памяти"); updateInfo();
        }
    }
    @Override protected void onPause(){ stop(); super.onPause(); }
    @Override protected void onDestroy(){ stop(); super.onDestroy(); }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==42 && result==RESULT_OK && data!=null && data.getData()!=null){
            try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
                if(out==null) throw new java.io.IOException("no stream");
                out.write((HEADER+"\n").getBytes(StandardCharsets.UTF_8));
                for(String r:rows) out.write((r+"\n").getBytes(StandardCharsets.UTF_8));
                state.setText("CSV экспортирован: "+rows.size()+" строк");
            } catch(Exception e){ state.setText("Ошибка экспорта: "+e.getClass().getSimpleName()); }
        }
    }
    private final LocationListener loc=new LocationListener(){
        public void onLocationChanged(Location l){ if(!running)return; fix=l.hasAccuracy()?String.format(Locale.US,"%.1f м",l.getAccuracy()):"—"; updateInfo(); }
        public void onProviderEnabled(String p){}
        public void onProviderDisabled(String p){ if(LocationManager.GPS_PROVIDER.equals(p)){ stop(); state.setText("Геолокация отключена"); } }
        public void onStatusChanged(String p,int s,Bundle b){}
    };
    private static String system(int type){
        switch(type){
            case GnssStatus.CONSTELLATION_GPS:return "GPS";
            case GnssStatus.CONSTELLATION_GLONASS:return "GLONASS";
            case GnssStatus.CONSTELLATION_GALILEO:return "Galileo";
            case GnssStatus.CONSTELLATION_BEIDOU:return "BeiDou";
            case GnssStatus.CONSTELLATION_QZSS:return "QZSS";
            case GnssStatus.CONSTELLATION_SBAS:return "SBAS";
            case 7:return "NavIC";
            default:return "Unknown";
        }
    }
    private static String f(double n){return Double.isFinite(n)?String.format(Locale.US,"%.3f",n):"";}
    private static String shown(double n){return Double.isFinite(n)?String.format(Locale.US,"%.1f",n):"—";}
    private void add(String row){if(rows.size()<MAX_ROWS) rows.add(row);else dropped++;}
    private void updateInfo(){
        int n=latest==null?0:latest.getSatelliteCount(), used=0;
        if(latest!=null)for(int i=0;i<n;i++)if(latest.usedInFix(i))used++;
        info.setText("Спутники: "+n+" | в решении: "+used+"\nТочность: "+fix+" | raw эпох: "+rawCount+"\nCSV: "+rows.size()+" строк"+(dropped>0?" | пропущено: "+dropped:""));
    }
    private final GnssStatus.Callback statusCb=new GnssStatus.Callback(){
        @Override public void onSatelliteStatusChanged(GnssStatus s){
            if(!running)return;
            latest=s; long now=System.currentTimeMillis(), elapsed=android.os.SystemClock.elapsedRealtimeNanos();
            StringBuilder t=new StringBuilder();
            for(int i=0;i<s.getSatelliteCount();i++){
                double hz=s.hasCarrierFrequencyHz(i)?s.getCarrierFrequencyHz(i):Double.NaN;
                String sys=system(s.getConstellationType(i)); int id=s.getSvid(i);
                t.append(sys).append(' ').append(id).append("  ").append(shown(s.getCn0DbHz(i))).append(" dB-Hz  ").append(shown(hz/1e6)).append(" MHz").append(s.usedInFix(i)?"  ✓":"").append('\n');
                add(now+","+elapsed+",status,"+sys+","+id+","+f(s.getAzimuthDegrees(i))+","+f(s.getElevationDegrees(i))+","+f(s.getCn0DbHz(i))+","+f(hz)+","+s.usedInFix(i)+",,,");
            }
            satText.setText(t.length()>0?t.toString():"Спутников пока нет");
            sky.invalidate(); updateInfo();
        }
    };
    private final GnssMeasurementsEvent.Callback rawCb=new GnssMeasurementsEvent.Callback(){
        @Override public void onStatusChanged(int status){if(running)state.setText("GNSS raw статус: "+status);}
        @Override public void onGnssMeasurementsReceived(GnssMeasurementsEvent event){
            if(!running)return;
            rawCount++; long now=System.currentTimeMillis(), elapsed=android.os.SystemClock.elapsedRealtimeNanos();
            StringBuilder t=new StringBuilder();
            for(GnssMeasurement m:event.getMeasurements()){
                double hz=m.hasCarrierFrequencyHz()?m.getCarrierFrequencyHz():Double.NaN;
                double rate=m.getPseudorangeRateMetersPerSecond(), uncertainty=m.getPseudorangeRateUncertaintyMetersPerSecond();
                double doppler=-rate*hz/C;
                String sys=system(m.getConstellationType()); int id=m.getSvid();
                t.append(sys).append(' ').append(id).append("  ").append(shown(doppler)).append(" Hz  |  ").append(shown(rate)).append(" м/с\n");
                add(now+","+elapsed+",raw,"+sys+","+id+",,,"+f(m.getCn0DbHz())+","+f(hz)+",,"+f(rate)+","+f(uncertainty)+","+f(doppler));
            }
            rawText.setText(t.length()>0?t.toString():"Пустая эпоха");
            state.setText("Наблюдение • raw данные получены"); updateInfo();
        }
    };
    private class Sky extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Sky(){super(MainActivity.this);}
        private int satColor(int s){
            switch(s){
                case GnssStatus.CONSTELLATION_GPS:return Color.rgb(96,165,250);
                case GnssStatus.CONSTELLATION_GALILEO:return Color.rgb(251,191,36);
                case GnssStatus.CONSTELLATION_GLONASS:return Color.rgb(248,113,113);
                case GnssStatus.CONSTELLATION_BEIDOU:return Color.rgb(74,222,128);
                default:return Color.LTGRAY;
            }
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c); float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(25);
            if(r<=0)return;
            p.setColor(Color.rgb(38,69,84)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1));
            for(int i=1;i<=3;i++)c.drawCircle(x,y,r*i/3f,p);
            for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(x,y,x+(float)Math.sin(a)*r,y-(float)Math.cos(a)*r,p);}
            p.setStyle(Paint.Style.FILL); p.setColor(cyan); p.setTextSize(dp(12)); p.setTextAlign(Paint.Align.CENTER);
            c.drawText("N",x,y-r-dp(6),p); c.drawText("S",x,y+r+dp(15),p); c.drawText("W",x-r-dp(12),y+dp(4),p); c.drawText("E",x+r+dp(12),y+dp(4),p);
            if(latest==null){c.drawText("Нет данных",x,y,p);return;}
            for(int i=0;i<latest.getSatelliteCount();i++){
                float el=latest.getElevationDegrees(i),az=latest.getAzimuthDegrees(i);
                if(!Float.isFinite(el)||!Float.isFinite(az)||el<0||el>90)continue;
                double a=Math.toRadians(az);float d=r*(90-el)/90;
                float sx=x+(float)Math.sin(a)*d,sy=y-(float)Math.cos(a)*d;
                p.setColor(satColor(latest.getConstellationType(i))); c.drawCircle(sx,sy,dp(latest.usedInFix(i)?5:3),p);
                p.setTextSize(dp(10));c.drawText(system(latest.getConstellationType(i)).substring(0,1)+latest.getSvid(i),sx,sy-dp(7),p);
            }
        }
    }
}
