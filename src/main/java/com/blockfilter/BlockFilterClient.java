package com.blockfilter;

import com.blockfilter.gui.BlockFilterScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class BlockFilterClient implements ClientModInitializer {
    public static final String MOD_ID = "blockfilter";

    private static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "category"));

    private static KeyMapping toggleKey;
    private static KeyMapping openGuiKey;
    private static KeyMapping focusLookedKey;

    public static KeyMapping getToggleKey() {
        return toggleKey;
    }

    public static KeyMapping getOpenGuiKey() {
        return openGuiKey;
    }

    public static KeyMapping getFocusLookedKey() {
        return focusLookedKey;
    }

    @Override
    public void onInitializeClient() {
        BlockFilterConfig.load();
        BlockFilterCommands.register();

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.blockfilter.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F8,
                KEY_CATEGORY
        ));

        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.blockfilter.gui",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F9,
                KEY_CATEGORY
        ));

        focusLookedKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.blockfilter.focus_looked",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F7,
                KEY_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                boolean enabled = BlockFilterConfig.toggleEnabled();
                if (client.player != null) {
                    String modeStr = BlockFilterConfig.getMode() == BlockFilterConfig.FilterMode.HIDE ? "完全隐藏" : "半透明";
                    client.player.sendOverlayMessage(
                            Component.literal("§6[BlockFilter] §f方块过滤: " + (enabled ? "§a开启 §7(" + modeStr + ")" : "§c关闭"))
                    );
                }
            }
            while (openGuiKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new BlockFilterScreen(null));
                }
            }
            while (focusLookedKey.consumeClick()) {
                if (client.level != null && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                    Block block = client.level.getBlockState(hit.getBlockPos()).getBlock();
                    if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
                        BlockFilterConfig.setSingleBlock(block);
                        if (client.player != null) {
                            client.player.sendOverlayMessage(
                                    Component.literal("§6[BlockFilter] §f仅显示: §a" + block.getName().getString())
                            );
                        }
                    }
                } else if (client.player != null) {
                    client.player.sendOverlayMessage(
                            Component.literal("§6[BlockFilter] §e请将准星对准一个方块")
                    );
                }
            }
        });
    }
}
