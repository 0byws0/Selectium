package net.byws.selectiummod.ui;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.network.chat.TextColor;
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
            int boxColor = 0xFF000000 | ((playerData == null) ?
                    TextColor.WHITE : TextColor.fromLegacyFormat(playerData.getDominantColor())).getValue();
            var boxWidth = (configManager.getEnableDynamicHitbox() && client.crosshairPickEntity == player) ?
                    10 * (float)Math.pow(configManager.getHitboxWidth(), 0.4) : configManager.getHitboxWidth();

            Gizmos.cuboid(player.getBoundingBox().move(player.getPosition(partialTick).subtract(player.position())),
                    GizmoStyle.stroke(boxColor, boxWidth));
        }
    }
}
