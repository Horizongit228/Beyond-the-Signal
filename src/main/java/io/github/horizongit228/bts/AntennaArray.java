package io.github.horizongit228.bts;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Fixed 3x3 stepped reflector; mount steers its simulated beam. */
public final class AntennaArray {
    private AntennaArray(){}
    public record Status(boolean present,boolean complete,boolean clear,int direction,int tilt) {
        public boolean aligned(long day){return complete && clear && SignalModel.aligned(direction,tilt,day);}
    }
    public static boolean complete(World world,BlockPos base){
        if(!world.getBlockState(base).isOf(Equipment.MOUNT) || !world.getBlockState(base.up()).isOf(Equipment.MAST)
            || !world.getBlockState(base.up(2)).isOf(Equipment.MAST)
            || !world.getBlockState(base.up(3)).isOf(Equipment.FEED)) return false;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            if(x==0 && z==0)continue;
            int y=(x!=0 && z!=0)?3:2;
            if(!world.getBlockState(base.add(x,y,z)).isOf(Equipment.DISH)) return false;
        }
        return true;
    }
    public static Status find(World world,BlockPos receiver){
        Status best=new Status(false,false,false,0,0);
        int distance=Integer.MAX_VALUE;
        for(int x=-4;x<=4;x++)for(int y=-1;y<=1;y++)for(int z=-4;z<=4;z++){
            BlockPos pos=receiver.add(x,y,z);
            if(!world.isChunkLoaded(pos))continue;
            BlockState s=world.getBlockState(pos);
            if(!s.isOf(Equipment.MOUNT))continue;
            boolean ready=complete(world,pos), clear=world.isSkyVisible(pos.up(4));
            int d=x*x+y*y+z*z;
            if((ready && !best.complete()) || (ready==best.complete() && d<distance)){
                best=new Status(true,ready,clear,s.get(AntennaMountBlock.FACING).getHorizontal(),s.get(AntennaMountBlock.TILT));distance=d;
            }
        }
        return best;
    }
}
