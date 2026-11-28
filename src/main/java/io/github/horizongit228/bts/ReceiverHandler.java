package io.github.horizongit228.bts;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ReceiverHandler extends ScreenHandler {
    private static final int CHANNEL=0, READING=1, AUTO=2, MUTED=3, COUNT=4, BINS=5;
    private static final int ANTENNA=BINS+SignalModel.CHANNEL_COUNT, AIM=ANTENNA+1, TILT=ANTENNA+2, ENERGY=TILT+1, CHARGE=ENERGY+1, MODULES=CHARGE+1, SWEEP=MODULES+1, PROPERTIES=SWEEP+1;
    private final ArrayPropertyDelegate data = new ArrayPropertyDelegate(PROPERTIES);
    private final World world;
    private final BlockPos pos;
    private final PlayerEntity owner;
    private long lastScan = -100;
    private long lastEnergy = -100;
    private int lastEnergyMode=0;
    private boolean lastFilter=false,lastAmplifier=false;
    private SignalModel.Reading lastAudible;
    public ReceiverHandler(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, null, null);
    }
    public ReceiverHandler(int syncId, PlayerInventory inventory, World world, BlockPos pos) {
        super(BeyondTheSignal.RECEIVER_MENU, syncId);
        this.world=world; this.pos=pos; this.owner=inventory.player;
        addProperties(data);
        if (world!=null) {
            data.set(CHANNEL,world.getBlockState(pos).get(RadioReceiverBlock.CHANNEL));
            sample(false);
        }
    }
    public int energy(){return data.get(ENERGY);}
    public int charge(){return data.get(CHARGE);}
    public int modules(){return data.get(MODULES);}
    public boolean sweep(){return data.get(SWEEP)!=0;}
    public int antenna(){return data.get(ANTENNA);}
    public int aim(){return data.get(AIM);}
    public int tilt(){return data.get(TILT);}
    public int channel() { return data.get(CHANNEL); }
    public int count() { return data.get(COUNT); }
    public boolean automatic() { return data.get(AUTO)!=0; }
    public boolean muted() { return data.get(MUTED)!=0; }
    public int power(int i) { return data.get(BINS+i); }
    public SignalModel.Reading reading() {
        return SignalModel.Reading.values()[Math.max(0,Math.min(SignalModel.Reading.values().length-1,data.get(READING)))];
    }
    @Override public boolean canUse(PlayerEntity player) {
        return world==null || (world.getBlockState(pos).getBlock() instanceof RadioReceiverBlock
            && player.getWorld()==world && player.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64);
    }
    @Override public ItemStack quickMove(PlayerEntity player,int slot) { return ItemStack.EMPTY; }
    @Override public boolean onButtonClick(PlayerEntity player,int id) {
        if (world==null || !canUse(player)) return false;
        switch(id) {
            case 0,1 -> {
                int next=Math.floorMod(channel()+(id==0?-1:1),SignalModel.CHANNEL_COUNT);
                world.setBlockState(pos,world.getBlockState(pos).with(RadioReceiverBlock.CHANNEL,next));
                data.set(CHANNEL,next);
                if (!muted()) ReceiverSounds.play(world,pos,ReceiverSounds.TUNE,.25f);
                sample(false);
            }
            case 2 -> { if(world.getTime()-lastScan>=5) sample(true); }
            case 3 -> data.set(AUTO,automatic()?0:1);
            case 4 -> data.set(MUTED,muted()?0:1);
            case 5 -> { sample(false); SignalArchive.record(player,world,pos,channel(),reading()); }
            case 6 -> { data.set(SWEEP,sweep()?0:1); if(sweep())data.set(AUTO,1); }
            default -> { return false; }
        }
        return true;
    }
    @Override public void sendContentUpdates() {
        if(world!=null && canUse(owner)) {
            int current=world.getBlockState(pos).get(RadioReceiverBlock.CHANNEL);
            if(current!=channel()) { data.set(CHANNEL,current); sample(false); }
            if(automatic() && world.getTime()-lastScan>=20){
                if(sweep() && reading()!=SignalModel.Reading.REPEATING_SIGNAL && reading()!=SignalModel.Reading.RARE_SIGNAL){
                    int next=SignalModel.nextChannel(channel());
                    world.setBlockState(pos,world.getBlockState(pos).with(RadioReceiverBlock.CHANNEL,next));
                    data.set(CHANNEL,next);
                }
                sample(true);
            }
        }
        super.sendContentUpdates();
    }
    private void sample(boolean audible) {
        boolean overworld=world.getRegistryKey().equals(World.OVERWORLD);
        var array=AntennaArray.find(world,pos);
        long time=world.getTimeOfDay(), day=Math.floorDiv(time,24000);
        boolean aligned=array.aligned(day);
        var network=PowerNetwork.find(world,pos);
        long now=world.getTime();
        boolean consume=now-lastEnergy>=20;
        var supply=PowerNetwork.supply(world,network,consume);
        if(consume){lastEnergy=now;lastEnergyMode=supply.mode();lastFilter=supply.filter();lastAmplifier=supply.amplifier();}
        else if(supply.mode()==2){lastEnergyMode=2;lastFilter=supply.filter();lastAmplifier=supply.amplifier();}
        else if(lastEnergyMode==2){lastEnergyMode=0;lastFilter=false;lastAmplifier=false;}
        data.set(ENERGY,lastEnergyMode);
        data.set(CHARGE,supply.charge());
        data.set(MODULES,(lastFilter?1:0)|(lastAmplifier?2:0));
        data.set(ANTENNA,!array.present()?0:!array.complete()?1:!array.clear()?2:aligned?4:3);
        data.set(AIM,array.direction());data.set(TILT,array.tilt());
        boolean sky=world.isSkyVisible(pos.up()) || (array.complete() && array.clear()), thunder=world.isThundering();
        long seed=world.getTime()*31+pos.asLong();
        boolean rain=world.isRaining(), powered=lastEnergyMode!=0;
        for(int i=0;i<SignalModel.CHANNEL_COUNT;i++){
            var reading=SurveyModel.observe(i,overworld,sky,thunder,rain,aligned,powered,lastFilter,lastAmplifier,day,time);
            data.set(BINS+i,SurveyModel.strength(reading,i,seed,lastAmplifier));
        }
        var reading=SurveyModel.observe(channel(),overworld,sky,thunder,rain,aligned,powered,lastFilter,lastAmplifier,day,time);
        PowerNetwork.indicate(world,network,reading);
        data.set(READING,reading.ordinal());
        data.set(COUNT,(count()+1)%30000);
        lastScan=world.getTime();
        if(audible && !muted()) {
            if((reading==SignalModel.Reading.REPEATING_SIGNAL || reading==SignalModel.Reading.RARE_SIGNAL) && lastAudible!=reading)
                ReceiverSounds.play(world,pos,ReceiverSounds.DETECT,.65f);
            else if(reading==SignalModel.Reading.INTERFERENCE)
                ReceiverSounds.play(world,pos,ReceiverSounds.INTERFERENCE,.25f);
            else ReceiverSounds.play(world,pos,ReceiverSounds.NOISE,.18f);
            lastAudible=reading;
        }
    }
}
