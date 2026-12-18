
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.ColorPickerScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MosaicScreen extends Screen {

    private static final int GRID = 8;
    private static final String[] FACE_NAMES = {"北", "南", "东", "西", "上", "下"};

    private static final String[] TOOL_SHORT = {"刷", "选", "桶"};

    private static final int TOOL_BRUSH = 0;
    private static final int TOOL_SELECT = 1;
    private static final int TOOL_BUCKET = 2;

    private final BlockPos pos;
    private final int[] colors;
    private final int[] original;

    private int face = 4;
    private int tool = TOOL_BRUSH;
    private int currentColor = 0xD9D9D9;

    private boolean eraser = false;
    private int selX0 = -1;
    private int selY0 = -1;
    private int selX1 = -1;
    private int selY1 = -1;

    private final List<ButtonWidget> faceButtons = new ArrayList<>();
    private final List<ButtonWidget> toolButtons = new ArrayList<>();
    private final List<ButtonWidget> cellButtons = new ArrayList<>();
    private ButtonWidget colorButton;
    private ButtonWidget eraserButton;

    public MosaicScreen(final BlockPos pos, final int[] colors) {
        super(Text.literal("马赛克瓷砖染色"));
        this.pos = pos;
        this.colors = colors.clone();
        this.original = colors.clone();
    }

    @Override
    protected void init() {

        final int cell = Math.max(14, Math.min(34,
                (int) (Math.min(this.width * 0.62F, this.height * 0.62F) / GRID)));
        final int canvas = cell * GRID;

        final int faceW = 38;
        final int faceH = 18;
        final int sideW = faceW * 2 + 2 + 8;

        final int toolsH = 18;
        final int bottomH = 18;
        final int panelW = sideW + canvas;
        final int panelH = toolsH + 6 + canvas + 8 + bottomH;
        final int left = this.width / 2 - panelW / 2;
        final int top = this.height / 2 - panelH / 2;

        final int gridX = left + sideW;
        final int gridY = top + toolsH + 6;

        this.faceButtons.clear();
        for (int i = 0; i < 6; i++) {
            final int index = i;
            final ButtonWidget button = ButtonWidget.builder(Text.literal(FACE_NAMES[i]), b -> {
                this.face = index;
                this.selX0 = this.selY0 = this.selX1 = this.selY1 = -1;
                refresh();
            }).dimensions(left + (i % 2) * (faceW + 2), top + (i / 2) * (faceH + 2),
                    faceW, faceH).build();
            this.faceButtons.add(button);
            this.addDrawableChild(button);
        }

        final String[] toolNames = TOOL_SHORT;
        this.toolButtons.clear();
        final int unit = (canvas - 6 * 3) / 6;
        for (int i = 0; i < 3; i++) {
            final int index = i;
            final ButtonWidget button = ButtonWidget.builder(Text.literal(toolNames[i]), b -> {
                this.tool = index;
                refresh();
            }).dimensions(gridX + i * (unit + 3), top, unit, toolsH).build();
            this.toolButtons.add(button);
            this.addDrawableChild(button);
        }

        this.eraserButton = ButtonWidget.builder(Text.literal("擦"), b -> {
            this.eraser = !this.eraser;
            refresh();
        }).dimensions(gridX + 3 * (unit + 3), top, unit, toolsH).build();
        this.addDrawableChild(this.eraserButton);

        this.colorButton = ButtonWidget.builder(Text.literal("色"), b ->
                this.client.setScreen(new ColorPickerScreen(this, "瓷砖颜色", this.currentColor, rgb -> {
                    this.currentColor = rgb & 0xFFFFFF;
                    this.client.setScreen(this);
                }))).dimensions(gridX + 4 * (unit + 3), top, unit * 2 + 3, toolsH).build();
        this.addDrawableChild(this.colorButton);

        final int bottomY = gridY + canvas + 8;
        final int bottomW = (canvas - 3 * 3) / 4;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("复制"), b -> {
            final int[] data = new int[GRID * GRID];
            System.arraycopy(this.colors, this.face * GRID * GRID, data, 0, data.length);
            MosaicClipboard.setFace(data);
            if (this.client != null && this.client.player != null) {
                this.client.player.sendMessage(Text.translatable("message.mtrlte.mosaic.copied"), true);
            }
        }).dimensions(gridX, bottomY, bottomW, bottomH).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("粘贴"), b -> {
            final int[] data = MosaicClipboard.faceData();
            if (data != null && data.length == GRID * GRID) {
                System.arraycopy(data, 0, this.colors, this.face * GRID * GRID, data.length);
            }
        }).dimensions(gridX + (bottomW + 3), bottomY, bottomW, bottomH).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("确认"), b -> this.confirm())
                .dimensions(gridX + 2 * (bottomW + 3), bottomY, bottomW, bottomH).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("取消"), b -> this.close())
                .dimensions(gridX + 3 * (bottomW + 3), bottomY, bottomW, bottomH).build());

        this.cellButtons.clear();
        for (int row = 0; row < GRID; row++) {
            for (int col = 0; col < GRID; col++) {
                final int c = col;
                final int r = row;
                final ButtonWidget cellButton = ButtonWidget.builder(Text.literal(""), b ->
                        onCell(c, r)).dimensions(gridX + col * cell, gridY + row * cell,
                        cell - 1, cell - 1).build();
                this.cellButtons.add(cellButton);
                this.addDrawableChild(cellButton);
            }
        }

        refresh();
    }

    private void onCell(final int col, final int row) {
        if (this.tool == TOOL_BRUSH) {
            paint(col, row, this.currentColor);
        } else if (this.tool == TOOL_SELECT) {
            this.selX0 = this.selX1 = col;
            this.selY0 = this.selY1 = row;
        } else {
            fill();
        }
    }

    private void refresh() {
        for (int i = 0; i < this.faceButtons.size(); i++) {
            this.faceButtons.get(i).setMessage(Text.literal((this.face == i ? "▶ " : "") + FACE_NAMES[i]));
        }
        final String[] toolNames = TOOL_SHORT;
        for (int i = 0; i < this.toolButtons.size(); i++) {
            this.toolButtons.get(i).setMessage(Text.literal((this.tool == i ? "▶ " : "") + toolNames[i]));
        }
        if (this.colorButton != null) {

            this.colorButton.setMessage(Text.literal(this.colorButton.getWidth() >= 44
                    ? String.format("#%06X", this.currentColor) : "色"));
        }
        if (this.eraserButton != null) {
            this.eraserButton.setMessage(Text.literal(this.eraser ? "▶擦" : "擦"));
        }
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {

        context.fill(0, 0, this.width, this.height, 0x88101010);
        if (!this.cellButtons.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2,
                    this.faceButtons.isEmpty() ? 10 : this.faceButtons.get(0).getY() - 18, 0xFFFFFF);
        }

        super.render(context, mouseX, mouseY, delta);

        for (int i = 0; i < this.cellButtons.size(); i++) {
            final int col = i % GRID;
            final int row = i / GRID;
            final int rgb = this.colors[indexOf(col, row)];
            final ButtonWidget cell = this.cellButtons.get(i);
            context.fill(cell.getX(), cell.getY(), cell.getX() + cell.getWidth(),
                    cell.getY() + cell.getHeight(), rgb == 0 ? 0xFFCFCFCF : 0xFF000000 | rgb);
            if (inSelection(col, row)) {
                context.drawBorder(cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight(),
                        0xFFFFD54F);
            } else if (mouseX >= cell.getX() && mouseX < cell.getX() + cell.getWidth()
                    && mouseY >= cell.getY() && mouseY < cell.getY() + cell.getHeight()) {

                context.drawBorder(cell.getX(), cell.getY(), cell.getWidth(), cell.getHeight(),
                        0xFFFFFFFF);
            }
        }
    }

    private boolean inSelection(final int col, final int row) {
        if (this.selX0 < 0) {
            return false;
        }
        final int minX = Math.min(this.selX0, this.selX1);
        final int maxX = Math.max(this.selX0, this.selX1);
        final int minY = Math.min(this.selY0, this.selY1);
        final int maxY = Math.max(this.selY0, this.selY1);
        return col >= minX && col <= maxX && row >= minY && row <= maxY;
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button,
                                final double dx, final double dy) {
        if (this.tool == TOOL_SELECT || this.tool == TOOL_BRUSH) {
            for (int i = 0; i < this.cellButtons.size(); i++) {
                final ButtonWidget cell = this.cellButtons.get(i);
                if (mouseX >= cell.getX() && mouseX < cell.getX() + cell.getWidth()
                        && mouseY >= cell.getY() && mouseY < cell.getY() + cell.getHeight()) {
                    final int col = i % GRID;
                    final int row = i / GRID;
                    if (this.tool == TOOL_BRUSH) {
                        paint(col, row, this.currentColor);
                    } else {
                        this.selX1 = col;
                        this.selY1 = row;
                    }
                    return true;
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    private void paint(final int col, final int row, final int rgb) {
        this.colors[indexOf(col, row)] = this.eraser ? 0 : (rgb & 0xFFFFFF);
    }

    private int indexOf(final int col, final int row) {
        final int modelRow = this.face < 4 ? GRID - 1 - row : row;
        return this.face * GRID * GRID + modelRow * GRID + col;
    }

    private void fill() {
        final int minX;
        final int maxX;
        final int minY;
        final int maxY;
        if (this.selX0 >= 0) {
            minX = Math.min(this.selX0, this.selX1);
            maxX = Math.max(this.selX0, this.selX1);
            minY = Math.min(this.selY0, this.selY1);
            maxY = Math.max(this.selY0, this.selY1);
        } else {
            minX = 0;
            maxX = GRID - 1;
            minY = 0;
            maxY = GRID - 1;
        }
        for (int r = minY; r <= maxY; r++) {
            for (int c = minX; c <= maxX; c++) {
                paint(c, r, this.currentColor);
            }
        }
    }

    private void confirm() {
        final Map<Integer, Integer> changed = new LinkedHashMap<>();
        for (int i = 0; i < this.colors.length; i++) {
            if (this.colors[i] != this.original[i]) {
                changed.put(i, this.colors[i]);
            }
        }
        if (!changed.isEmpty()) {
            final PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBlockPos(this.pos);
            buf.writeVarInt(changed.size());
            for (final Map.Entry<Integer, Integer> entry : changed.entrySet()) {
                buf.writeVarInt(entry.getKey());
                buf.writeInt(entry.getValue());
            }
            ClientPlayNetworking.send(MosaicNet.CHANNEL_SAVE, buf);
        }
        this.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
