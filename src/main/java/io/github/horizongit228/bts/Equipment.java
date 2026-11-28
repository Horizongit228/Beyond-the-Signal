package io.github.horizongit228.bts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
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
    public static final Block SOLAR = block("solar_panel",new ProfileBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque(),ProfileBlock.SOLAR),DEVICES);
    public static final Block BATTERY = block("battery_bank",new BatteryBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Block CABLE = block("power_cable",new ProfileBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).nonOpaque(),ProfileBlock.CABLE),DEVICES);
    public static final Block FILTER = block("radio_filter",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Block AMPLIFIER = block("signal_amplifier",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Block ANALYZER = block("analysis_terminal",new AnalysisBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Block INDICATOR = block("signal_indicator",new IndicatorBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).luminance(s->s.get(IndicatorBlock.LEVEL)==0?0:8+s.get(IndicatorBlock.LEVEL)*2)),DEVICES);
    public static final Block HAZARD = block("hazard_stripe",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Block VENT = block("ventilation_grille",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Block ACOUSTIC = block("acoustic_panel",new Block(AbstractBlock.Settings.copy(Blocks.WHITE_WOOL)),BUILDING);
    public static final Block TILES = block("laboratory_tiles",new Block(AbstractBlock.Settings.copy(Blocks.STONE)),BUILDING);
    public static final Block DARK = block("dark_steel",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Block WHITE = block("white_panel",new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),BUILDING);
    public static final Item CIRCUIT = item("circuit_board",new Item(new Item.Settings()),DEVICES);
    public static final Item COIL = item("copper_coil",new Item(new Item.Settings()),DEVICES);
    public static final Item WAFER = item("silicon_wafer",new Item(new Item.Settings()),DEVICES);
    public static final Item SCANNER = item("handheld_scanner",new SurveyTool(new Item.Settings().maxCount(1),false),DEVICES);
    public static final Item NOTEBOOK = item("field_notebook",new SurveyTool(new Item.Settings().maxCount(1),true),DEVICES);
    public static final Item CALIBRATOR = item("calibration_tool",new CalibratorItem(new Item.Settings().maxCount(1)),DEVICES);
    public static final Block UPLINK = block("uplink_terminal",new UplinkBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)),DEVICES);
    public static final Item PENDING = item("pending_cartridge",new Item(new Item.Settings().maxCount(1)),DEVICES);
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
        // Calling init loads and registers all static equipment entries.
    }
    public static void addToTab(ItemGroup.Entries entries){
        BUILDING.forEach(entries::add);
        DEVICES.forEach(entries::add);
    }
}
