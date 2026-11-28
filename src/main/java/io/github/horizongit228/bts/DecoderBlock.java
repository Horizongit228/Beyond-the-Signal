package io.github.horizongit228.bts;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
public final class DecoderBlock extends Block {
    public static final MapCodec<DecoderBlock> CODEC=createCodec(DecoderBlock::new);
    public DecoderBlock(Settings s){super(s);}
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    @Override protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
        if(world.isClient)return ActionResult.SUCCESS;
        if(player.getMainHandStack().isOf(Equipment.RECORDING)){
            SignalArchive.decodeItem(player,player.getMainHandStack());
            ReceiverSounds.play(world,pos,ReceiverSounds.DETECT,.4f);
        }else player.sendMessage(Text.translatable("message.beyond_the_signal.decoder_help"),false);
        return ActionResult.CONSUME;
    }
}
