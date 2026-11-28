package io.github.horizongit228.bts;

import net.fabricmc.api.ModInitializer;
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

public final class BeyondTheSignal implements ModInitializer {
    public static final String MOD_ID = "beyond_the_signal";

    @Override
    public void onInitialize() {
        Identifier id = Identifier.of(MOD_ID, "radio_receiver");
        Block receiver = Registry.register(Registries.BLOCK, id,
            new RadioReceiverBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)));
        Item receiverItem = Registry.register(Registries.ITEM, id,
            new BlockItem(receiver, new Item.Settings()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL)
            .register(entries -> entries.add(receiverItem));
    }
}
