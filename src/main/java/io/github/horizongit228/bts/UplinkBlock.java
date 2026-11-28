package io.github.horizongit228.bts;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class UplinkBlock extends Block {
    public static final MapCodec<UplinkBlock> CODEC=createCodec(UplinkBlock::new);
    public UplinkBlock(Settings s){super(s);}
    @Override protected MapCodec<? extends Block> getCodec(){return CODEC;}
    private static void message(PlayerEntity player,String key,Object... values){
        player.sendMessage(Text.translatable("message.beyond_the_signal."+key,values),false);
    }
    @Override protected ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,BlockHitResult hit){
        if(world.isClient)return ActionResult.SUCCESS;
        ItemStack held=player.getMainHandStack();
        if(!held.isOf(Equipment.RECORDING) && !held.isOf(Equipment.PENDING)){
            message(player,"uplink_help");return ActionResult.CONSUME;
        }
        var component=held.get(DataComponentTypes.CUSTOM_DATA);
        if(component==null){message(player,"bad_recording");return ActionResult.CONSUME;}
        var data=component.copyNbt();
        long day=Math.floorDiv(world.getTimeOfDay(),24000);
        if(!world.getRegistryKey().equals(World.OVERWORLD) || world.isThundering()){
            message(player,"uplink_conditions");return ActionResult.CONSUME;
        }
        var array=AntennaArray.find(world,pos);
        if(!array.aligned(day)){message(player,"uplink_alignment");return ActionResult.CONSUME;}
        var net=PowerNetwork.find(world,pos);
        if(PowerNetwork.supply(world,net,false).mode()==0){message(player,"uplink_power");return ActionResult.CONSUME;}
        if(held.isOf(Equipment.PENDING)){
            int stage=data.getInt("contact_stage");
            long sent=data.getLong("sent");
            if(!ContactProtocol.validStage(stage) || !data.contains("sent")){
                message(player,"bad_recording");return ActionResult.CONSUME;
            }
            if(!ContactProtocol.ready(world.getTime(),sent,stage)){
                long left=Math.max(0,ContactProtocol.delay(stage)-Math.max(0,world.getTime()-sent));
                message(player,"uplink_wait",(left+19)/20);return ActionResult.CONSUME;
            }
            PowerNetwork.supply(world,net,true);
            String bits=SignalArchive.encode(ContactProtocol.reply(stage));
            NbtCompound reply=new NbtCompound();
            reply.putString("bits",bits);reply.putString("crc",SurveyModel.checksum(bits));
            reply.putString("frequency",SignalModel.frequency(5));reply.putLong("day",day);
            reply.putInt("x",pos.getX());reply.putInt("z",pos.getZ());
            reply.putBoolean("rare",true);reply.putString("reading","contact_reply");reply.putInt("contact_stage",stage);
            ItemStack output=new ItemStack(Equipment.RECORDING);
            output.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(reply));
            output.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.translatable("message.beyond_the_signal.contact_frame",stage),Text.translatable("message.beyond_the_signal.raw_recording"))));
            player.setStackInHand(Hand.MAIN_HAND,output);
            ReceiverSounds.play(world,pos,ReceiverSounds.DETECT,.7f);
            message(player,"uplink_received",stage);return ActionResult.CONSUME;
        }
        if(!data.getBoolean("decoded") || !data.getBoolean("rare")){
            message(player,"uplink_decoded_required");return ActionResult.CONSUME;
        }
        String bits=data.getString("bits");
        if(bits.isEmpty() || bits.length()>1024 || !SurveyModel.checksum(bits).equals(data.getString("crc"))){
            message(player,"bad_recording");return ActionResult.CONSUME;
        }
        int completed=data.getInt("contact_stage");
        int stage=ContactProtocol.nextStage(completed);
        if(stage==0){message(player,"uplink_complete");return ActionResult.CONSUME;}
        PowerNetwork.supply(world,net,true);
        NbtCompound pending=new NbtCompound();
        pending.putInt("contact_stage",stage);pending.putLong("sent",world.getTime());
        ItemStack output=new ItemStack(Equipment.PENDING);
        output.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(pending));
        output.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.translatable("message.beyond_the_signal.contact_frame",stage),Text.translatable("message.beyond_the_signal.pending_lore"))));
        player.setStackInHand(Hand.MAIN_HAND,output);
        ReceiverSounds.play(world,pos,ReceiverSounds.TUNE,.65f);
        message(player,"uplink_sent",(ContactProtocol.delay(stage)+19)/20);return ActionResult.CONSUME;
    }
}
