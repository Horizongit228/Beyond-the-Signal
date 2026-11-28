package io.github.horizongit228.bts;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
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
    @Override protected MapCodec<? extends Block> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(CHANNEL); }
    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) return ActionResult.SUCCESS;
        if (player.isSneaking()) {
            int channel = SignalModel.nextChannel(state.get(CHANNEL));
            world.setBlockState(pos, state.with(CHANNEL, channel), Block.NOTIFY_ALL);
            ReceiverSounds.play(world, pos, ReceiverSounds.TUNE, 0.35f);
            player.sendMessage(Text.translatable("message.beyond_the_signal.tuned",
                channel + 1, SignalModel.frequency(channel)), true);
        } else {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (id, inventory, user) -> new ReceiverHandler(id, inventory, world, pos),
                Text.translatable("block.beyond_the_signal.radio_receiver")));
        }
        return ActionResult.CONSUME;
    }
}
