package com.blockfilter.gui;

import com.blockfilter.BlockFilterClient;
import com.blockfilter.BlockFilterConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BlockFilterScreen extends Screen {
    private final Screen parent;
    private EditBox alphaBox;
    private EditBox minYBox;
    private EditBox maxYBox;
    private EditBox searchBox;
    private BlockListWidget blockList;
    private Button toggleButton;
    private Button modeButton;
    private Button viewFilterButton;
    private Button yToggleButton;
    private Button toggleKeyButton;
    private Button guiKeyButton;
    private Button focusKeyButton;
    private KeyMapping listeningKey = null;
    private boolean showOnlySelected = false;

    private final List<Block> allBlocks = new ArrayList<>();

    public BlockFilterScreen(Screen parent) {
        super(Component.literal("方块过滤设置 (Block Filter)"));
        this.parent = parent;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
                allBlocks.add(block);
            }
        }
    }

    @Override
    protected void init() {
        int topY = 22;
        int btnHeight = 20;
        int centerX = this.width / 2;

        // Row 1: Toggle, Mode, Alpha (0-100 input), View Filter
        toggleButton = Button.builder(getToggleLabel(), btn -> {
            BlockFilterConfig.toggleEnabled();
            btn.setMessage(getToggleLabel());
        }).bounds(centerX - 185, topY, 85, btnHeight).build();
        this.addRenderableWidget(toggleButton);

        modeButton = Button.builder(getModeLabel(), btn -> {
            BlockFilterConfig.toggleMode();
            btn.setMessage(getModeLabel());
        }).bounds(centerX - 96, topY, 96, btnHeight).build();
        this.addRenderableWidget(modeButton);

        alphaBox = new EditBox(this.font, centerX + 4, topY, 86, btnHeight, Component.literal("不透明度 0~100"));
        alphaBox.setHint(Component.literal("§7透明度 0-100"));
        alphaBox.setMaxLength(3);
        alphaBox.setValue(String.valueOf(BlockFilterConfig.getTranslucentPercent()));
        alphaBox.setResponder(val -> {
            String trimmed = val.trim();
            if (trimmed.isEmpty()) {
                return;
            }
            try {
                int parsed = Integer.parseInt(trimmed);
                if (parsed >= 0 && parsed <= 100) {
                    BlockFilterConfig.setTranslucentPercent(parsed);
                }
            } catch (NumberFormatException ignored) {
            }
        });
        this.addRenderableWidget(alphaBox);

        viewFilterButton = Button.builder(getViewFilterLabel(), btn -> {
            showOnlySelected = !showOnlySelected;
            btn.setMessage(getViewFilterLabel());
            refreshList();
        }).bounds(centerX + 94, topY, 91, btnHeight).build();
        this.addRenderableWidget(viewFilterButton);

        // Row 2: Keybind buttons (Toggle, GUI, Focus Looked)
        int row2Y = topY + 23;
        toggleKeyButton = Button.builder(getKeyButtonLabel("开关", BlockFilterClient.getToggleKey()), btn -> {
            listeningKey = BlockFilterClient.getToggleKey();
            updateKeyButtonLabels();
        }).bounds(centerX - 185, row2Y, 120, btnHeight).build();
        this.addRenderableWidget(toggleKeyButton);

        guiKeyButton = Button.builder(getKeyButtonLabel("界面", BlockFilterClient.getOpenGuiKey()), btn -> {
            listeningKey = BlockFilterClient.getOpenGuiKey();
            updateKeyButtonLabels();
        }).bounds(centerX - 60, row2Y, 120, btnHeight).build();
        this.addRenderableWidget(guiKeyButton);

        focusKeyButton = Button.builder(getKeyButtonLabel("准星单显", BlockFilterClient.getFocusLookedKey()), btn -> {
            listeningKey = BlockFilterClient.getFocusLookedKey();
            updateKeyButtonLabels();
        }).bounds(centerX + 65, row2Y, 120, btnHeight).build();
        this.addRenderableWidget(focusKeyButton);

        // Row 3: Y-Axis Height Filter (Toggle, minY, maxY, Apply)
        int row3Y = row2Y + 23;
        yToggleButton = Button.builder(getYToggleLabel(), btn -> {
            BlockFilterConfig.toggleYFilter();
            btn.setMessage(getYToggleLabel());
        }).bounds(centerX - 185, row3Y, 85, btnHeight).build();
        this.addRenderableWidget(yToggleButton);

        minYBox = new EditBox(this.font, centerX - 96, row3Y, 105, btnHeight, Component.literal("最低Y"));
        minYBox.setHint(Component.literal("§7Y起 (如35或40)"));
        minYBox.setMaxLength(6);
        minYBox.setValue(String.valueOf(BlockFilterConfig.getMinY()));
        this.addRenderableWidget(minYBox);

        maxYBox = new EditBox(this.font, centerX + 13, row3Y, 105, btnHeight, Component.literal("最高Y"));
        maxYBox.setHint(Component.literal("§7Y止 (可空或50)"));
        maxYBox.setMaxLength(6);
        maxYBox.setValue(String.valueOf(BlockFilterConfig.getMaxY()));
        this.addRenderableWidget(maxYBox);

        Button applyYBtn = Button.builder(Component.literal("应用高度"), btn -> applyYRangeFromBoxes())
                .bounds(centerX + 122, row3Y, 63, btnHeight).build();
        this.addRenderableWidget(applyYBtn);

        // Row 4: Search & Clear
        int row4Y = row3Y + 23;
        searchBox = new EditBox(this.font, centerX - 185, row4Y, 295, 20, Component.literal("搜索方块名称或 ID..."));
        searchBox.setHint(Component.literal("§7搜索方块名称或 ID (例如: 钻石 / diamond_ore)..."));
        searchBox.setResponder(query -> refreshList());
        this.addRenderableWidget(searchBox);

        Button clearBtn = Button.builder(Component.literal("§c清空已选"), btn -> {
            BlockFilterConfig.clearBlocks();
            viewFilterButton.setMessage(getViewFilterLabel());
            refreshList();
        }).bounds(centerX + 115, row4Y, 70, 20).build();
        this.addRenderableWidget(clearBtn);

        // Block List
        int listTop = row4Y + 24;
        int listBottom = this.height - 32;
        int listHeight = Math.max(40, listBottom - listTop);
        blockList = new BlockListWidget(this.minecraft, this.width, listHeight, listTop, 24);
        this.addRenderableWidget(blockList);

        // Bottom Row
        int bottomY = this.height - 26;
        Button addLookedBtn = Button.builder(Component.literal("添加准星方块"), btn -> {
            if (this.minecraft != null && this.minecraft.level != null
                    && this.minecraft.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK) {
                Block block = this.minecraft.level.getBlockState(hit.getBlockPos()).getBlock();
                if (block != Blocks.AIR) {
                    BlockFilterConfig.addBlock(block);
                    viewFilterButton.setMessage(getViewFilterLabel());
                    refreshList();
                }
            }
        }).bounds(centerX - 155, bottomY, 145, 20).build();
        this.addRenderableWidget(addLookedBtn);

        Button doneBtn = Button.builder(Component.literal("完成"), btn -> this.onClose())
                .bounds(centerX + 10, bottomY, 145, 20).build();
        this.addRenderableWidget(doneBtn);

        refreshList();
        this.setInitialFocus(searchBox);
    }

    private void applyYRangeFromBoxes() {
        String minText = minYBox != null ? minYBox.getValue().trim() : "";
        String maxText = maxYBox != null ? maxYBox.getValue().trim() : "";
        if (minText.isEmpty() && maxText.isEmpty()) {
            return;
        }
        try {
            int y1 = minText.isEmpty() ? Integer.parseInt(maxText) : Integer.parseInt(minText);
            int y2 = maxText.isEmpty() ? y1 : Integer.parseInt(maxText);
            BlockFilterConfig.setYRange(y1, y2);
            minYBox.setValue(String.valueOf(BlockFilterConfig.getMinY()));
            maxYBox.setValue(String.valueOf(BlockFilterConfig.getMaxY()));
            yToggleButton.setMessage(getYToggleLabel());
        } catch (NumberFormatException ignored) {
        }
    }

    private Component getToggleLabel() {
        return Component.literal(BlockFilterConfig.isEnabled() ? "§a状态: 开启" : "§c状态: 关闭");
    }

    private Component getModeLabel() {
        return Component.literal(BlockFilterConfig.getMode() == BlockFilterConfig.FilterMode.HIDE
                ? "模式: 完全隐藏"
                : "模式: 半透明");
    }

    private Component getYToggleLabel() {
        return Component.literal(BlockFilterConfig.isYFilterEnabled() ? "§a高度: 开启" : "§7高度: 关闭");
    }

    private Component getViewFilterLabel() {
        int count = BlockFilterConfig.getSelectedBlocks().size();
        return Component.literal(showOnlySelected ? "仅已选 (" + count + ")" : "全部 (" + count + ")");
    }

    private Component getKeyButtonLabel(String prefix, KeyMapping keyMapping) {
        if (keyMapping == null) {
            return Component.literal(prefix + ": 未绑定");
        }
        if (listeningKey == keyMapping) {
            return Component.literal("§e> 请按键 (ESC解绑) <");
        }
        return Component.literal(prefix + ": §b" + keyMapping.getTranslatedKeyMessage().getString());
    }

    private void updateKeyButtonLabels() {
        if (toggleKeyButton != null) {
            toggleKeyButton.setMessage(getKeyButtonLabel("开关", BlockFilterClient.getToggleKey()));
        }
        if (guiKeyButton != null) {
            guiKeyButton.setMessage(getKeyButtonLabel("界面", BlockFilterClient.getOpenGuiKey()));
        }
        if (focusKeyButton != null) {
            focusKeyButton.setMessage(getKeyButtonLabel("准星单显", BlockFilterClient.getFocusLookedKey()));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listeningKey != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                listeningKey.setKey(InputConstants.UNKNOWN);
            } else {
                listeningKey.setKey(InputConstants.getKey(event));
            }
            KeyMapping.resetMapping();
            if (this.minecraft != null && this.minecraft.options != null) {
                this.minecraft.options.save();
            }
            listeningKey = null;
            updateKeyButtonLabels();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && blockList != null && blockList.isMouseOver(event.x(), event.y())) {
            BlockListWidget.BlockEntry entry = blockList.findEntryAt(event.x(), event.y());
            if (entry != null) {
                BlockFilterConfig.toggleBlock(entry.block);
                viewFilterButton.setMessage(getViewFilterLabel());
                if (showOnlySelected) {
                    refreshList();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void refreshList() {
        if (blockList == null) {
            return;
        }
        String query = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        List<Block> matched = new ArrayList<>();
        for (Block block : allBlocks) {
            boolean selected = BlockFilterConfig.isBlockSelected(block);
            if (showOnlySelected && !selected) {
                continue;
            }
            if (!query.isEmpty()) {
                String name = block.getName().getString().toLowerCase(Locale.ROOT);
                String id = BuiltInRegistries.BLOCK.getKey(block).toString().toLowerCase(Locale.ROOT);
                if (!name.contains(query) && !id.contains(query)) {
                    continue;
                }
            }
            matched.add(block);
        }

        matched.sort(Comparator
                .comparing((Block b) -> !BlockFilterConfig.isBlockSelected(b))
                .thenComparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString()));

        blockList.replaceEntries(matched);
        viewFilterButton.setMessage(getViewFilterLabel());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 7, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private class BlockListWidget extends ObjectSelectionList<BlockListWidget.BlockEntry> {
        public BlockListWidget(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        public void replaceEntries(List<Block> blocks) {
            this.clearEntries();
            for (Block block : blocks) {
                this.addEntry(new BlockEntry(block));
            }
            this.setScrollAmount(0);
        }

        @Override
        public int getRowWidth() {
            return 370;
        }

        public BlockEntry findEntryAt(double mouseX, double mouseY) {
            BlockEntry entry = this.getEntryAtPosition(mouseX, mouseY);
            if (entry != null) {
                return entry;
            }
            entry = this.getHovered();
            if (entry != null) {
                return entry;
            }
            int listLeft = this.getRowLeft();
            int listRight = listLeft + this.getRowWidth();
            if (mouseX < listLeft || mouseX > listRight) {
                return null;
            }
            int index = (int) ((mouseY - this.getY() - 4 + this.scrollAmount()) / this.defaultEntryHeight);
            if (index >= 0 && index < this.children().size()) {
                return this.children().get(index);
            }
            return null;
        }

        private class BlockEntry extends ObjectSelectionList.Entry<BlockEntry> {
            private final Block block;
            private final ItemStack iconStack;
            private final String displayName;
            private final String idText;

            BlockEntry(Block block) {
                this.block = block;
                Item item = block.asItem();
                this.iconStack = (item != Items.AIR) ? new ItemStack(item) : ItemStack.EMPTY;
                this.displayName = block.getName().getString();
                Identifier id = BuiltInRegistries.BLOCK.getKey(block);
                this.idText = id.toString();
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
                int x = this.getContentX();
                int y = this.getContentY();
                int w = this.getContentWidth();
                boolean selected = BlockFilterConfig.isBlockSelected(block);

                if (selected) {
                    graphics.fill(x, y, x + w, y + this.getContentHeight(), 0x4422AA44);
                } else if (hovered) {
                    graphics.fill(x, y, x + w, y + this.getContentHeight(), 0x33FFFFFF);
                }

                if (!iconStack.isEmpty()) {
                    graphics.item(iconStack, x + 4, y + 2);
                }

                graphics.text(BlockFilterScreen.this.font, displayName, x + 26, y + 3, selected ? 0xFF88FF88 : 0xFFFFFFFF);
                graphics.text(BlockFilterScreen.this.font, idText, x + 26, y + 13, 0xFFAAAAAA);

                String badge = selected ? "§a[✓ 已选]" : "§7[点击选择]";
                int badgeWidth = BlockFilterScreen.this.font.width(badge);
                graphics.text(BlockFilterScreen.this.font, badge, x + w - badgeWidth - 6, y + 7, 0xFFFFFFFF);
            }

            @Override
            public Component getNarration() {
                return Component.literal(displayName);
            }
        }
    }
}
