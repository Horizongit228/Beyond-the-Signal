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
import java.io.*;
import java.util.*;
import android.graphics.RectF;
import android.view.WindowManager;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final double C = 299792458.0;
    private static final long MAX_BYTES = 64L*1024*1024;
    private static final double MAX_RATE_SIGMA = 2.0;
    private static final double MIN_CN0 = 20.0;
    private static final int HISTORY = 600;
    private File journal;
    private SignalWatch watch;
    private TextView watchText, navText;
    private CheckBox sound;
    private boolean navRegistered;
    private long navCount, lastBeep;
    private android.media.ToneGenerator tone;
    private String exportKind="gnss";
    private File navFile;
    private BufferedWriter navWriter;
    private BufferedWriter writer;
    private String session = "";
    private long sessionRows, startNs;
    private boolean ioFailed, exporting;
    private int lastDiscontinuity = -1;
    private TextView clockText, qualityText;
    private Spinner selector;
    private ArrayAdapter<String> signalAdapter;
    private CheckBox filter;
    private Plot dopplerPlot, frequencyPlot;
    private final Map<String,ArrayDeque<Sample>> history = new LinkedHashMap<>();
    private final ArrayList<Sample> current = new ArrayList<>();
    private static final class Sample {
        String key; int constellation, discontinuity;
        double sec,hz,cn0,doppler,sigma;
        boolean good;
        Sample(String k,int c,int disc,double t,double h,double n,double d,double u,boolean g){
            key=k;constellation=c;discontinuity=disc;sec=t;hz=h;cn0=n;doppler=d;sigma=u;good=g;
        }
    }
    private static final String HEADER = "utc_ms,elapsed_realtime_ns,kind,constellation,svid,azimuth_deg,elevation_deg,cn0_dbhz,carrier_hz,used_in_fix,pseudorange_rate_mps,rate_uncertainty_mps,doppler_est_hz,session_id,clock_time_ns,full_bias_ns,bias_ns,drift_ns_per_s,drift_sigma_ns_per_s,clock_discontinuity,measurement_state,multipath,quality_flags";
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
        journal = new File(getFilesDir(),"observations-v2.csv");
        navFile=new File(getFilesDir(),"navigation-v3.csv");
        watch=new SignalWatch(new File(getFilesDir(),"events-v3.csv"));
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
        root.addView(text("COSMOS LAB 0.3 / BEYOND THE SIGNAL",22,cyan));
        root.addView(text("Пассивная GNSS-обсерватория · реальные данные · офлайн",14,Color.LTGRAY));
        state=text("Ожидание запуска",16,cyan); root.addView(state);
        LinearLayout controls = new LinearLayout(this);
        start=new Button(this); start.setText("Начать"); controls.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        export=new Button(this); export.setText("CSV"); controls.addView(export,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(controls);
        LinearLayout tools=new LinearLayout(this);
        Button hydrogen=new Button(this);hydrogen.setText("1420 MHz");tools.addView(hydrogen,new LinearLayout.LayoutParams(0,-2,1));
        Button events=new Button(this);events.setText("События CSV");tools.addView(events,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(tools);
        hydrogen.setOnClickListener(v->{stop();startActivity(new Intent(this,HydrogenActivity.class));});
        events.setOnClickListener(v->exportFile("events"));
        Button navExport=new Button(this);navExport.setText("Навигационные сообщения CSV");root.addView(navExport);
        navExport.setOnClickListener(v->exportFile("nav"));
        root.addView(text("SIGNAL WATCH • проверка происхождения",18,cyan));
        watchText=text("Нет событий в текущем сеансе",13,Color.WHITE);root.addView(watchText);
        sound=new CheckBox(this);sound.setText("Звук при новом типе аномалии");sound.setTextColor(Color.WHITE);root.addView(sound);
        CheckBox night=new CheckBox(this);night.setText("Ночной режим (тусклый экран)");night.setTextColor(Color.WHITE);root.addView(night);
        night.setOnCheckedChangeListener((control,checked)->{
            WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=checked?0.03f:-1f;getWindow().setAttributes(a);
        });
        navText=text("Навигационные сообщения: ожидание",13,Color.LTGRAY);root.addView(navText);
        info=text("Спутники: —",16,Color.WHITE); root.addView(info);
        sky=new Sky(); root.addView(sky,new LinearLayout.LayoutParams(-1,dp(290)));
        root.addView(text("G GPS • E Galileo • R ГЛОНАСС • C BeiDou • J QZSS • S SBAS • I NavIC",12,Color.LTGRAY));
        clockText=text("Часы приёмника: нет данных",14,cyan); root.addView(clockText);
        qualityText=text("Контроль качества: нет данных",13,Color.WHITE); root.addView(qualityText);
        root.addView(text("Доплер · выбранный сигнал · до 10 минут",16,cyan));
        selector=new Spinner(this);
        signalAdapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new ArrayList<String>());
        signalAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(signalAdapter); root.addView(selector);
        filter=new CheckBox(this); filter.setText("График: только C/N₀ ≥ 20 и σ скорости ≤ 2 м/с, без флагов"); filter.setTextColor(Color.WHITE);
        filter.setChecked(true); root.addView(filter);
        dopplerPlot=new Plot(false); root.addView(dopplerPlot,new LinearLayout.LayoutParams(-1,dp(210)));
        root.addView(text("Карта частот GNSS · C/N₀, дБ-Гц",16,cyan));
        frequencyPlot=new Plot(true); root.addView(frequencyPlot,new LinearLayout.LayoutParams(-1,dp(190)));
        root.addView(text("Точки — заявленные несущие последней raw эпохи, не радиоспектр. Фильтр не удаляет строки CSV.",12,Color.LTGRAY));
        selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){dopplerPlot.invalidate();}
            public void onNothingSelected(AdapterView<?> parent){dopplerPlot.invalidate();}
        });
        filter.setOnCheckedChangeListener((buttonView,checked)->{dopplerPlot.invalidate();frequencyPlot.invalidate();});
        root.addView(text("Сигналы: C/N₀ (дБ-Гц), частота (МГц)",15,cyan));
        satText=text("Нет измерений",13,Color.WHITE); root.addView(satText);
        root.addView(text("Сырые измерения и оценка Доплера (Гц)",15,cyan));
        rawText=text("Нет измерений",13,Color.WHITE); root.addView(rawText);
        root.addView(text("Доплер рассчитан из скорости псевдодальности; включает дрейф часов приёмника. Отсутствие данных не означает помехи. CSV без широты/долготы, сохраняется локально между запусками; лимит 64 МБ. Экспорт останавливает измерения. Время и спутниковые данные тоже чувствительны.",12,Color.LTGRAY));
        setContentView(scroll);
        start.setOnClickListener(v->{ if(running) stop(); else requestStart(); });
        Button clear=new Button(this); clear.setText("Очистить локальный журнал"); root.addView(clear);
        clear.setOnClickListener(v->{
            if(running||exporting){Toast.makeText(this,"Сначала останови наблюдение или экспорт",Toast.LENGTH_SHORT).show();return;}
            new android.app.AlertDialog.Builder(this).setTitle("Удалить локальный CSV?")
                .setMessage("Все сохранённые сеансы будут удалены. Сначала экспортируй нужные данные.")
                .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->{
                    if(!journal.exists()||journal.delete()){sessionRows=0;state.setText("Журнал очищен");updateInfo();}
                    else state.setText("Не удалось удалить журнал");
                }).show();
        });
        updateInfo();
        export.setOnClickListener(v->{
            exportKind="gnss";
            if(!journal.exists() || journal.length()==0){ Toast.makeText(this,"Нет данных для экспорта",Toast.LENGTH_SHORT).show(); return; }
            stop();
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_TITLE,"cosmos-lab-"+System.currentTimeMillis()+".csv"); startActivityForResult(i,42);
        });
    }
    private File chosenFile(String kind){
        if("events".equals(kind))return watch.file;
        if("nav".equals(kind))return navFile;
        return journal;
    }
    private void exportFile(String kind){
        if(exporting)return;
        stop();File file=chosenFile(kind);
        if(!file.exists()||file.length()==0){Toast.makeText(this,"Нет данных для экспорта",Toast.LENGTH_SHORT).show();return;}
        exportKind=kind;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_TITLE,"cosmos-"+kind+"-"+System.currentTimeMillis()+".csv");startActivityForResult(i,42);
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
        if(running || exporting) return;
        try {
            if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){ state.setText("Включи геолокацию в настройках."); return; }
            if(journal.length()>=MAX_BYTES){state.setText("Лимит журнала 64 МБ. Экспортируй CSV и очисти журнал.");return;}
            boolean fresh=journal.length()==0;
            writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(journal,true),StandardCharsets.UTF_8));
            if(fresh){writer.write(HEADER);writer.newLine();writer.flush();}
            session=UUID.randomUUID().toString(); sessionRows=0; ioFailed=false; lastDiscontinuity=-1;
            watch.begin(session);watchText.setText("Новый сеанс • нет событий");
            navCount=0;lastBeep=0;
            navText.setText("Навигационные сообщения: ожидание");
            startNs=android.os.SystemClock.elapsedRealtimeNanos(); history.clear();current.clear();signalAdapter.clear();
            clockText.setText("Часы приёмника: ожидание"); qualityText.setText("Контроль качества: ожидание");
            dopplerPlot.invalidate();frequencyPlot.invalidate();
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            latest=null; fix="—"; rawCount=0; rawText.setText("Ожидаем сырые измерения"); satText.setText("Ожидаем спутники"); sky.invalidate();
            running=true;
            statusRegistered=lm.registerGnssStatusCallback(statusCb,handler);
            try { rawRegistered=lm.registerGnssMeasurementsCallback(rawCb,handler); }
            catch(RuntimeException e){ rawRegistered=false; }
            try{
                if(navFile.length()<SignalWatch.LIMIT){
                    boolean freshNav=navFile.length()==0;
                    navWriter=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(navFile,true),StandardCharsets.UTF_8));
                    if(freshNav){navWriter.write("utc_ms,elapsed_realtime_ns,session_id,svid,type,status,message_id,submessage_id,data_hex");navWriter.newLine();navWriter.flush();}
                    navRegistered=lm.registerGnssNavigationMessageCallback(navCb,handler);
                    if(!navRegistered)closeNav();
                }else navText.setText("Журнал навигации заполнен");
            }catch(Exception e){closeNav();navText.setText("Навигационные сообщения недоступны");}
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,loc,Looper.getMainLooper());
            state.setText("Наблюдение • статус "+(statusRegistered?"OK":"недоступен")+" • raw "+(rawRegistered?"ожидание":"недоступен"));
            start.setText("Стоп"); updateInfo();
        } catch(Exception e){ stop(); closeJournal(); getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); state.setText("Ошибка запуска: "+e.getClass().getSimpleName()); }
    }
    private void stop(){
        if(running){
            running=false;
            try { lm.removeUpdates(loc); } catch(RuntimeException ignored){}
            if(statusRegistered) try { lm.unregisterGnssStatusCallback(statusCb); } catch(RuntimeException ignored){}
            if(rawRegistered) try { lm.unregisterGnssMeasurementsCallback(rawCb); } catch(RuntimeException ignored){}
            statusRegistered=false; rawRegistered=false;
            closeNav();watch.close();
            closeJournal(); getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            start.setText("Начать"); state.setText("Остановлено • журнал на устройстве"); updateInfo();
        }
    }
    @Override protected void onPause(){ stop(); super.onPause(); }
    @Override protected void onDestroy(){stop();if(tone!=null){tone.release();tone=null;}super.onDestroy();}
    private void closeNav(){
        if(navRegistered){try{lm.unregisterGnssNavigationMessageCallback(navCb);}catch(RuntimeException ignored){}navRegistered=false;}
        if(navWriter!=null){try{navWriter.close();}catch(IOException ignored){}navWriter=null;}
    }
    private final GnssNavigationMessage.Callback navCb=new GnssNavigationMessage.Callback(){
        @Override public void onStatusChanged(int status){if(running)navText.setText("Навигационные сообщения: статус "+status+" | "+navCount);}
        @Override public void onGnssNavigationMessageReceived(GnssNavigationMessage m){
            if(!running||navWriter==null)return;
            try{
                StringBuilder hex=new StringBuilder();for(byte b:m.getData())hex.append(String.format(Locale.US,"%02x",b&255));
                navWriter.write(System.currentTimeMillis()+","+android.os.SystemClock.elapsedRealtimeNanos()+","+session+","+m.getSvid()+","+m.getType()+","+m.getStatus()+","+m.getMessageId()+","+m.getSubmessageId()+","+hex);
                navWriter.newLine();navWriter.flush();navCount++;
                navText.setText("Навигационные сообщения: "+navCount+" | тип "+m.getType());
                if(navFile.length()>=SignalWatch.LIMIT){closeNav();navText.setText("Журнал навигации заполнен");}
            }catch(Exception e){closeNav();navText.setText("Ошибка журнала навигации");}
        }
    };
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==42 && result==RESULT_OK && data!=null && data.getData()!=null){
            exporting=true;start.setEnabled(false);export.setEnabled(false);
            final android.net.Uri uri=data.getData();
            final File source=chosenFile(exportKind);
            new Thread(()->{
                String message;
                try(InputStream in=new BufferedInputStream(new FileInputStream(source));OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException("no stream");
                    byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    message="CSV экспортирован";
                }catch(Exception e){message="Ошибка экспорта: "+e.getClass().getSimpleName();}
                final String resultText=message;
                runOnUiThread(()->{exporting=false;start.setEnabled(true);export.setEnabled(true);state.setText(resultText);});
            }).start();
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
    private void add(String row){
        if(writer==null||ioFailed)return;
        try{writer.write(row);writer.newLine();sessionRows++;}catch(IOException e){ioFailed=true;}
    }
    private void closeJournal(){
        if(writer!=null){try{writer.close();}catch(IOException e){ioFailed=true;}writer=null;}
    }
    private boolean flushJournal(){
        try{if(writer!=null)writer.flush();}catch(IOException e){ioFailed=true;}
        if(ioFailed||journal.length()>=MAX_BYTES){
            boolean failed=ioFailed;stop();state.setText(failed?"Ошибка записи журнала":"Лимит 64 МБ достигнут — экспортируй CSV");return false;
        }
        return true;
    }
    private static String prefix(int c){
        switch(c){case 1:return "G";case 2:return "S";case 3:return "R";case 4:return "J";case 5:return "C";case 6:return "E";case 7:return "I";default:return "?";}
    }
    private static int satColor(int c){
        switch(c){case 1:return Color.rgb(96,165,250);case 6:return Color.rgb(251,191,36);case 3:return Color.rgb(248,113,113);case 5:return Color.rgb(74,222,128);default:return Color.LTGRAY;}
    }
    private static boolean near(double hz,double mhz){return Math.abs(hz/1e6-mhz)<0.2;}
    private static String flags(int type,double hz,double cn,double rate,double sigma,int multipath){
        ArrayList<String> out=new ArrayList<>();
        if(!Double.isFinite(cn)||cn<MIN_CN0)out.add("LOW_CN0");
        if(!Double.isFinite(hz)||hz<=0)out.add("NO_FREQ");
        else if(type==GnssStatus.CONSTELLATION_GPS && !(near(hz,1575.42)||near(hz,1227.60)||near(hz,1176.45)))out.add("GPS_FREQ_CHECK");
        if(!Double.isFinite(rate))out.add("NO_RATE");
        if(!Double.isFinite(sigma)||sigma<0||sigma>MAX_RATE_SIGMA)out.add("HIGH_RATE_SIGMA");
        if(multipath==GnssMeasurement.MULTIPATH_INDICATOR_DETECTED)out.add("MULTIPATH");
        return String.join("|",out);
    }
    private void remember(Sample sample){
        ArrayDeque<Sample> q=history.get(sample.key);
        if(q==null){
            if(history.size()>=128)return;
            q=new ArrayDeque<>();history.put(sample.key,q);signalAdapter.add(sample.key);
        }
        q.addLast(sample);
        while(q.size()>HISTORY || (!q.isEmpty()&&sample.sec-q.peekFirst().sec>600))q.removeFirst();
    }
    private void updateInfo(){
        int n=latest==null?0:latest.getSatelliteCount(), used=0;
        if(latest!=null)for(int i=0;i<n;i++)if(latest.usedInFix(i))used++;
        int tracked=0;if(latest!=null)for(int i=0;i<n;i++)if(latest.getCn0DbHz(i)>0)tracked++;
        info.setText("Статус: "+n+" | C/N₀ > 0: "+tracked+" | в решении: "+used+"\nТочность: "+fix+" | raw эпох: "+rawCount+"\nСеанс: "+sessionRows+" строк | журнал: "+shown(journal.length()/1024.0)+" КиБ");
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
                add(now+","+elapsed+",status,"+sys+","+id+","+f(s.getAzimuthDegrees(i))+","+f(s.getElevationDegrees(i))+","+f(s.getCn0DbHz(i))+","+f(hz)+","+s.usedInFix(i)+",,,,"+session+",,,,,,,,,");
            }
            satText.setText(t.length()>0?t.toString():"Спутников пока нет");
            sky.invalidate(); if(flushJournal())updateInfo();
        }
    };
    private final GnssMeasurementsEvent.Callback rawCb=new GnssMeasurementsEvent.Callback(){
        @Override public void onStatusChanged(int status){if(running)state.setText("GNSS raw статус: "+status);}
        @Override public void onGnssMeasurementsReceived(GnssMeasurementsEvent event){
            if(!running)return;
            rawCount++; long now=System.currentTimeMillis(), elapsed=android.os.SystemClock.elapsedRealtimeNanos();
            GnssClock clock=event.getClock();
            double drift=clock.hasDriftNanosPerSecond()?clock.getDriftNanosPerSecond():Double.NaN;
            double driftSigma=clock.hasDriftUncertaintyNanosPerSecond()?clock.getDriftUncertaintyNanosPerSecond():Double.NaN;
            int disc=clock.getHardwareClockDiscontinuityCount();
            boolean jump=lastDiscontinuity!=-1 && disc!=lastDiscontinuity;lastDiscontinuity=disc;
            clockText.setText("Дрейф часов: "+shown(drift)+" нс/с ± "+shown(driftSigma)+" | разрывы: "+disc+(jump?" • СКАЧОК":""));
            String clockFields=clock.getTimeNanos()+","+(clock.hasFullBiasNanos()?Long.toString(clock.getFullBiasNanos()):"")+","+f(clock.hasBiasNanos()?clock.getBiasNanos():Double.NaN)+","+f(drift)+","+f(driftSigma)+","+disc;
            StringBuilder t=new StringBuilder();
            int good=0,bad=0;current.clear();HashSet<String> seen=new HashSet<>();
            boolean newEvent=false;
            double sec=(elapsed-startNs)/1e9;
            for(GnssMeasurement m:event.getMeasurements()){
                double hz=m.hasCarrierFrequencyHz()?m.getCarrierFrequencyHz():Double.NaN;
                double rate=m.getPseudorangeRateMetersPerSecond(), uncertainty=m.getPseudorangeRateUncertaintyMetersPerSecond();
                double doppler=-rate*hz/C;
                String sys=system(m.getConstellationType()); int id=m.getSvid();
                String key=prefix(m.getConstellationType())+id+" / "+(Double.isFinite(hz)?String.format(Locale.US,"%.3f MHz",hz/1e6):"? MHz");
                String flag=flags(m.getConstellationType(),hz,m.getCn0DbHz(),rate,uncertainty,m.getMultipathIndicator());
                if(!seen.add(key))flag+=(flag.isEmpty()?"":"|")+"REPEATED_KEY";
                boolean clockCheck=clock.getTimeNanos()<=1;
                if(clockCheck)flag+=(flag.isEmpty()?"":"|")+"CLOCK_VALUE_CHECK";
                if(m.getConstellationType()==0)flag+=(flag.isEmpty()?"":"|")+"UNKNOWN_CONSTELLATION";
                if(m.getSvid()<=0||(m.getConstellationType()==1&&m.getSvid()>32))flag+=(flag.isEmpty()?"":"|")+"SVID_CHECK";
                String signature=key+"|"+f(m.getCn0DbHz())+"|"+f(rate)+"|"+f(uncertainty)+"|"+clock.getTimeNanos();
                newEvent|=watch.observe(now,elapsed,key,m.getConstellationType(),hz,doppler,uncertainty,disc,flag,signature,jump);
                boolean ok=flag.isEmpty();if(ok)good++;else bad++;
                Sample sample=new Sample(key,m.getConstellationType(),disc,sec,hz,m.getCn0DbHz(),doppler,uncertainty,ok);
                current.add(sample);remember(sample);
                t.append(key).append("  ").append(shown(doppler)).append(" Hz ± ").append(shown(uncertainty*hz/C)).append(" Hz").append(ok?"":" ⚠ "+flag).append('\n');
                add(now+","+elapsed+",raw,"+sys+","+id+",,,"+f(m.getCn0DbHz())+","+f(hz)+",,"+f(rate)+","+f(uncertainty)+","+f(doppler)+","+session+","+clockFields+","+m.getState()+","+m.getMultipathIndicator()+","+flag);
            }
            watchText.setText(watch.summary());
            if(newEvent&&sound.isChecked()&&elapsed-lastBeep>5_000_000_000L){
                try{if(tone==null)tone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,35);tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,150);lastBeep=elapsed;}catch(RuntimeException ignored){}
            }
            rawText.setText(t.length()>0?t.toString():"Пустая эпоха");
            qualityText.setText("Raw: "+good+" прошли фильтр / "+bad+" с флагами. Флаги — проверка качества, не доказательство помех.");
            dopplerPlot.invalidate();frequencyPlot.invalidate();
            if(flushJournal()){state.setText("Наблюдение • raw данные получены");updateInfo();}
        }
    };
    private class Plot extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean frequency;
        Plot(boolean frequency){super(MainActivity.this);this.frequency=frequency;}
        private void label(Canvas c,String t,float x,float y){p.setColor(Color.LTGRAY);p.setTextSize(dp(10));p.setStyle(Paint.Style.FILL);c.drawText(t,x,y,p);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float left=dp(55),right=getWidth()-dp(12),top=dp(12),bottom=getHeight()-dp(28);
            if(right<=left||bottom<=top)return;
            ArrayList<Sample> points=new ArrayList<>();
            if(frequency)points.addAll(current);
            else if(selector.getSelectedItem()!=null){ArrayDeque<Sample> q=history.get(selector.getSelectedItem().toString());if(q!=null)points.addAll(q);}
            double x0=Double.POSITIVE_INFINITY,x1=Double.NEGATIVE_INFINITY,y0=Double.POSITIVE_INFINITY,y1=Double.NEGATIVE_INFINITY;
            for(Sample q:points){
                if(filter.isChecked()&&!q.good)continue;
                double x=frequency?q.hz/1e6:q.sec,y=frequency?q.cn0:q.doppler;
                if(!Double.isFinite(x)||!Double.isFinite(y))continue;
                x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);
            }
            if(!Double.isFinite(x0)){label(c,"Нет измерений для выбранного фильтра",dp(8),getHeight()/2f);return;}
            if(frequency){x0=Math.min(1150,x0);x1=Math.max(1620,x1);y0=Math.min(0,y0);y1=Math.max(55,y1);}
            else {x1=Math.max(x0+1,x1);if(y1-y0<2){double mid=(y1+y0)/2;y0=mid-1;y1=mid+1;}}
            for(int i=0;i<=4;i++){
                float yy=bottom-(bottom-top)*i/4f;
                p.setColor(Color.rgb(38,69,84));p.setStrokeWidth(dp(1));c.drawLine(left,yy,right,yy,p);
                label(c,shown(y0+(y1-y0)*i/4),dp(2),yy+dp(4));
            }
            label(c,shown(x0),left,bottom+dp(17));
            String end=shown(x1)+(frequency?" MHz":" с");p.setTextSize(dp(10));label(c,end,right-p.measureText(end),bottom+dp(17));
            Sample prev=null;float px=0,py=0;
            for(Sample q:points){
                double x=frequency?q.hz/1e6:q.sec,y=frequency?q.cn0:q.doppler;
                if((filter.isChecked()&&!q.good)||!Double.isFinite(x)||!Double.isFinite(y)){prev=null;continue;}
                float xx=left+(float)((x-x0)/(x1-x0))*(right-left);
                float yy=bottom-(float)((y-y0)/(y1-y0))*(bottom-top);
                p.setColor(q.good?satColor(q.constellation):Color.rgb(249,115,22));p.setStrokeWidth(dp(1.5f));
                if(!frequency&&prev!=null&&q.discontinuity==prev.discontinuity&&q.sec>prev.sec&&q.sec-prev.sec<=5)c.drawLine(px,py,xx,yy,p);
                c.drawCircle(xx,yy,dp(frequency?3:2),p);px=xx;py=yy;prev=q;
            }
        }
    }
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
            ArrayList<RectF> labels=new ArrayList<>();
            for(int i=0;i<latest.getSatelliteCount();i++){
                if(latest.getCn0DbHz(i)<=0)continue;
                float el=latest.getElevationDegrees(i),az=latest.getAzimuthDegrees(i);
                if(!Float.isFinite(el)||!Float.isFinite(az)||el<0||el>90)continue;
                double a=Math.toRadians(az);float d=r*(90-el)/90;
                float sx=x+(float)Math.sin(a)*d,sy=y-(float)Math.cos(a)*d;
                p.setColor(satColor(latest.getConstellationType(i))); c.drawCircle(sx,sy,dp(latest.usedInFix(i)?5:3),p);
                p.setTextSize(dp(10));String label=prefix(latest.getConstellationType(i))+latest.getSvid(i);
                float w=p.measureText(label)/2+dp(2), ty=sy-dp(7);
                RectF rect=new RectF(sx-w,ty-dp(10),sx+w,ty+dp(2));
                boolean overlaps=false;for(RectF old:labels)if(RectF.intersects(old,rect)){overlaps=true;break;}
                if(!overlaps){c.drawText(label,sx,ty,p);labels.add(rect);}
            }
        }
    }
}
