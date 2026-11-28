package io.github.horizongit228.bts;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class AntennaMountBlock extends Block {
    public static final MapCodec<AntennaMountBlock> CODEC=createCodec(AntennaMountBlock::new);
    public static final DirectionProperty FACING=Properties.HORIZONTAL_FACING;
    public static final IntProperty TILT=IntProperty.of("tilt",0,2);
    public AntennaMountBlock(Settings s){
        super(s); setDefaultState(getStateManager().getDefaultState().with(FACING,Direction.NORTH).with(TILT,1));
    }
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(FACING,TILT);}
    @Override public BlockState getPlacementState(ItemPlacementContext ctx){return getDefaultState().with(FACING,ctx.getHorizontalPlayerFacing());}
    @Override protected BlockState rotate(BlockState state,BlockRotation rotation){return state.with(FACING,rotation.rotate(state.get(FACING)));}
    @Override protected BlockState mirror(BlockState state,BlockMirror mirror){return rotate(state,mirror.getRotation(state.get(FACING)));}
    @Override protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
        if(world.isClient)return ActionResult.SUCCESS;
        state=player.isSneaking()?state.with(TILT,(state.get(TILT)+1)%3):state.with(FACING,state.get(FACING).rotateYClockwise());
        world.setBlockState(pos,state,Block.NOTIFY_ALL);
        ReceiverSounds.play(world,pos,ReceiverSounds.TUNE,.3f);
        player.sendMessage(Text.translatable("message.beyond_the_signal.antenna",
            Text.translatable("direction.beyond_the_signal."+state.get(FACING).asString()),30+30*state.get(TILT),
            Text.translatable(AntennaArray.complete(world,pos)?"message.beyond_the_signal.array_ready":"message.beyond_the_signal.array_incomplete")),false);
        return ActionResult.CONSUME;
    }
}
