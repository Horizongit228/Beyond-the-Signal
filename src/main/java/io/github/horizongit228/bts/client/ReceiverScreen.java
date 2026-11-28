package io.github.horizongit228.bts.client;

import io.github.horizongit228.bts.ReceiverHandler;
import io.github.horizongit228.bts.SignalModel;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public final class ReceiverScreen extends HandledScreen<ReceiverHandler> {
    private static final int GREEN=0xff87f5b2, DIM=0xff86a6a0;
    private final Deque<int[]> history=new ArrayDeque<>();
    private int seen=-1;
    private ButtonWidget autoButton, muteButton, sweepButton;
    public ReceiverScreen(ReceiverHandler handler,PlayerInventory inv,Text title) {
        super(handler,inv,title);
        backgroundWidth=264; backgroundHeight=256;
    }
    private Text tr(String key) { return Text.translatable("gui.beyond_the_signal."+key); }
    private void send(int id) {
        if(client!=null && client.interactionManager!=null) client.interactionManager.clickButton(handler.syncId,id);
    }
    private ButtonWidget button(String key,int x,int y,int w,int id) {
        return addDrawableChild(ButtonWidget.builder(tr(key),b->send(id)).dimensions(this.x+x,this.y+y,w,18).build());
    }
    @Override protected void init() {
        super.init();
        button("prev",10,192,29,0); button("next",42,192,29,1);
        button("scan",74,192,55,2); autoButton=button("auto_off",132,192,60,3);
        muteButton=button("sound_on",195,192,59,4);
        button("record",176,214,78,5);
        sweepButton=button("sweep_off",176,234,78,6);
    }
    @Override protected void handledScreenTick() {
        super.handledScreenTick();
        if(handler.count()!=seen) {
            seen=handler.count();
            int[] row=new int[SignalModel.CHANNEL_COUNT];
            for(int i=0;i<row.length;i++) row[i]=handler.power(i);
            history.addFirst(row);
            while(history.size()>24) history.removeLast();
        }
        autoButton.setMessage(tr(handler.automatic()?"auto_on":"auto_off"));
        sweepButton.setMessage(tr(handler.sweep()?"sweep_on":"sweep_off"));
        muteButton.setMessage(tr(handler.muted()?"sound_off":"sound_on"));
    }
    @Override protected void drawForeground(DrawContext c,int mx,int my) {}
    @Override protected void drawBackground(DrawContext c,float delta,int mx,int my) {
        int l=x,t=y;
        c.fill(l,t,l+264,t+256,0xff293238);
        c.fill(l+2,t+2,l+262,t+254,0xff101b20);
        c.fill(l+7,t+7,l+257,t+31,0xff233a3b);
        c.drawText(textRenderer,title,l+12,t+11,GREEN,false);
        c.drawText(textRenderer,"BTS / RX-01",l+190,t+11,DIM,false);
        c.drawText(textRenderer,SignalModel.frequency(handler.channel())+" MHz",l+12,t+22,0xffe4f8d3,false);
        c.drawText(textRenderer,tr("power").copy().append(" "+handler.power(handler.channel())+"%"),l+150,t+22,DIM,false);
        int gx=l+12, gy=t+46, gw=240, gh=49, bw=gw/8;
        c.drawText(textRenderer,tr("spectrum"),gx,t+35,DIM,false);
        c.fill(gx,gy,gx+gw,gy+gh,0xff061312);
        for(int j=0;j<=4;j++) {
            int yy=gy+gh-1-j*(gh-1)/4;
            c.fill(gx,yy,gx+gw,yy+1,0xff24423a);
        }
        for(int i=0;i<8;i++) {
            int xx=gx+i*bw, bar=handler.power(i)*(gh-2)/100;
            c.fill(xx,gy,xx+1,gy+gh,0xff24423a);
            if(i==handler.channel()) c.fill(xx+1,gy,xx+bw-1,gy+gh,0x3534df85);
            c.fill(xx+3,gy+gh-1-bar,xx+bw-3,gy+gh-1,i==handler.channel()?GREEN:0xff398b6d);
            c.drawCenteredTextWithShadow(textRenderer,Integer.toString(i+1),xx+bw/2,gy+gh+2,DIM);
        }
        c.drawText(textRenderer,tr("waterfall"),gx,t+110,DIM,false);
        int wy=t+121;
        c.fill(gx,wy,gx+gw,wy+48,0xff071620);
        int n=0;
        for(int[] row:history) {
            if(n>=24)break;
            for(int i=0;i<8;i++) c.fill(gx+i*bw,wy+n*2,gx+(i+1)*bw,wy+n*2+2,heat(row[i]));
            n++;
        }
        c.fill(gx+handler.channel()*bw,wy,gx+handler.channel()*bw+1,wy+48,0xffe5f7df);
        String key=handler.reading().name().toLowerCase(Locale.ROOT);
        c.drawText(textRenderer,tr("status."+key),gx,t+174,handler.reading()==SignalModel.Reading.REPEATING_SIGNAL?0xffffd66b:GREEN,false);
        if(handler.reading()==SignalModel.Reading.RARE_SIGNAL) c.drawText(textRenderer,tr("raw_binary"),gx,t+184,0xffffd66b,false);
        c.drawText(textRenderer,tr("antenna."+handler.antenna()),gx,t+216,DIM,false);
        c.drawText(textRenderer,tr("energy."+handler.energy()).copy().append(" "+handler.charge()+"/15"),gx,t+228,DIM,false);
        c.drawText(textRenderer,tr("modules."+handler.modules()),gx,t+240,DIM,false);
        if(handler.reading()==SignalModel.Reading.REPEATING_SIGNAL)
            c.drawText(textRenderer,"2 / 3 / 5 / 7 / 11 / 13",gx,t+184,0xffffd66b,false);
    }
    private static int heat(int v) {
        int r=Math.min(255,Math.max(0,(v-45)*5));
        int g=Math.min(255,v*3);
        int b=Math.max(15,100-v);
        return 0xff000000|(r<<16)|(g<<8)|b;
    }
}
