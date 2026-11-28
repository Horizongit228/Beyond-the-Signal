package io.github.horizongit228.bts;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class BeyondTheSignal implements ModInitializer {
    public static final String MOD_ID = "beyond_the_signal";

    public static final ScreenHandlerType<ReceiverHandler> RECEIVER_MENU = Registry.register(
        Registries.SCREEN_HANDLER, Identifier.of(MOD_ID, "receiver"),
        new ScreenHandlerType<>(ReceiverHandler::new, FeatureFlags.VANILLA_FEATURES));

    @Override
    public void onInitialize() {
        ReceiverSounds.init();
        Equipment.init();
        Identifier id = Identifier.of(MOD_ID, "radio_receiver");
        Block receiver = Registry.register(Registries.BLOCK, id,
            new RadioReceiverBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)));
        Item receiverItem = Registry.register(Registries.ITEM, id,
            new BlockItem(receiver, new Item.Settings()));
        Registry.register(Registries.ITEM_GROUP, Identifier.of(MOD_ID, "main"),
            FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.beyond_the_signal.main"))
                .icon(() -> new ItemStack(receiverItem))
                .entries((context, entries) -> {
                    entries.add(receiverItem);
                    Equipment.addToTab(entries);
                })
                .build());
    }
}
