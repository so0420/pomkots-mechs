package grcmcs.minecraft.mods.pomkotsmechs.client.gui.components;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import java.util.Objects;

public abstract class AbstractPomkotsSelectionList<T extends ObjectSelectionList.Entry<T>>
        extends ObjectSelectionList<T> {
    public static final Identifier TEXTURE_LIST_BG_1 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/arena_fighter_card.png");;
    public static final Identifier TEXTURE_LIST_SELECTION = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/arena_fighter_card_selected.png");;;
    public static final Identifier TEXTURE_SCROLLBAR_BG = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/scroll_bar_background.png");;;
    public static final Identifier TEXTURE_SCROLLBAR_THUMB = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/scroll_bar.png");;;

    private static final int SCROLLBAR_WIDTH = 2;
    private static final int THUMB_MIN_HEIGHT = 16;

    protected final AbstractContainerScreen<?> screen;

    protected final int listX;
    protected final int listY;

    protected final int listWidth;
    protected final int listHeight;

    protected T hovered;

    protected AbstractPomkotsSelectionList(
            AbstractContainerScreen<?> screen,
            Minecraft minecraft,
            int listX,
            int listY,
            int listWidth,
            int listHeight,
            int rowHeight
    ) {
        super(
                minecraft,
                listWidth,
                listHeight,
                listY,
                rowHeight
        );

        this.screen = screen;

        this.listX = listX;
        this.listY = listY;
        this.listWidth = listWidth;
        this.listHeight = listHeight;

        this.setX(listX);
        // PORT-NOTE(26.3): setRenderBackground(false)/setRenderTopAndBottom(false) no longer exist; the list
        // background and header/footer separators are simply not drawn by extractWidgetRenderState below.
    }

    @Override
    public void extractWidgetRenderState(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        this.hovered = this.isMouseOver((double)mouseX, (double)mouseY) ? this.getEntryAtPosition((double)mouseX, (double)mouseY) : null;

        this.enableScissor(guiGraphics);

        this.extractListItems(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.disableScissor();


        renderCustomScrollbar(
                guiGraphics
        );
    }

    // 1.20.1 AbstractSelectionList.renderItem: renderBack, selection, then the entry itself.
    // Row geometry of 1.20.1 (top = row top + 4, height = itemHeight - 4) is the entry content area in 26.3.
    @Override
    protected void extractItem(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            T entry
    ) {
        boolean isHovered = Objects.equals(this.hovered, entry);

        if (entry instanceof PomkotsEntry<?> pomkotsEntry) {
            pomkotsEntry.renderBack(graphics, entry.getContentY(), entry.getX(), entry.getWidth(), entry.getContentHeight(), mouseX, mouseY, isHovered, partialTick);
        }

        if (this.entriesCanBeSelected() && this.getSelected() == entry) {
            renderSelection(graphics, entry.getContentY(), entry.getWidth(), entry.getContentHeight());
        }

        entry.extractContent(graphics, mouseX, mouseY, isHovered, partialTick);
    }

    protected T getHovered() {
        return this.hovered;
    }

    private void renderCustomScrollbar(
            GuiGraphicsExtractor graphics
    ) {
        if (!hasScrollbar()) {
            return;
        }

        int barX =
                scrollBarX();

        int barY =
                listY;

        int barHeight =
                listHeight;

        renderBgTexture(
                TEXTURE_SCROLLBAR_BG,
                barX,
                barY,
                SCROLLBAR_WIDTH,
                barHeight,
                graphics
        );

        int maxScroll =
                maxScrollAmount();

        if (maxScroll <= 0) {
            return;
        }

        int thumbHeight =
                Math.max(
                        THUMB_MIN_HEIGHT,
                        (int)(
                                (float) barHeight
                                        * barHeight
                                        / (getItemCount() * defaultEntryHeight) // 1.20.1 getMaxPosition()
                        )
                );

        int thumbY =
                (int)(
                        scrollAmount()
                                * (barHeight - thumbHeight)
                                / maxScroll
                );

        renderBgTexture(
                TEXTURE_SCROLLBAR_THUMB,
                barX - 1,
                barY + thumbY,
                SCROLLBAR_WIDTH + 2,
                thumbHeight,
                graphics
        );
    }

    private boolean hasScrollbar() {
        return maxScrollAmount() > 0;
    }

    protected void renderSelection(
            GuiGraphicsExtractor graphics,
            int top,
            int width,
            int height
    ) {
        renderBgTexture(
                TEXTURE_LIST_SELECTION,
                getRowLeft(),
                top,
                getRowWidth(),
                height,
                graphics
        );
    }

    @Override
    public int getRowLeft() {
        return listX;
    }

    @Override
    public int getRowWidth() {
        return listWidth;
    }

    // 1.20.1 getScrollbarPosition()
    @Override
    protected int scrollBarX() {
        return getRowLeft()
                + listWidth
                - SCROLLBAR_WIDTH;
    }

    public static abstract class PomkotsEntry<E extends PomkotsEntry<E>>
            extends ObjectSelectionList.Entry<E> {
        public PomkotsEntry(
        ) {
        }

        @Override
        public void extractContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float partialTick) {

        }

        // PORT-NOTE(26.3): Entry.renderBack no longer exists; called from AbstractPomkotsSelectionList.extractItem (index dropped).
        public void renderBack(
                GuiGraphicsExtractor graphics,
                int top,
                int left,
                int width,
                int height,
                int mouseX,
                int mouseY,
                boolean hovered,
                float partialTick
        ) {
            renderBgTexture(
                    TEXTURE_LIST_BG_1,
                    left,
                    top,
                    width,
                    height,
                    graphics
            );
        }

        @Override
        public Component getNarration() {
            return Component.literal("");
        }
    }


    private static void renderBgTexture(
            Identifier texture,
            int x, int y,
            int width, int height,
            GuiGraphicsExtractor guiGraphics) {
        renderBgTexture(
                texture,
                x, y,
                width, height,
                0.5F,
                guiGraphics);
    }

    private static void renderBgTexture(
            Identifier texture,
            int x, int y,
            int width, int height,
            float alpha,
            GuiGraphicsExtractor guiGraphics) {

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                0,
                0,
                width,
                height,
                width,
                height,
                ARGB.white(alpha) // alpha
        );
    }
}
