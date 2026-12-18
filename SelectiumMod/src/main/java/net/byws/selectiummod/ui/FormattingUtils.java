package net.byws.selectiummod.ui;

import net.byws.selectiummod.config.ConfigJsonObj;
import net.byws.selectiummod.config.ConfigManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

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

    public static Component chatHeader(ChatFormatting color, MutableComponent title)
    {
        return Component.literal("━━━ ")
                .withStyle(ChatFormatting.GRAY)
                .append(title.withStyle(color, ChatFormatting.BOLD))
                .append(Component.literal(" ━━━").withStyle(ChatFormatting.GRAY));
    }

    public static Component chatMessage(ChatFormatting color, MutableComponent message)
    {
        return Component.literal("[Selectium] ")
                .withStyle(ChatFormatting.YELLOW)
                .append(message.withStyle(color));
    }

    public static Component getConfiguredName(Component original, String playerName)
    {
        ConfigManager configManager = ConfigManager.getInstance();
        if (!configManager.getEnableInfo()) return original;

        ConfigJsonObj.PlayerData playerData = configManager.getPlayerData(playerName);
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
