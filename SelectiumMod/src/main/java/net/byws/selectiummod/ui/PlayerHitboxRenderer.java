package net.byws.selectiummod.ui;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.entity.player.Player;

import net.byws.selectiummod.config.ConfigManager;

public final class PlayerHitboxRenderer
{
    public static void render(LevelExtractionContext context)
    {
        Minecraft client = Minecraft.getInstance();
        ConfigManager configManager = ConfigManager.getInstance();

        if (!configManager.getEnableInfo() || configManager.getHitboxWidth() == 0 || client.player == null) return;

        float partialTick = context.deltaTracker().getGameTimeDeltaPartialTick(true);

        for (Player player : context.level().players())
        {
            if ((player == client.player && client.options.getCameraType().isFirstPerson()) ||
                    player.isInvisible() || player.isSpectator() || !player.isAlive()) continue;

            var playerData = configManager.getPlayerData(player.getGameProfile().name());
            var boxColor = 0xFF000000 | ((playerData == null) ?
                    ChatFormatting.WHITE.getColor() : playerData.getDominantColor().getColor());
            var boxWidth = configManager.getHitboxWidth() +
                    ((configManager.getEnableDynamicHitbox() && client.crosshairPickEntity == player) ? 9.0f : 0.0f);

            Gizmos.cuboid(player.getBoundingBox().move(player.getPosition(partialTick).subtract(player.position())),
                    GizmoStyle.stroke(boxColor, boxWidth));
        }
    }
}
