package io.github.horizongit228.bts;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
public final class IndicatorBlock extends Block {
    public static final IntProperty LEVEL=IntProperty.of("level",0,3);
    public static final MapCodec<IndicatorBlock> CODEC=createCodec(IndicatorBlock::new);
    public IndicatorBlock(Settings settings){super(settings);setDefaultState(getStateManager().getDefaultState().with(LEVEL,0));}
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(LEVEL);}
}
