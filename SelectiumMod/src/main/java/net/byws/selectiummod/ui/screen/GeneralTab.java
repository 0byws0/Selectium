package net.byws.selectiummod.ui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

import net.byws.selectiummod.config.ConfigManager;
import net.byws.selectiummod.websocket.DiscordConnection;

public final class GeneralTab implements Tab
{
    private final StringWidget settingsLabel, discordLabel;
    private final Button visualsButton, groupsButton, nicknamesButton, hitboxesButton, chatButton;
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
            updateState();
        }).build();
        this.groupsButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableGroupInfo(!configManager.getEnableGroupInfo());
            updateState();
        }).build();
        this.nicknamesButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableNicknameInfo(!configManager.getEnableNicknameInfo());
            updateState();
        }).build();
        this.hitboxesButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableHitboxes(!configManager.getEnableHitboxes());
            updateState();
        }).build();
        this.chatButton = Button.builder(Component.empty(), b ->
        {
            configManager.setEnableChat(!configManager.getEnableChat());
            updateState();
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
                                updateState(), Minecraft.getInstance()::execute);
            }
            else if (discordConnection.isConnected())
            {
                configManager.setToken(null);
                configManager.getPlayerList().keySet().forEach(playerUUID ->
                        configManager.removeListPlayer(playerUUID, false));
                discordConnection.disconnect().whenCompleteAsync((ws, ex) ->
                        updateState(), Minecraft.getInstance()::execute);
            }
            updateState();
        }).build();

        updateState();
    }

    @Override
    public Component getTabTitle() { return Component.translatable("gui.selectium-mod.general"); }

    @Override
    public Component getTabExtraNarration() { return getTabTitle(); }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer)
    {
        childrenConsumer.accept(settingsLabel);
        childrenConsumer.accept(visualsButton);
        childrenConsumer.accept(groupsButton);
        childrenConsumer.accept(nicknamesButton);
        childrenConsumer.accept(hitboxesButton);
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
        hitboxesButton.setSize(halfWidth, 20);
        hitboxesButton.setPosition(left + halfWidth + 2, top + 42);
        chatButton.setSize(halfWidth, 20);
        chatButton.setPosition(left + halfWidth + 2, top + 66);

        discordLabel.setPosition(left, top + 122);
        tokenBox.setSize((int)(contentWidth / 1.4), 20);
        tokenBox.setPosition(left, top + 140);
        discordLinkButton.setSize(contentWidth - (int)(contentWidth / 1.4), 20);
        discordLinkButton.setPosition(left + (int)(contentWidth / 1.4), top + 140);
    }

    private void updateState()
    {
        ConfigManager configManager = ConfigManager.getInstance();
        DiscordConnection discordConnection = DiscordConnection.getInstance();

        boolean infoEnabled = configManager.getEnableInfo();

        groupsButton.active = infoEnabled;
        nicknamesButton.active = infoEnabled;
        hitboxesButton.active = infoEnabled;
        chatButton.active = infoEnabled;
        visualsButton.setMessage(Component.translatable("gui.selectium-mod.general.allVisuals", state(infoEnabled))
                .withStyle(ChatFormatting.WHITE));
        groupsButton.setMessage(Component.translatable("gui.selectium-mod.general.groups", state(configManager.getEnableGroupInfo()))
                .withStyle(ChatFormatting.WHITE));
        nicknamesButton.setMessage(Component.translatable("gui.selectium-mod.general.nicknames", state(configManager.getEnableNicknameInfo()))
                .withStyle(ChatFormatting.WHITE));
        hitboxesButton.setMessage(Component.translatable("gui.selectium-mod.general.hitboxes", state(configManager.getEnableHitboxes()))
                .withStyle(ChatFormatting.WHITE));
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
