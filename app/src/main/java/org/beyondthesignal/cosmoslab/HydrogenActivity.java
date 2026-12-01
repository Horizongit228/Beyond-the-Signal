package org.beyondthesignal.cosmoslab;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import android.text.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public class HydrogenActivity extends Activity {
    private static final double F0=1420405751.77,C=299792458.0;
    private static final double MIN=1400e6,MAX=1427e6;
    private TextView result,report;
    private EditText frequency;
    private Spectrum plot;
    private volatile boolean loading;
    private double[] x=new double[0],y=new double[0];
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(0,dp(6),0,dp(6));return t;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(Color.rgb(7,16,25));
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(40),dp(16),dp(40));scroll.addView(root);setContentView(scroll);
        root.addView(text("H I / 1420 MHz",26));
        root.addView(text("Линия нейтрального водорода: 1420,40575177 МГц (21 см). Встроенный GNSS-приёмник не сканирует этот диапазон. Здесь нет живого RF-приёма.",15));
        root.addView(text("Калькулятор радиальной скорости · наблюдаемая частота (МГц)",15));
        frequency=new EditText(this);frequency.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);frequency.setText("1420.40575177");root.addView(frequency);
        result=text("",16);root.addView(result);
        frequency.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int before,int count){calculate();}public void afterTextChanged(Editable e){}});
        calculate();
        root.addView(text("Реальные записи внешнего SDR",19));
        root.addView(text("Импорт CSV rtl_power: date,time,low_hz,high_hz,step_hz,samples,power… Или двухколоночный CSV frequency_hz,power_db. Диапазон 1400–1427 МГц. Мощность в единицах файла, без абсолютной калибровки.",13));
        Button open=new Button(this);open.setText("Импорт спектра CSV");root.addView(open);
        open.setOnClickListener(v->{if(loading)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,55);});
        report=text("Нет импортированных измерений",14);root.addView(report);
        plot=new Spectrum();root.addView(plot,new LinearLayout.LayoutParams(-1,dp(260)));
        root.addView(text("Усреднение в линейной шкале относительной мощности; максимум не доказывает линию H I. Сравнивай с фоновым и внецелевым наблюдением, учитывай RFI и калибровку частоты. Скорость топоцентрическая по приближению v=c(f₀−f)/f₀, без поправок на Землю/LSR.",13));
        Button back=new Button(this);back.setText("Назад к GNSS");root.addView(back);back.setOnClickListener(v->finish());
    }
    private void calculate(){
        try{double hz=Double.parseDouble(frequency.getText().toString().replace(',','.'))*1e6;
            if(!Double.isFinite(hz)||hz<MIN||hz>MAX)throw new NumberFormatException();
            result.setText(String.format(Locale.US,"Сдвиг: %+.2f Гц\nРадиальная скорость: %+.3f км/с\nДлина волны: %.2f см",hz-F0,C*(F0-hz)/F0/1000,C/hz*100));
        }catch(Exception e){result.setText("Введи частоту 1400–1427 МГц");}
    }
    private static final class Bin{
        double max=Double.NEGATIVE_INFINITY,sum;long n;
        void add(double db){if(n==0){max=db;sum=1;}else if(db>max){sum=sum*Math.pow(10,(max-db)/10)+1;max=db;}else sum+=Math.pow(10,(db-max)/10);n++;}
        double mean(){return max+10*Math.log10(sum/n);}
    }
    private static void bin(TreeMap<Long,Bin> map,double hz,double db){
        if(!Double.isFinite(hz)||!Double.isFinite(db)||hz<MIN||hz>MAX||db< -1000||db>1000)return;
        long key=Math.round(hz/100.0)*100L;
        if(map.size()>=100000&&!map.containsKey(key))return;
        map.computeIfAbsent(key,k->new Bin()).add(db);
    }
    @Override protected void onActivityResult(int request,int status,Intent data){
        super.onActivityResult(request,status,data);
        if(request!=55||status!=RESULT_OK||data==null||data.getData()==null)return;
        final android.net.Uri uri=data.getData();loading=true;report.setText("Чтение файла…");x=new double[0];y=new double[0];plot.invalidate();
        new Thread(()->{
            TreeMap<Long,Bin> map=new TreeMap<>();long lines=0,bad=0,chars=0;boolean limited=false;
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IOException("empty stream");
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(new FilterInputStream(in){
                    long remaining=32L*1024*1024;
                    @Override public int read()throws IOException{if(remaining<=0)throw new IOException("32 MiB limit");int b=super.read();if(b!=-1)remaining--;return b;}
                    @Override public int read(byte[] b,int off,int len)throws IOException{if(remaining<=0)throw new IOException("32 MiB limit");int n=super.read(b,off,(int)Math.min(len,remaining));if(n>0)remaining-=n;return n;}
                },StandardCharsets.UTF_8))){
                    String line;
                    while((line=reader.readLine())!=null){
                        lines++;chars+=line.length();if(lines>200000||chars>32L*1024*1024){limited=true;break;}
                        if(line.trim().isEmpty()||line.trim().startsWith("#"))continue;
                        String[] a=line.trim().split(",");
                        try{
                            if(a.length==2){bin(map,Double.parseDouble(a[0].trim()),Double.parseDouble(a[1].trim()));}
                            else if(a.length>=7){
                                double lo=Double.parseDouble(a[2].trim()),hi=Double.parseDouble(a[3].trim()),step=Double.parseDouble(a[4].trim());
                                if(!Double.isFinite(lo)||!Double.isFinite(hi)||!Double.isFinite(step)||hi<=lo||step<=0)throw new NumberFormatException();
                                for(int j=6;j<a.length;j++){double hz=lo+(j-6)*step;if(hz>=hi+step*.5)break;bin(map,hz,Double.parseDouble(a[j].trim()));}
                            }else bad++;
                        }catch(NumberFormatException e){bad++;}
                    }
                }
                if(map.isEmpty())throw new IOException("нет числовых данных в диапазоне 1400–1427 МГц");
                double[] fx=new double[map.size()],py=new double[map.size()];int i=0,peak=0;for(Map.Entry<Long,Bin> e:map.entrySet()){fx[i]=e.getKey();py[i]=e.getValue().mean();if(py[i]>py[peak])peak=i;i++;}
                final String message=String.format(Locale.US,"Импорт: %d частотных корзин (100 Гц), строк %d, пропущено %d.\nМаксимум: %.6f МГц / %.2f dB (единицы файла).%s",fx.length,lines,bad,fx[peak]/1e6,py[peak],limited||map.size()>=100000?" Лимит импорта достигнут.":"");
                runOnUiThread(()->{x=fx;y=py;report.setText(message);plot.invalidate();loading=false;});
            }catch(Exception e){runOnUiThread(()->{report.setText("Импорт не выполнен: "+e.getMessage());loading=false;});}
        }).start();
    }
    private class Spectrum extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Spectrum(){super(HydrogenActivity.this);}
        protected void onDraw(Canvas c){
            super.onDraw(c);float l=dp(55),r=getWidth()-dp(12),t=dp(20),b=getHeight()-dp(30);if(r<=l||b<=t)return;
            p.setTextSize(dp(11));p.setColor(Color.LTGRAY);
            if(x.length==0){c.drawText("Импортируй реальные данные SDR",dp(8),getHeight()/2f,p);return;}
            double xmin=x[0],xmax=x[x.length-1];if(xmax==xmin){xmin-=100;xmax+=100;}
            double ymin=Arrays.stream(y).min().orElse(0),ymax=Arrays.stream(y).max().orElse(1);if(ymax-ymin<1)ymax=ymin+1;
            for(int i=0;i<5;i++){float yy=b-(b-t)*i/4;p.setColor(Color.DKGRAY);c.drawLine(l,yy,r,yy,p);p.setColor(Color.LTGRAY);c.drawText(String.format(Locale.US,"%.1f",ymin+(ymax-ymin)*i/4),dp(2),yy,p);}
            if(F0>=xmin&&F0<=xmax){float xx=l+(float)((F0-xmin)/(xmax-xmin))*(r-l);p.setColor(Color.YELLOW);c.drawLine(xx,t,xx,b,p);c.drawText("H I",xx,t,p);}
            p.setColor(Color.CYAN);for(int i=0;i<x.length;i++){float xx=l+(float)((x[i]-xmin)/(xmax-xmin))*(r-l),yy=b-(float)((y[i]-ymin)/(ymax-ymin))*(b-t);c.drawPoint(xx,yy,p);}
            p.setColor(Color.LTGRAY);c.drawText(String.format(Locale.US,"%.3f MHz",xmin/1e6),l,b+dp(17),p);String end=String.format(Locale.US,"%.3f",xmax/1e6);c.drawText(end,r-p.measureText(end),b+dp(17),p);
        }
    }
}
