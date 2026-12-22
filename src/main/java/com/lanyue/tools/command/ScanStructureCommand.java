package com.lanyue.tools.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * /scanstructure &lt;名字&gt; &lt;角1&gt; &lt;角2&gt;
 * 把任意大小的立方体区域扫成原版结构文件（.nbt），存到存档的
 * generated/better-z1/structures/ 下，绕开结构方块的 48×48×48 上限。
 *
 * 只记录真正的方块，空气和结构空位一律跳过：
 * 文件小、速度快，放的时候是"叠加"而不是"清空该区域"。
 */
public final class ScanStructureCommand {

    /** 单轴最大格数，防止手滑扫出整张地图把游戏卡死 */
    private static final int MAX_AXIS = 512;

    private static final SimpleCommandExceptionType ERR_TOO_BIG =
            new SimpleCommandExceptionType(Component.literal("区域太大，单边最多 " + MAX_AXIS + " 格"));
    private static final SimpleCommandExceptionType ERR_NOT_LOADED =
            new SimpleCommandExceptionType(Component.literal("区域里有没加载的区块，先靠近一点再扫"));

    private ScanStructureCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("scanstructure")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("pos1", BlockPosArgument.blockPos())
                                        .then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                                .executes(ScanStructureCommand::run))))));
    }

    private static ListTag intList(int x, int y, int z) {
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(x));
        list.add(IntTag.valueOf(y));
        list.add(IntTag.valueOf(z));
        return list;
    }

    private static int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        String name = StringArgumentType.getString(ctx, "name");

        BlockPos a = BlockPosArgument.getLoadedBlockPos(ctx, "pos1");
        BlockPos b = BlockPosArgument.getLoadedBlockPos(ctx, "pos2");

        int sizeX = Math.abs(a.getX() - b.getX()) + 1;
        int sizeY = Math.abs(a.getY() - b.getY()) + 1;
        int sizeZ = Math.abs(a.getZ() - b.getZ()) + 1;

        if (sizeX > MAX_AXIS || sizeY > MAX_AXIS || sizeZ > MAX_AXIS) {
            throw ERR_TOO_BIG.create();
        }

        int baseX = Math.min(a.getX(), b.getX());
        int baseY = Math.min(a.getY(), b.getY());
        int baseZ = Math.min(a.getZ(), b.getZ());

        // 区域覆盖到的每个区块都必须在内存里，否则扫出来会缺一块
        int cMinX = baseX >> 4, cMaxX = (baseX + sizeX - 1) >> 4;
        int cMinZ = baseZ >> 4, cMaxZ = (baseZ + sizeZ - 1) >> 4;
        for (int cx = cMinX; cx <= cMaxX; cx++) {
            for (int cz = cMinZ; cz <= cMaxZ; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    throw ERR_NOT_LOADED.create();
                }
            }
        }

        long start = System.currentTimeMillis();

        ListTag palette = new ListTag();
        ListTag blocks = new ListTag();
        Map<BlockState, Integer> index = new HashMap<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int placed = 0;

        try {
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    for (int x = 0; x < sizeX; x++) {
                        cursor.set(baseX + x, baseY + y, baseZ + z);
                        BlockState state = level.getBlockState(cursor);
                        if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                            continue;
                        }
                        Integer stateIndex = index.get(state);
                        if (stateIndex == null) {
                            stateIndex = palette.size();
                            index.put(state, stateIndex);
                            palette.add(NbtUtils.writeBlockState(state));
                        }
                        CompoundTag block = new CompoundTag();
                        block.put("pos", intList(x, y, z));
                        block.putInt("state", stateIndex);
                        blocks.add(block);
                        placed++;
                    }
                }
            }
        } catch (RuntimeException e) {
            com.lanyue.tools.BetterZ1.LOGGER.error("scanstructure 扫描失败", e);
            throw new SimpleCommandExceptionType(
                    Component.literal("扫描出错: " + e.getClass().getSimpleName() + ": " + e.getMessage())).create();
        }

        CompoundTag root = new CompoundTag();
        root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        root.put("size", intList(sizeX, sizeY, sizeZ));
        root.put("palette", palette);
        root.put("blocks", blocks);
        root.put("entities", new ListTag());

        Path dir = source.getServer().getWorldPath(LevelResource.GENERATED_DIR)
                .resolve("better-z1").resolve("structures");
        Path file = dir.resolve(name + ".nbt");
        try {
            Files.createDirectories(dir);
            // 原版结构文件是 gzip 压缩的（StructureTemplate 用 readCompressed 读），
            // 不能用 NbtIo.write，否则游戏读不出来
            NbtIo.writeCompressed(root, file.toFile());
        } catch (IOException e) {
            com.lanyue.tools.BetterZ1.LOGGER.error("scanstructure 写入失败: {}", file, e);
            throw new SimpleCommandExceptionType(
                    Component.literal("写文件失败: " + e.getMessage())).create();
        }

        long cost = System.currentTimeMillis() - start;
        long bytes = 0L;
        try {
            bytes = Files.size(file);
        } catch (IOException ignored) {
        }
        long kb = bytes / 1024;
        int finalPlaced = placed;
        source.sendSuccess(() -> Component.literal(
                "已保存 better-z1:" + name
                        + "  ｜  " + sizeX + "×" + sizeY + "×" + sizeZ
                        + "  ｜  方块 " + finalPlaced
                        + "  ｜  原点 " + baseX + ", " + baseY + ", " + baseZ
                        + "  ｜  " + kb + " KB  ｜  " + cost + " ms"), true);
        return 1;
    }
}
