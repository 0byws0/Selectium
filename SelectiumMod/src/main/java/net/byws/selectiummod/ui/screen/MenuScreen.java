package net.byws.selectiummod.ui.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen
{
    private final Screen parent;

    private TabManager tabManager;
    private TabNavigationBar tabNavigationBar;
    private Button doneButton;

    public MenuScreen(Screen parent)
    {
        super(Component.literal("Selectium"));
        this.parent = parent;
    }

    @Override
    protected void init()
    {
        tabManager = new TabManager(this::addRenderableWidget, this::removeWidget, tab -> {}, tab -> {});
        tabNavigationBar = TabNavigationBar.builder(tabManager, width)
                .addTabs(new GeneralTab(font))
                .addTabs(new PlayersTab(font))
                .addTabs(new StatsTab(font))
                .build();
        tabNavigationBar.updateWidth(width);

        addRenderableWidget(tabNavigationBar);
        doneButton = addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(0, 0, 200, 20)
                .build());

        repositionElements();
        tabNavigationBar.selectTab(0, false);
        setInitialFocus(tabNavigationBar);
    }

    @Override
    protected void repositionElements()
    {
        int buttonWidth = Math.clamp(width - 20, 0, 200);
        doneButton.setWidth(buttonWidth);
        doneButton.setPosition((width - buttonWidth) / 2, height - 28);

        tabNavigationBar.updateWidth(width);

        int contentTop = tabNavigationBar.getRectangle().bottom() + 8;
        int contentBottom = Math.max(contentTop, height - 34);
        tabManager.setTabArea(new ScreenRectangle(0, contentTop, width, contentBottom - contentTop));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick)
    {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, FOOTER_SEPARATOR,
                0, height - 34, 0.0F, 0.0F, width, 2, 32, 2);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
