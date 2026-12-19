package net.byws.selectiummod.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import net.byws.selectiummod.config.ConfigManager;

public class FormattingUtils
{
    public static void resetComponent(Component component, String targetText)
    {
        if (component instanceof MutableComponent mutableComponent && component.getString().contains(targetText))
        {
            mutableComponent.setStyle(mutableComponent.getStyle().withColor(ChatFormatting.RESET));
        }

        for (Component sibling : component.getSiblings()) resetComponent(sibling, targetText);
    }

    public static Component chatHeader(String title) { return chatHeader(Component.literal(title).withStyle(ChatFormatting.YELLOW)); }

    public static Component chatHeader(MutableComponent title)
    {
        return Component.literal("━━━ ")
                .withStyle(ChatFormatting.GRAY)
                .append(title.withStyle(ChatFormatting.BOLD))
                .append(Component.literal(" ━━━").withStyle(ChatFormatting.GRAY));
    }

    public static Component chatMessage(String message) { return chatMessage(Component.literal(message).withStyle(ChatFormatting.WHITE)); }

    public static Component chatMessage(MutableComponent message)
    {
        return Component.literal("[Selectium] ")
                .withStyle(ChatFormatting.YELLOW)
                .append(message);
    }

    public static Component getConfiguredName(Component original, String playerName)
    {
        ConfigManager configManager = ConfigManager.getInstance();
        if (!configManager.getEnableInfo()) return original;

        var playerData = configManager.getPlayerData(playerName);
        MutableComponent modifiedOriginal = (original == null) ? Component.literal(playerName) : original.copy();
        resetComponent(modifiedOriginal, playerName);
        if (playerData == null) return modifiedOriginal.withStyle(ChatFormatting.WHITE);

        MutableComponent updatedName = Component.empty().withStyle(playerData.getDominantColor());

        if (configManager.getEnableGroupInfo() && !playerData.getDominantGroup().isEmpty())
        {
            updatedName.append("[" + playerData.getDominantGroup() + "] ");
        }

        updatedName.append(modifiedOriginal);

        if (configManager.getEnableNicknameInfo() &&
                !playerName.equals(playerData.getDominantNickname()) && !playerData.getDominantNickname().isEmpty())
        {
            updatedName.append(" (" + playerData.getDominantNickname() + ")");
        }

        return updatedName;
    }
}
