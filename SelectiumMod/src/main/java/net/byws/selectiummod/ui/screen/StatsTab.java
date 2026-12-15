package net.byws.selectiummod.ui.screen;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.byws.selectiummod.config.ConfigManager;

public final class StatsTab implements Tab
{
    private final StringWidget personalKillsLabel;
    private final StringWidget sharedKillsLabel;

    public StatsTab(Font font)
    {
        this.personalKillsLabel = new StringWidget(Component.empty(), font);
        this.sharedKillsLabel = new StringWidget(Component.empty(), font);

        update();
    }

    @Override
    public Component getTabTitle() { return Component.translatable("gui.selectium-mod.stats"); }

    @Override
    public Component getTabExtraNarration() { return getTabTitle(); }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer)
    {
        childrenConsumer.accept(personalKillsLabel);
        childrenConsumer.accept(sharedKillsLabel);
    }

    @Override
    public void doLayout(ScreenRectangle screenRectangle)
    {
        int contentWidth = Math.clamp(screenRectangle.width() - 140, 0, 420);
        int left = screenRectangle.left() + (screenRectangle.width() - contentWidth) / 2;
        int top = screenRectangle.top();

        personalKillsLabel.setMaxWidth(contentWidth);
        personalKillsLabel.setPosition(left, top + 8);

        sharedKillsLabel.setMaxWidth(contentWidth);
        sharedKillsLabel.setPosition(left, top + 30);
    }

    private void update()
    {
        ConfigManager configManager = ConfigManager.getInstance();

        personalKillsLabel.setMessage(Component.translatable("gui.selectium-mod.stats.personalKills",
                        configManager.getKills(true)).withStyle(ChatFormatting.RED));
        sharedKillsLabel.setMessage(Component.translatable("gui.selectium-mod.stats.sharedKills",
                        configManager.getKills(false)).withStyle(ChatFormatting.DARK_RED));
    }
}
