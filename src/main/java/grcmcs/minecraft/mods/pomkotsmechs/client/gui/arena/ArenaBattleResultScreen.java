package grcmcs.minecraft.mods.pomkotsmechs.client.gui.arena;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.dto.ArenaRank;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.util.ARGB;

public class ArenaBattleResultScreen extends AbstractContainerScreen<ArenaBattleResultMenu> {

    // =========================================================
    // TEXTURES
    // =========================================================

    private static final Identifier TEXTURE_BG_1 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_hangar.png");
    private static final Identifier TEXTURE_BG_2 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_gradient.png");
    private static final Identifier TEXTURE_BUTTON = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/button_normal.png");
    private static final Identifier TEXTURE_PANEL_INV_PLAYER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_player.png");
    private static final Identifier TEXTURE_PANEL_INV_REWARDS = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_arena_rewards.png");

    private static final Identifier TEXTURE_OFFERS_PANEL = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/mech_trader_offers.png");
    private static final Identifier TEXTURE_CARD = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/arena_fighter_card.png");
    private static final Identifier TEXTURE_CARD_SELECTED = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/mech_trader_card_selected.png");
    private static final Identifier TEXTURE_SCROLL_BAR_BG = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/scroll_bar_background.png");
    private static final Identifier TEXTURE_SCROLL_BAR = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/scroll_bar.png");
    private static final Identifier TEXTURE_ITEM_CONTAINER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/item_container.png");

    // =========================================================
    // Component Settings
    // =========================================================

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;

    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;

    private static final int CARD_WIDTH = 164;
    private static final int CARD_HEIGHT = 130;

    private int leftCardOffsetX = 0;
    private int leftCardOffsetY = 0;

    private int rightCardOffsetX = 0;
    private int rightCardOffsetY = 0;

    private final ArenaMatchResultData.FighterResult challenger;
    private final ArenaMatchResultData.FighterResult opponent;

    public ArenaBattleResultScreen(
            ArenaBattleResultMenu menu,
            Inventory inventory,
            Component title
    ) {
        super(
                menu,
                inventory,
                title,
                GUI_WIDTH,
                GUI_HEIGHT
        );

        challenger = menu.getChallengerResult();
        opponent = menu.getOpponentResult();
    }

    @Override
    protected void init() {

        super.init();

        int offsetX = 20;
        int offsetY = 10;

        this.leftCardOffsetX = offsetX + 28;
        this.leftCardOffsetY = offsetY;
        this.rightCardOffsetX = offsetX + 28 + CARD_WIDTH + 28 + 28;
        this.rightCardOffsetY = offsetY;
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        renderFighterCard(
                guiGraphics,
                challenger,
                leftCardOffsetX,
                leftCardOffsetY,
                true
        );

        renderFighterCard(
                guiGraphics,
                opponent,
                rightCardOffsetX,
                leftCardOffsetY,
                false
        );

        super.extractRenderState(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick
        );
    }

    // PORT-NOTE(26.3): renderBg is no longer a hook; 1.20.1 AbstractContainerScreen.render drew it right before the widgets and slots.
    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(guiGraphics, partialTick, mouseX, mouseY);
        super.extractContents(guiGraphics, mouseX, mouseY, partialTick);
    }

    protected void renderBg(GuiGraphicsExtractor guiGraphics, float f, int i, int j) {
        renderBgTexture(
                TEXTURE_PANEL_INV_REWARDS,
                leftCardOffsetX,
                leftCardOffsetY + 10 + CARD_HEIGHT,
                164,
                94,
                guiGraphics
        );

        guiGraphics.text(
                font,
                "Rewards",
                leftCardOffsetX + 18,
                leftCardOffsetY + 10 + CARD_HEIGHT + 4,
                0xFFFFFFFF
        );

        int offsetX = leftCardOffsetX + 25 + 26;
        int offsetY = leftCardOffsetY + 10 + CARD_HEIGHT + 26;

        guiGraphics.text(
                font,
                "Match Reward",
                offsetX,
                offsetY,
                0xFFFFFFFF
        );

        guiGraphics.text(
                font,
                "Rank Reward",
                offsetX,
                offsetY + 18,
                0xFFFFFFFF
        );

        guiGraphics.text(
                font,
                "Special Reward",
                offsetX,
                offsetY + 36,
                0xFFFFFFFF
        );

        renderBgTexture(
                TEXTURE_PANEL_INV_PLAYER,
                rightCardOffsetX,
                leftCardOffsetY + 10 + CARD_HEIGHT,
                164,
                94,
                guiGraphics
        );

        guiGraphics.text(
                font,
                "Player Inventory",
                rightCardOffsetX + 18,
                leftCardOffsetY + 10 + CARD_HEIGHT + 4,
                0xFFFFFFFF
        );

    }

    private void renderHeader(
            GuiGraphicsExtractor gg
    ) {

        String title;

        switch (challenger.getResultType()) {

            case ArenaMatchResultData.FighterResult.RESULT_WIN ->
                    title = "VICTORY";

            case ArenaMatchResultData.FighterResult.RESULT_LOSE ->
                    title = "DEFEAT";

            default ->
                    title = "DRAW";
        }

        int color =
                switch (challenger.getResultType()) {

                    case ArenaMatchResultData.FighterResult.RESULT_WIN ->
                            0xFF55FF55;

                    case ArenaMatchResultData.FighterResult.RESULT_LOSE ->
                            0xFFFF5555;

                    default ->
                            0xFFFFFF55;
                };

        gg.centeredText(
                font,
                title,
                leftPos + imageWidth / 2,
                topPos + 10,
                color
        );
    }

    private void renderFighterCard(
            GuiGraphicsExtractor gg,
            ArenaMatchResultData.FighterResult result,
            int x,
            int y,
            boolean challenger
    ) {
        gg.fill(
                x,
                y,
                x + CARD_WIDTH,
                y + CARD_HEIGHT,
                0x66000000
        );

        int line = y + 8;

        gg.centeredText(
                font,
                result.getDisplayName(),
                x + CARD_WIDTH / 2,
                line,
                0xFFFFFFFF
        );

        line += 16;

        renderResultBadge(
                gg,
                result,
                x + 8,
                line
        );

        line += 18;

        drawChangeLine(
                gg,
                "Rating",
                result.getRatingBefore(),
                result.getRatingAfter(),
                x,
                line
        );

        line += 14;

        drawChangeLine(
                gg,
                "Wins",
                result.getWinsBefore(),
                result.getWinsAfter(),
                x,
                line
        );

        line += 14;

        drawChangeLine(
                gg,
                "Losses",
                result.getLossesBefore(),
                result.getLossesAfter(),
                x,
                line
        );

        line += 14;

        drawChangeLine(
                gg,
                "Draws",
                result.getDrawsBefore(),
                result.getDrawsAfter(),
                x,
                line
        );

        line += 18;

        gg.text(
                font,
                "Rank",
                x + 8,
                line,
                0xFFAAAAAA
        );

        gg.text(
                font,
                result.getRankBefore()
                        + " -> "
                        + result.getRankAfter(),
                x + 60,
                line,
                getRankColor(
                        result.getRankAfter()
                )
        );
    }

    private void renderResultBadge(
            GuiGraphicsExtractor gg,
            ArenaMatchResultData.FighterResult result,
            int x,
            int y
    ) {

        String text;
        int color;

        switch (result.getResultType()) {

            case ArenaMatchResultData.FighterResult.RESULT_WIN -> {
                text = "WIN";
                color = 0xFF55FF55;
            }

            case ArenaMatchResultData.FighterResult.RESULT_LOSE -> {
                text = "LOSE";
                color = 0xFFFF5555;
            }

            default -> {
                text = "DRAW";
                color = 0xFFFFFF55;
            }
        }

        gg.text(
                font,
                text,
                x,
                y,
                color
        );
    }

    private void drawChangeLine(
            GuiGraphicsExtractor gg,
            String label,
            int before,
            int after,
            int x,
            int y
    ) {

        gg.text(
                font,
                label,
                x + 8,
                y,
                0xFFAAAAAA
        );

        int color;

        if (after > before) {
            color = 0xFF55FF55;
        }
        else if (after < before) {
            color = 0xFFFF5555;
        }
        else {
            color = 0xFFFFFFFF;
        }

        gg.text(
                font,
                before + " -> " + after,
                x + 60,
                y,
                color
        );
    }

    private int getRankColor(
            String rank
    ) {
        var r = ArenaRank.getRank(rank);
        return ARGB.opaque(r.getColor());
    }


    @Override
    protected void extractLabels(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY
    ) {
    }


    private void renderBgTexture(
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

    private void renderBgTexture(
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
