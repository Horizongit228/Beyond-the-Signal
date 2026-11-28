package io.github.horizongit228.bts;

import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Server-owned recordings survive world saves and item transfers. */
public final class SignalArchive {
    private static final String[] MESSAGES={"WE HEAR YOU","COUNT THE STARS","ORIGIN UNKNOWN","LOOK BEYOND"};
    private SignalArchive(){}
    public static String encode(String message){
        StringBuilder bits=new StringBuilder();
        for(char c:message.toCharArray()){
            if(c>127)throw new IllegalArgumentException("ASCII required");
            if(!bits.isEmpty())bits.append(" ");
            String b=Integer.toBinaryString(c);
            bits.append("0".repeat(8-b.length())).append(b);
        }
        return bits.toString();
    }
    public static String decode(String bits){
        if(bits.length()>1024 || !bits.matches("[01]{8}( [01]{8})*"))throw new IllegalArgumentException("Invalid signal");
        StringBuilder s=new StringBuilder();
        for(String b:bits.split(" ")){int c=Integer.parseInt(b,2);if(c<32 || c>126)throw new IllegalArgumentException("Invalid ASCII");s.append((char)c);}
        return s.toString();
    }
    public static String payload(SignalModel.Reading reading,long day){
        return encode(switch(reading){
            case RARE_SIGNAL -> MESSAGES[Math.floorMod(day/3,MESSAGES.length)];
            case NATURAL_PULSAR -> "PULSAR PERIODIC EMISSION";
            case SOLAR_BURST -> "SOLAR RADIO BURST";
            case HYDROGEN_LINE -> "NEUTRAL HYDROGEN";
            default -> "2 3 5 7 11 13";
        });
    }
    public static boolean record(PlayerEntity player,World world,BlockPos pos,int channel,SignalModel.Reading reading){
        if(!SurveyModel.recordable(reading)){
            player.sendMessage(Text.translatable("message.beyond_the_signal.nothing_to_record"),false);return false;
        }
        int slot=-1;
        for(int i=0;i<player.getInventory().size();i++)if(player.getInventory().getStack(i).isOf(Equipment.BLANK)){slot=i;break;}
        if(slot<0){player.sendMessage(Text.translatable("message.beyond_the_signal.need_cartridge"),false);return false;}
        long time=world.getTimeOfDay(), day=Math.floorDiv(time,24000);
        NbtCompound nbt=new NbtCompound();
        nbt.putString("bits",payload(reading,day));nbt.putString("frequency",SignalModel.frequency(channel));
        nbt.putLong("day",day);nbt.putInt("x",pos.getX());nbt.putInt("z",pos.getZ());
        nbt.putBoolean("rare",reading==SignalModel.Reading.RARE_SIGNAL);
        nbt.putString("reading",reading.name().toLowerCase(java.util.Locale.ROOT));
        nbt.putString("crc",SurveyModel.checksum(nbt.getString("bits")));
        ItemStack stack=new ItemStack(Equipment.RECORDING);
        stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));
        stack.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.literal(SignalModel.frequency(channel)+" MHz / Day "+day),
            Text.translatable("message.beyond_the_signal.raw_recording"))));
        player.getInventory().getStack(slot).decrement(1);
        if(!player.getInventory().insertStack(stack))player.dropItem(stack,false);
        player.sendMessage(Text.translatable("message.beyond_the_signal.recorded"),false);
        return true;
    }
    public static void decodeItem(PlayerEntity player,ItemStack stack){
        NbtComponent component=stack.get(DataComponentTypes.CUSTOM_DATA);
        if(component==null){player.sendMessage(Text.translatable("message.beyond_the_signal.bad_recording"),false);return;}
        NbtCompound nbt=component.copyNbt();
        String bits=nbt.getString("bits");
        try{
            String decoded=decode(bits);
            player.sendMessage(Text.translatable("message.beyond_the_signal.binary",bits),false);
            player.sendMessage(Text.translatable("message.beyond_the_signal.decoded",decoded),false);
            nbt.putBoolean("decoded",true);
            if(nbt.getInt("contact_stage")==ContactProtocol.STAGES)
                player.sendMessage(Text.translatable("message.beyond_the_signal.uplink_complete"),false);
            stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));
            stack.set(DataComponentTypes.LORE,new LoreComponent(List.of(Text.literal(nbt.getString("frequency")+" MHz"),Text.literal(decoded))));
        }catch(IllegalArgumentException ex){player.sendMessage(Text.translatable("message.beyond_the_signal.bad_recording"),false);}
    }
}
