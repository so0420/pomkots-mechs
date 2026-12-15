package grcmcs.minecraft.mods.pomkotsmechs.client.gui.narration;

import grcmcs.minecraft.mods.pomkotsmechs.platform.Platform;
import grcmcs.minecraft.mods.pomkotsmechs.client.sound.PomkotsBGMManager;
import grcmcs.minecraft.mods.pomkotsmechs.sounds.bgm.BGMState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class IntroNarrationScreen extends Screen {
    private final List<Cut> cutsDefinition = List.of(
            new Cut.ImageCut(null,
                    List.of(
                            "{text.pomkotsmechs.gui.opening.00}"
                    ),
                    40, 40, 20
            ),
            new Cut.DarkCut(20),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_01.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.01.1}",
                            "{text.pomkotsmechs.gui.opening.01.2}"
                    ),
                    20, 60, 20
            ),
            new Cut.DarkCut(20),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_02_01.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.02}"
                    ),
                    20, 80, 20
            ),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_02_02.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.03}"
                    ),
                    20, 80, 20
            ),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_03.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.04}"
                    ),
                    20, 80, 20
            ),
            new Cut.DarkCut(20),
            new Cut.ImageCut(null,
                    List.of(
                            "{text.pomkotsmechs.gui.opening.05}"
                    ),
                    20, 80, 20
            ),
            new Cut.DarkCut(20),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_04_01.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.06}"
                    ),
                    20, 80, 20
            ),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_04_02.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.07}"
                    ),
                    20, 80, 20
            ),
            new Cut.ImageCut("pomkotsmechs:textures/scene/intro_04_03.png",
                    List.of(
                            "{text.pomkotsmechs.gui.opening.08}"
                    ),
                    20, 80, 20
            ),
            new Cut.DarkCut(20),
            new Cut.ImageCut(null,
                    List.of(
                            "{text.pomkotsmechs.gui.opening.09}"
                    ),
                    20, 60, 20
            )
    );

    private int cutIndex = 0;
    private int tickNum = 0;

    public IntroNarrationScreen() {
        super(Component.empty());
        tickNum = 0;
    }

    @Override
    public void tick() {
        if (tickNum == 10) {
            PomkotsBGMManager.setState(BGMState.OPENING);
        }

        if (cutIndex >= cutsDefinition.size()) {
            this.quitIntro();

            return;
        }

        Cut current = cutsDefinition.get(cutIndex);
        current.tick(this);

        if (current.isFinished()) {
            cutIndex++;
        }

        tickNum++;
    }

    private void quitIntro() {
        if (Platform.isForge()) {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                mc.gui.setScreen(null);
            });
        } else {
            this.minecraft.gui.setScreen(null);
        }
        PomkotsBGMManager.setState(BGMState.RUIN_CITY);
    }

    // PORT-NOTE(26.3): the framework now draws a screen background before extractRenderState; 1.20.1 drew none here.
    @Override
    public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTicks) {
        gfx.fill(0, 0, this.width, this.height, 0xFF000000);
        if (cutIndex < cutsDefinition.size()) {
            cutsDefinition.get(cutIndex).render(gfx, this, this.font, partialTicks);
        }
        super.extractRenderState(gfx, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            this.quitIntro();
            return true;
        }
        return super.keyPressed(event);
    }
}

