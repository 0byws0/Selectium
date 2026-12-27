package net.byws.selectiummod.ui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

import net.byws.selectiummod.config.ConfigManager;
import net.byws.selectiummod.websocket.DiscordConnection;

public final class GeneralTab implements Tab
{
    private final FrameLayout layout = new FrameLayout();

    private final StringWidget settingsLabel, discordLabel;
    private final Button visualsButton, groupsButton, nicknamesButton, autoNicknamesButton, chatButton, dynamicHitboxesButton;
    private final AbstractSliderButton hitboxesSlider;
    private final EditBox tokenBox;
    private final Button discordLinkButton;

    private String token;

    public GeneralTab(Font font)
    {
        ConfigManager configManager = ConfigManager.getInstance();
        DiscordConnection discordConnection = DiscordConnection.getInstance();

        this.settingsLabel = new StringWidget(Component.translatable("gui.selectium-mod.general.settings")
                .withStyle(ChatFormatting.GRAY), font);
        this.visualsButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableInfo(!configManager.getEnableInfo());
            updateDisplay();
        }).build();
        this.groupsButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableGroup(!configManager.getEnableGroup());
            updateDisplay();
        }).build();
        this.nicknamesButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableNickname(!configManager.getEnableNickname());
            updateDisplay();
        }).build();
        this.autoNicknamesButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableAutoNickname(!configManager.getEnableAutoNickname());
            updateDisplay();
        }).build();
        this.hitboxesSlider = new AbstractSliderButton(0, 0, 0, 0,
                Component.empty(), configManager.getHitboxWidth() / 10.0)
        {
            @Override
            protected void updateMessage()
            {
                updateDisplay();
            }

            @Override
            protected void applyValue()
            {
                configManager.setHitboxWidth((int)Math.round(value * 10));
            }
        };
        this.dynamicHitboxesButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableDynamicHitbox(!configManager.getEnableDynamicHitbox());
            updateDisplay();
        }).build();
        this.chatButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableChat(!configManager.getEnableChat());
            updateDisplay();
        }).build();

        this.token = "";
        this.discordLabel = new StringWidget(
                Component.translatable("gui.selectium-mod.general.discord").withStyle(ChatFormatting.GRAY), font);
        this.tokenBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.general.tokenInput"));
        this.tokenBox.setMaxLength(64);
        this.tokenBox.setHint(Component.translatable("gui.selectium-mod.general.tokenInput").withStyle(ChatFormatting.GRAY));
        this.tokenBox.setResponder(value -> { token = value; });
        this.discordLinkButton = Button.builder(Component.empty(), b ->
        {
            if (discordConnection.isDisconnected())
            {
                if (!token.isBlank()) configManager.setToken(token);
                discordConnection.connect().whenCompleteAsync((ws, ex) ->
                                updateDisplay(), Minecraft.getInstance()::execute);
            }
            else if (discordConnection.isConnected())
            {
                configManager.setToken(null);
                configManager.getPlayerList().keySet().forEach(playerUUID ->
                        configManager.removeListPlayer(playerUUID, false));
                discordConnection.disconnect().whenCompleteAsync((ws, ex) ->
                        updateDisplay(), Minecraft.getInstance()::execute);
            }
            updateDisplay();
        }).build();

        updateDisplay();

        visitChildren(layout::addChild);
    }

    @Override
    public Layout getLayout() { return layout; }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer)
    {
        childrenConsumer.accept(settingsLabel);
        childrenConsumer.accept(visualsButton);
        childrenConsumer.accept(groupsButton);
        childrenConsumer.accept(nicknamesButton);
        childrenConsumer.accept(autoNicknamesButton);
        childrenConsumer.accept(hitboxesSlider);
        childrenConsumer.accept(dynamicHitboxesButton);
        childrenConsumer.accept(chatButton);
        childrenConsumer.accept(discordLabel);
        childrenConsumer.accept(tokenBox);
        childrenConsumer.accept(discordLinkButton);
    }

    @Override
    public void doLayout(ScreenRectangle screenRectangle)
    {
        int contentWidth = Math.clamp(screenRectangle.width() - 100, 0, 420);
        int left = screenRectangle.left() + (screenRectangle.width() - contentWidth) / 2;
        int top = screenRectangle.top();

        int halfWidth = Math.max(0, contentWidth / 2 - 2);

        settingsLabel.setPosition(left, top);
        visualsButton.setSize(contentWidth, 20);
        visualsButton.setPosition(left, top + 18);
        groupsButton.setSize(halfWidth, 20);
        groupsButton.setPosition(left, top + 42);
        nicknamesButton.setSize(halfWidth, 20);
        nicknamesButton.setPosition(left, top + 66);
        autoNicknamesButton.setSize(halfWidth, 20);
        autoNicknamesButton.setPosition(left, top + 90);
        hitboxesSlider.setSize(halfWidth, 20);
        hitboxesSlider.setPosition(left + halfWidth + 2, top + 42);
        dynamicHitboxesButton.setSize(halfWidth, 20);
        dynamicHitboxesButton.setPosition(left + halfWidth + 2, top + 66);
        chatButton.setSize(halfWidth, 20);
        chatButton.setPosition(left + halfWidth + 2, top + 90);

        discordLabel.setPosition(left, top + 122);
        tokenBox.setSize((int)(contentWidth / 1.4), 20);
        tokenBox.setPosition(left, top + 140);
        discordLinkButton.setSize(contentWidth - (int)(contentWidth / 1.4), 20);
        discordLinkButton.setPosition(left + (int)(contentWidth / 1.4), top + 140);
    }

    private void updateDisplay()
    {
        ConfigManager configManager = ConfigManager.getInstance();
        DiscordConnection discordConnection = DiscordConnection.getInstance();

        boolean infoEnabled = configManager.getEnableInfo();
        int hitboxWidth = configManager.getHitboxWidth();

        visualsButton.setMessage(Component.translatable("gui.selectium-mod.general.allVisuals", state(infoEnabled))
                .withStyle(ChatFormatting.WHITE));
        groupsButton.active = infoEnabled;
        groupsButton.setMessage(Component.translatable("gui.selectium-mod.general.groups", state(configManager.getEnableGroup()))
                .withStyle(ChatFormatting.WHITE));
        nicknamesButton.active = infoEnabled;
        nicknamesButton.setMessage(Component.translatable("gui.selectium-mod.general.nicknames", state(configManager.getEnableNickname()))
                .withStyle(ChatFormatting.WHITE));
        autoNicknamesButton.setMessage(Component.translatable("gui.selectium-mod.general.autoNicknames", state(configManager.getEnableAutoNickname()))
                .withStyle(ChatFormatting.WHITE));
        hitboxesSlider.active = infoEnabled;
        hitboxesSlider.setMessage(Component.translatable("gui.selectium-mod.general.hitboxes", (hitboxWidth == 0) ?
                        state(false) : Component.literal(hitboxWidth + " px").withStyle(ChatFormatting.GREEN))
                .withStyle(ChatFormatting.WHITE));
        dynamicHitboxesButton.active = infoEnabled && hitboxWidth > 0;
        dynamicHitboxesButton.setMessage(Component.translatable("gui.selectium-mod.general.dynamicHitboxes", state(configManager.getEnableDynamicHitbox()))
                .withStyle(ChatFormatting.WHITE));
        chatButton.active = infoEnabled;
        chatButton.setMessage(Component.translatable("gui.selectium-mod.general.chat", state(configManager.getEnableChat()))
                .withStyle(ChatFormatting.WHITE));

        tokenBox.active = false;
        discordLinkButton.active = false;
        if (discordConnection.isConnecting())
        {
            discordLinkButton.setMessage(Component.translatable("gui.selectium-mod.general.discordConnecting")
                    .withStyle(ChatFormatting.GRAY));
        }
        else if (discordConnection.isDisconnecting())
        {
            discordLinkButton.setMessage(Component.translatable("gui.selectium-mod.general.discordDisconnecting")
                    .withStyle(ChatFormatting.GRAY));
        }
        else if (discordConnection.isConnected())
        {
            discordLinkButton.active = true;
            discordLinkButton.setMessage(Component.translatable("gui.selectium-mod.general.discordDisconnect")
                    .withStyle(ChatFormatting.RED));
        }
        else
        {
            tokenBox.active = true;
            discordLinkButton.active = true;
            discordLinkButton.setMessage(Component.translatable("gui.selectium-mod.general.discordConnect")
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    private static Component state(boolean enabled)
    {
        return Component.translatable(enabled ? "gui.selectium-mod.general.on" : "gui.selectium-mod.general.off")
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }
}
