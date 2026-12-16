package com.lanyue.tools;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    public static final Block BLOODY_IRON_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            BetterZ1.id("bloody_iron_block"),
            new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK))
    );
    public static final Item BLOODY_IRON_BLOCK_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            BetterZ1.id("bloody_iron_block"),
            new BlockItem(BLOODY_IRON_BLOCK, new Item.Properties())
    );

    private ModBlocks() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS)
                .register(entries -> entries.accept(BLOODY_IRON_BLOCK_ITEM));
        BetterZ1.LOGGER.info("已注册染血的铁块");
    }
}
