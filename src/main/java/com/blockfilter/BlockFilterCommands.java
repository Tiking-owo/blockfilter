package com.blockfilter;

import com.blockfilter.gui.BlockFilterScreen;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BlockFilterCommands {
    private static final SuggestionProvider<FabricClientCommandSource> ALL_BLOCKS_SUGGESTIONS = (ctx, builder) -> {
        String remaining = builder.getRemaining().toLowerCase();
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            String str = id.toString();
            if (str.contains(remaining) || id.getPath().contains(remaining)) {
                builder.suggest(str);
            }
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<FabricClientCommandSource> SELECTED_BLOCKS_SUGGESTIONS = (ctx, builder) -> {
        String remaining = builder.getRemaining().toLowerCase();
        for (Block block : BlockFilterConfig.getSelectedBlocks()) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            String str = id.toString();
            if (str.contains(remaining) || id.getPath().contains(remaining)) {
                builder.suggest(str);
            }
        }
        return builder.buildFuture();
    };

    private BlockFilterCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerRoot(dispatcher, "blockfilter");
            registerRoot(dispatcher, "bf");
        });
    }

    private static void registerRoot(CommandDispatcher<FabricClientCommandSource> dispatcher, String rootName) {
        dispatcher.register(ClientCommands.literal(rootName)
                .executes(ctx -> {
                    openGui();
                    return 1;
                })
                .then(ClientCommands.literal("gui").executes(ctx -> {
                    openGui();
                    return 1;
                }))
                .then(ClientCommands.literal("toggle").executes(ctx -> {
                    boolean enabled = BlockFilterConfig.toggleEnabled();
                    ctx.getSource().sendFeedback(Component.literal(
                            "§6[BlockFilter] §f过滤已" + (enabled ? "§a开启" : "§c关闭")
                    ));
                    return 1;
                }))
                .then(ClientCommands.literal("on").executes(ctx -> {
                    BlockFilterConfig.setEnabled(true);
                    ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f过滤已§a开启"));
                    return 1;
                }))
                .then(ClientCommands.literal("off").executes(ctx -> {
                    BlockFilterConfig.setEnabled(false);
                    ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f过滤已§c关闭"));
                    return 1;
                }))
                .then(ClientCommands.literal("mode")
                        .then(ClientCommands.literal("hide").executes(ctx -> {
                            BlockFilterConfig.setMode(BlockFilterConfig.FilterMode.HIDE);
                            ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f模式已切换为: §e完全隐藏"));
                            return 1;
                        }))
                        .then(ClientCommands.literal("translucent").executes(ctx -> {
                            BlockFilterConfig.setMode(BlockFilterConfig.FilterMode.TRANSLUCENT);
                            ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f模式已切换为: §b半透明"));
                            return 1;
                        })))
                .then(ClientCommands.literal("alpha")
                        .then(ClientCommands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> {
                                    int percent = IntegerArgumentType.getInteger(ctx, "percent");
                                    BlockFilterConfig.setTranslucentPercent(percent);
                                    ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f半透明不透明度设为: §b" + percent + "%"));
                                    return 1;
                                })))
                .then(ClientCommands.literal("y")
                        .then(ClientCommands.literal("off").executes(ctx -> {
                            BlockFilterConfig.setYFilterEnabled(false);
                            ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f高度过滤已§c关闭"));
                            return 1;
                        }))
                        .then(ClientCommands.argument("minY", IntegerArgumentType.integer(-2048, 2048))
                                .executes(ctx -> {
                                    int y = IntegerArgumentType.getInteger(ctx, "minY");
                                    BlockFilterConfig.setYRange(y, y);
                                    ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f仅显示高度: §bY=" + y));
                                    return 1;
                                })
                                .then(ClientCommands.argument("maxY", IntegerArgumentType.integer(-2048, 2048))
                                        .executes(ctx -> {
                                            int y1 = IntegerArgumentType.getInteger(ctx, "minY");
                                            int y2 = IntegerArgumentType.getInteger(ctx, "maxY");
                                            BlockFilterConfig.setYRange(y1, y2);
                                            ctx.getSource().sendFeedback(Component.literal(
                                                    "§6[BlockFilter] §f显示高度范围: §bY=" + BlockFilterConfig.getMinY() + "~" + BlockFilterConfig.getMaxY()
                                            ));
                                            return 1;
                                        }))))
                .then(ClientCommands.literal("add")
                        .executes(ctx -> addLookedAtBlock(ctx.getSource()))
                        .then(ClientCommands.argument("block", StringArgumentType.greedyString())
                                .suggests(ALL_BLOCKS_SUGGESTIONS)
                                .executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "block");
                                    Block block = resolveBlock(raw);
                                    if (block == null || block == Blocks.AIR) {
                                        ctx.getSource().sendError(Component.literal("§c未找到方块: " + raw));
                                        return 0;
                                    }
                                    boolean added = BlockFilterConfig.addBlock(block);
                                    String name = block.getName().getString();
                                    ctx.getSource().sendFeedback(Component.literal(
                                            added ? "§6[BlockFilter] §a已添加显示方块: §f" + name
                                                  : "§6[BlockFilter] §e方块已在列表中: §f" + name
                                    ));
                                    return 1;
                                })))
                .then(ClientCommands.literal("remove")
                        .executes(ctx -> removeLookedAtBlock(ctx.getSource()))
                        .then(ClientCommands.argument("block", StringArgumentType.greedyString())
                                .suggests(SELECTED_BLOCKS_SUGGESTIONS)
                                .executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "block");
                                    Block block = resolveBlock(raw);
                                    if (block == null) {
                                        ctx.getSource().sendError(Component.literal("§c未找到方块: " + raw));
                                        return 0;
                                    }
                                    boolean removed = BlockFilterConfig.removeBlock(block);
                                    String name = block.getName().getString();
                                    ctx.getSource().sendFeedback(Component.literal(
                                            removed ? "§6[BlockFilter] §c已移除方块: §f" + name
                                                    : "§6[BlockFilter] §e方块不在列表中: §f" + name
                                    ));
                                    return 1;
                                })))
                .then(ClientCommands.literal("clear").executes(ctx -> {
                    BlockFilterConfig.clearBlocks();
                    ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §c已清空所有自定义显示方块"));
                    return 1;
                }))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    List<String> names = new ArrayList<>();
                    for (Block block : BlockFilterConfig.getSelectedBlocks()) {
                        names.add(block.getName().getString() + " (" + BuiltInRegistries.BLOCK.getKey(block) + ")");
                    }
                    Collections.sort(names);
                    if (names.isEmpty()) {
                        ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §7当前未选择任何显示方块"));
                    } else {
                        ctx.getSource().sendFeedback(Component.literal("§6[BlockFilter] §f当前显示方块 (" + names.size() + "):"));
                        for (String line : names) {
                            ctx.getSource().sendFeedback(Component.literal("  §a- §f" + line));
                        }
                    }
                    return 1;
                }))
        );
    }

    private static void openGui() {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.gui.setScreen(new BlockFilterScreen(client.gui.screen())));
    }

    private static int addLookedAtBlock(FabricClientCommandSource source) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendError(Component.literal("§c请准星对准一个方块，或使用 /bf add <方块ID>"));
            return 0;
        }
        BlockPos pos = hit.getBlockPos();
        Block block = client.level.getBlockState(pos).getBlock();
        if (block == Blocks.AIR) {
            return 0;
        }
        boolean added = BlockFilterConfig.addBlock(block);
        source.sendFeedback(Component.literal(
                added ? "§6[BlockFilter] §a已添加准星方块: §f" + block.getName().getString()
                      : "§6[BlockFilter] §e方块已在列表中: §f" + block.getName().getString()
        ));
        return 1;
    }

    private static int removeLookedAtBlock(FabricClientCommandSource source) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendError(Component.literal("§c请准星对准一个方块，或使用 /bf remove <方块ID>"));
            return 0;
        }
        BlockPos pos = hit.getBlockPos();
        Block block = client.level.getBlockState(pos).getBlock();
        boolean removed = BlockFilterConfig.removeBlock(block);
        source.sendFeedback(Component.literal(
                removed ? "§6[BlockFilter] §c已移除准星方块: §f" + block.getName().getString()
                        : "§6[BlockFilter] §e方块不在列表中: §f" + block.getName().getString()
        ));
        return 1;
    }

    private static Block resolveBlock(String raw) {
        String normalized = raw.trim().toLowerCase();
        if (!normalized.contains(":")) {
            normalized = "minecraft:" + normalized;
        }
        Identifier id = Identifier.tryParse(normalized);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getValue(id);
    }
}
