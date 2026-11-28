package io.github.horizongit228.bts;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class RadioReceiverBlock extends Block {
    public static final IntProperty CHANNEL = IntProperty.of("channel", 0, SignalModel.CHANNEL_COUNT - 1);
    public static final MapCodec<RadioReceiverBlock> CODEC = createCodec(RadioReceiverBlock::new);

    public RadioReceiverBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CHANNEL, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CHANNEL);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
                                 PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) return ActionResult.SUCCESS;
        int channel = state.get(CHANNEL);
        if (player.isSneaking()) {
            channel = SignalModel.nextChannel(channel);
            world.setBlockState(pos, state.with(CHANNEL, channel), Block.NOTIFY_ALL);
            player.sendMessage(Text.translatable("message.beyond_the_signal.tuned",
                channel + 1, SignalModel.frequency(channel)), false);
        } else {
            var reading = SignalModel.scan(channel, world.getRegistryKey().equals(World.OVERWORLD),
                world.isSkyVisible(pos.up()), world.isThundering());
            player.sendMessage(Text.translatable("message.beyond_the_signal.scan",
                SignalModel.frequency(channel)), false);
            player.sendMessage(Text.translatable("message.beyond_the_signal." + reading.name().toLowerCase(java.util.Locale.ROOT)), false);
        }
        return ActionResult.CONSUME;
    }
}
