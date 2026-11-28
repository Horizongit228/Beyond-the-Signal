package io.github.horizongit228.bts;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class SurveyTool extends Item {
    private final boolean notebook;
    public SurveyTool(Settings settings,boolean notebook){super(settings);this.notebook=notebook;}
    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity player,Hand hand){
        ItemStack stack=player.getStackInHand(hand);
        if(!world.isClient){
            long time=world.getTimeOfDay(),day=Math.floorDiv(time,24000);
            if(notebook){
                Direction aim=Direction.fromHorizontal(SurveyModel.targetDirection(day));
                player.sendMessage(Text.translatable("message.beyond_the_signal.ephemeris",day,
                    Text.translatable("direction.beyond_the_signal."+aim.asString()),30+30*SurveyModel.targetTilt(day)),false);
                player.sendMessage(Text.translatable(SignalModel.rareWindow(day,time)?"message.beyond_the_signal.window_open":"message.beyond_the_signal.window_closed"),false);
                player.sendMessage(Text.translatable("message.beyond_the_signal.window_hint",Math.floorMod(1-day,3)),false);
            }else{
                boolean sky=world.isSkyVisible(player.getBlockPos().up());
                boolean overworld=world.getRegistryKey().equals(World.OVERWORLD);
                int best=0, strength=-1;
                for(int i=0;i<SignalModel.CHANNEL_COUNT;i++){
                    var reading=SurveyModel.observe(i,overworld,sky,world.isThundering(),world.isRaining(),false,false,false,false,day,time);
                    int value=SurveyModel.strength(reading,i,time,false);
                    if(value>strength){strength=value;best=i;}
                }
                player.sendMessage(Text.translatable("message.beyond_the_signal.handheld",SignalModel.frequency(best),strength,
                    Text.translatable(sky?"message.beyond_the_signal.sky_clear":"message.beyond_the_signal.sky_blocked")),true);
                player.getItemCooldownManager().set(this,20);
            }
        }
        return TypedActionResult.success(stack,world.isClient);
    }
}
