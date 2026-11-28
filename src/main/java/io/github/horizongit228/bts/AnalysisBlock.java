package io.github.horizongit228.bts;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
public final class AnalysisBlock extends Block {
    public static final MapCodec<AnalysisBlock> CODEC=createCodec(AnalysisBlock::new);
    public AnalysisBlock(Settings s){super(s);}
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    @Override protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
        if(world.isClient)return ActionResult.SUCCESS;
        var stack=player.getMainHandStack();
        var component=stack.get(DataComponentTypes.CUSTOM_DATA);
        if(!stack.isOf(Equipment.RECORDING) || component==null){
            player.sendMessage(Text.translatable("message.beyond_the_signal.analysis_help"),false);return ActionResult.CONSUME;
        }
        var nbt=component.copyNbt();
        String bits=nbt.getString("bits"), check=SurveyModel.checksum(bits);
        if(bits.isEmpty() || bits.length()>1024 || !bits.matches("[01]{8}( [01]{8})*")){
            player.sendMessage(Text.translatable("message.beyond_the_signal.bad_recording"),false);return ActionResult.CONSUME;
        }
        String type=nbt.getString("reading");
        if(type.isEmpty())type=nbt.getBoolean("rare")?"rare_signal":"repeating_signal";
        boolean verified=nbt.contains("crc") && check.equals(nbt.getString("crc"));
        player.sendMessage(Text.translatable("message.beyond_the_signal.analysis",nbt.getString("frequency"),nbt.getLong("day"),
            Text.translatable("gui.beyond_the_signal.status."+type),bits.split(" ").length),false);
        player.sendMessage(Text.translatable(verified?"message.beyond_the_signal.crc_ok":"message.beyond_the_signal.crc_unknown",check),false);
        return ActionResult.CONSUME;
    }
}
