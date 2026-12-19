package com.lanyue.tools;

import com.lanyue.tools.block.PoweredTntBlock;
import com.lanyue.tools.block.ZombieAltarBlock;
import com.lanyue.tools.entity.NuclearPrimedTnt;
import com.lanyue.tools.entity.WitherPrimedTnt;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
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

    /**
     * 寒冰巨骨：和原版骨块一模一样的方块（同硬度 2.0、同音效、同旋转轴、同挖掘等级），
     * 只换贴图颜色。直接 copy(Blocks.BONE_BLOCK) 拿到完全一致的原版属性。
     */
    public static final Block FROST_GIANT_BONE = Registry.register(
            BuiltInRegistries.BLOCK,
            BetterZ1.id("frost_giant_bone"),
            new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.BONE_BLOCK))
    );
    public static final Item FROST_GIANT_BONE_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            BetterZ1.id("frost_giant_bone"),
            new BlockItem(FROST_GIANT_BONE, new Item.Properties())
    );

    /**
     * 核能TNT：属性 copy(Blocks.TNT)（硬度 0、徒手即碎、被火点燃、红石点燃、连锁引爆全都和原版一致），
     * 只是点燃后掉的是自己的核能TNT 实体（换皮 + 威力 5.0）。
     */
    public static final Block NUCLEAR_TNT = Registry.register(
            BuiltInRegistries.BLOCK,
            BetterZ1.id("nuclear_tnt"),
            new PoweredTntBlock(BlockBehaviour.Properties.copy(Blocks.TNT), NuclearPrimedTnt::create)
    );
    public static final Item NUCLEAR_TNT_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            BetterZ1.id("nuclear_tnt"),
            new BlockItem(NUCLEAR_TNT, new Item.Properties())
    );

    /**
     * 凋零TNT：威力是核能TNT 的两倍（10.0）。
     * 硬度、抗爆、挖掘等级照抄黑曜石（必须钻石镐以上才挖得动），且只有精准采集才掉落本身。
     */
    public static final Block WITHER_TNT = Registry.register(
            BuiltInRegistries.BLOCK,
            BetterZ1.id("wither_tnt"),
            new PoweredTntBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN), WitherPrimedTnt::create)
    );
    public static final Item WITHER_TNT_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            BetterZ1.id("wither_tnt"),
            new BlockItem(WITHER_TNT, new Item.Properties())
    );

    /**
     * 召唤祭坛：手持「僵王之眼」右键触发（扣 1 个眼 + 粒子 + 音效 + 5 分钟冷却）。
     * 不可破坏：strength(-1, 3600000) 和原版基岩同一档，玩家挖不掉、爆炸也炸不飞。
     */
    public static final Block ZOMBIE_ALTAR = Registry.register(
            BuiltInRegistries.BLOCK,
            BetterZ1.id("zombie_altar"),
            new ZombieAltarBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(s -> 7))
    );
    public static final Item ZOMBIE_ALTAR_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            BetterZ1.id("zombie_altar"),
            new BlockItem(ZOMBIE_ALTAR, new Item.Properties())
    );

    private ModBlocks() {
    }
    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS)
                .register(entries -> {
                    entries.accept(BLOODY_IRON_BLOCK_ITEM);
                    entries.accept(FROST_GIANT_BONE_ITEM);
                    entries.accept(ZOMBIE_ALTAR_ITEM);
                });
        // 原版 TNT 在「红石方块」页
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS)
                .register(entries -> {
                    entries.accept(NUCLEAR_TNT_ITEM);
                    entries.accept(WITHER_TNT_ITEM);
                });
        BetterZ1.LOGGER.info("已注册染血的铁块、寒冰巨骨、核能TNT、凋零TNT");
    }
}
