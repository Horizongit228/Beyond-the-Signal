package io.github.horizongit228.bts;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Direction;
public final class CalibratorItem extends Item {
    public CalibratorItem(Settings s){super(s);}
    @Override public ActionResult useOnBlock(ItemUsageContext ctx){
        var world=ctx.getWorld();var pos=ctx.getBlockPos();BlockState state=world.getBlockState(pos);
        if(!state.isOf(Equipment.MOUNT))return ActionResult.PASS;
        if(!world.isClient){
            long day=Math.floorDiv(world.getTimeOfDay(),24000);
            world.setBlockState(pos,state.with(AntennaMountBlock.FACING,Direction.fromHorizontal(SurveyModel.targetDirection(day)))
                .with(AntennaMountBlock.TILT,SurveyModel.targetTilt(day)),3);
            if(ctx.getPlayer()!=null)ctx.getPlayer().sendMessage(Text.translatable("message.beyond_the_signal.calibrated"),true);
            ReceiverSounds.play(world,pos,ReceiverSounds.TUNE,.4f);
        }
        return ActionResult.SUCCESS;
    }
}
