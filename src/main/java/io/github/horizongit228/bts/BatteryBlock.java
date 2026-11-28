package io.github.horizongit228.bts;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

public final class BatteryBlock extends Block {
    public static final IntProperty CHARGE=IntProperty.of("charge",0,15);
    public static final MapCodec<BatteryBlock> CODEC=createCodec(BatteryBlock::new);
    public BatteryBlock(Settings settings){super(settings);setDefaultState(getStateManager().getDefaultState().with(CHARGE,0));}
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(CHARGE);}
    @Override protected void onBlockAdded(BlockState state,World world,BlockPos pos,BlockState oldState,boolean notify){
        super.onBlockAdded(state,world,pos,oldState,notify);
        if(!world.isClient && !oldState.isOf(this))world.scheduleBlockTick(pos,this,40);
    }
    @Override protected void scheduledTick(BlockState state,ServerWorld world,BlockPos pos,Random random){
        if(state.get(CHARGE)<15 && PowerNetwork.find(world,pos).solar())
            world.setBlockState(pos,state.with(CHARGE,state.get(CHARGE)+1),NOTIFY_ALL);
        world.scheduleBlockTick(pos,this,40);
    }
    @Override protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
        if(!world.isClient)player.sendMessage(Text.translatable("message.beyond_the_signal.battery",state.get(CHARGE)),true);
        return ActionResult.SUCCESS;
    }
}
