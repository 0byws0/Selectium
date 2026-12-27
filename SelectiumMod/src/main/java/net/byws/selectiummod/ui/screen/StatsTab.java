package net.byws.selectiummod.ui.screen;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.byws.selectiummod.config.ConfigManager;

public final class StatsTab implements Tab
{
    private final FrameLayout layout = new FrameLayout();

    private final StringWidget personalKillsLabel, sharedKillsLabel;
    private final StringWidget personalKillsValue, sharedKillsValue;

    public StatsTab(Font font)
    {
        ConfigManager configManager = ConfigManager.getInstance();

        this.personalKillsLabel = new StringWidget(Component.translatable("gui.selectium-mod.stats.personalKills")
                .withStyle(ChatFormatting.RED), font);
        this.personalKillsValue = new StringWidget(Component.literal(String.valueOf(configManager.getKills(true)))
                .withStyle(ChatFormatting.RED), font);
        this.sharedKillsLabel = new StringWidget(Component.translatable("gui.selectium-mod.stats.sharedKills")
                .withStyle(ChatFormatting.DARK_RED), font);
        this.sharedKillsValue = new StringWidget(Component.literal(String.valueOf(configManager.getKills(false)))
                .withStyle(ChatFormatting.DARK_RED), font);

        visitChildren(layout::addChild);
    }

    @Override
    public Layout getLayout() { return layout; }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer)
    {
        childrenConsumer.accept(personalKillsLabel);
        childrenConsumer.accept(personalKillsValue);
        childrenConsumer.accept(sharedKillsLabel);
        childrenConsumer.accept(sharedKillsValue);
    }

    private void layoutRow(StringWidget label, StringWidget value, int left, int y, int width)
    {
        int valueX = left + width - value.getWidth();
        label.setMaxWidth(Math.max(1, valueX - left - 8), StringWidget.TextOverflow.SCROLLING);
        label.setPosition(left, y);
        value.setPosition(valueX, y);
    }

    @Override
    public void doLayout(ScreenRectangle screenRectangle)
    {
        int contentWidth = Math.clamp(screenRectangle.width() - 140, 0, 420);
        int left = screenRectangle.left() + (screenRectangle.width() - contentWidth) / 2;
        int top = screenRectangle.top();

        layoutRow(personalKillsLabel, personalKillsValue, left, top + 8, contentWidth);
        layoutRow(sharedKillsLabel, sharedKillsValue, left, top + 30, contentWidth);
    }
}
