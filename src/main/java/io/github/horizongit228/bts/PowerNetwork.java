package io.github.horizongit228.bts;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Bounded, loaded-chunk-only cable network. No external energy API required. */
public final class PowerNetwork {
    private static final int LIMIT=64;
    private PowerNetwork(){}
    public record Network(boolean solar,List<BlockPos> batteries,boolean filter,boolean amplifier,List<BlockPos> indicators){}
    public record Supply(int mode,int charge,boolean filter,boolean amplifier){}
    public static boolean sunlight(World world,BlockPos pos){
        return world.getRegistryKey().equals(World.OVERWORLD) && !world.isRaining()
            && Math.floorMod(world.getTimeOfDay(),24000)<12000 && world.isSkyVisible(pos.up());
    }
    public static Network find(World world,BlockPos origin){
        Set<BlockPos> seen=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        List<BlockPos> batteries=new ArrayList<>(), indicators=new ArrayList<>();
        boolean solar=false,filter=false,amplifier=false;
        seen.add(origin);queue.add(origin);
        int visited=0;
        while(!queue.isEmpty() && visited++<LIMIT){
            BlockPos current=queue.remove();
            for(Direction dir:Direction.values()){
                BlockPos next=current.offset(dir);
                if(!seen.add(next) || !world.isChunkLoaded(next))continue;
                BlockState state=world.getBlockState(next);
                if(state.isOf(Equipment.CABLE))queue.add(next);
                else if(state.isOf(Equipment.SOLAR))solar|=sunlight(world,next);
                else if(state.isOf(Equipment.BATTERY))batteries.add(next);
                else if(state.isOf(Equipment.FILTER))filter=true;
                else if(state.isOf(Equipment.AMPLIFIER))amplifier=true;
                else if(state.isOf(Equipment.INDICATOR))indicators.add(next);
            }
        }
        return new Network(solar,List.copyOf(batteries),filter,amplifier,List.copyOf(indicators));
    }
    public static Supply supply(World world,Network n,boolean consume){
        int charge=0;BlockPos best=null;
        for(BlockPos b:n.batteries()){
            int level=world.getBlockState(b).get(BatteryBlock.CHARGE);
            if(level>charge){charge=level;best=b;}
        }
        if(n.solar())return new Supply(2,charge,n.filter(),n.amplifier());
        if(best!=null){
            if(consume)world.setBlockState(best,world.getBlockState(best).with(BatteryBlock.CHARGE,charge-1),3);
            return new Supply(1,consume?charge-1:charge,n.filter(),n.amplifier());
        }
        return new Supply(0,0,false,false);
    }
    public static void indicate(World world,Network n,SignalModel.Reading reading){
        int level=switch(reading){
            case REPEATING_SIGNAL,RARE_SIGNAL -> 3;
            case CANDIDATE,NATURAL_PULSAR,SOLAR_BURST,HYDROGEN_LINE -> 2;
            case INTERFERENCE -> 1;
            default -> 0;
        };
        for(BlockPos pos:n.indicators()){
            BlockState s=world.getBlockState(pos);
            if(s.get(IndicatorBlock.LEVEL)!=level)world.setBlockState(pos,s.with(IndicatorBlock.LEVEL,level),3);
        }
    }
}
