package io.github.horizongit228.bts;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class Equipment {
    private static final List<Item> BUILDING = new ArrayList<>(), DEVICES = new ArrayList<>();
    public static final Block CONCRETE = block("reinforced_concrete",new Block(AbstractBlock.Settings.copy(Blocks.STONE)),BUILDING);
    public static final Block PANEL = block("steel_panel",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Block FLOOR = block("industrial_floor",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Block LIGHT = block("warning_light",new Block(AbstractBlock.Settings.copy(Blocks.SEA_LANTERN).luminance(s->12)),BUILDING);
    public static final Block MAST = block("antenna_mast",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()),DEVICES);
    public static final Block DISH = block("dish_panel",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()),DEVICES);
    public static final Block FEED = block("antenna_feed",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque()),DEVICES);
    public static final Block MOUNT = block("antenna_mount",new AntennaMountBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Block DECODER = block("signal_decoder",new DecoderBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Item BLANK = item("blank_cartridge",new Item(new Item.Settings()),DEVICES);
    public static final Item RECORDING = item("signal_cartridge",new Item(new Item.Settings().maxCount(1)),DEVICES);
    private Equipment() {}
    private static Identifier id(String name){return Identifier.of(BeyondTheSignal.MOD_ID,name);}
    private static Block block(String name,Block b,List<Item> group){
        Registry.register(Registries.BLOCK,id(name),b);
        item(name,new BlockItem(b,new Item.Settings()),group);
        return b;
    }
    private static Item item(String name,Item i,List<Item> group){
        Registry.register(Registries.ITEM,id(name),i); group.add(i); return i;
    }
    public static void init(){
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(e->BUILDING.forEach(e::add));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e->DEVICES.forEach(e::add));
    }
}
