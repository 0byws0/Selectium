package net.byws.selectiummod.ui.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen
{
    private final Screen parent;

    private TabManager tabManager;
    private MenuTabBar tabNavigationBar;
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
        tabNavigationBar = MenuTabBar.builder(tabManager, width)
                .addTab(Component.translatable("gui.selectium-mod.general"), new GeneralTab(font))
                .addTab(Component.translatable("gui.selectium-mod.players"), new PlayersTab(font))
                .addTab(Component.translatable("gui.selectium-mod.stats"), new StatsTab(font))
                .build();

        addRenderableWidget(tabNavigationBar);
        doneButton = addRenderableWidget(Button.builder(Component.translatable("gui.done"),
                        b -> onClose()).build());

        repositionElements();
        tabNavigationBar.selectTab(0, false);
        setInitialFocus(tabNavigationBar);
    }

    @Override
    protected void repositionElements()
    {
        int buttonWidth = Math.clamp(width - 20, 0, 200);
        doneButton.setSize(buttonWidth, 20);
        doneButton.setPosition((width - buttonWidth) / 2, height - 28);

        tabNavigationBar.arrangeElements(width);

        int contentTop = tabNavigationBar.getRectangle().bottom() + 8;
        int contentBottom = Math.max(contentTop, height - 34);
        tabManager.setTabArea(new ScreenRectangle(0, contentTop, width, contentBottom - contentTop));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics)
    {
        super.extractRenderState(graphics);
        graphics.blit(GuiPipeline.TEXTURED, FOOTER_SEPARATOR,
                0, height - 34, 0.0F, 0.0F, width, 2, 32, 2);
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }
}
