package net.byws.selectiummod.ui;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.byws.selectiummod.config.ConfigManager;
import net.byws.selectiummod.ui.screen.MenuScreen;
import net.byws.selectiummod.websocket.DiscordConnection;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class Commands
{
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher)
    {
        var whisper = ClientCommands.literal("w").then(ClientCommands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx ->
                                        sendChatMessage(ctx, StringArgumentType.getString(ctx,"message"))));

        dispatcher.register(ClientCommands.literal("selectium")
                .then(ClientCommands.literal("menu").executes(Commands::openMenu))
                .then(whisper)
                .executes(Commands::openMenu));
        dispatcher.register(ClientCommands.literal("sl").then(whisper));
    }

    private static int openMenu(CommandContext<FabricClientCommandSource> ctx)
    {
        var client = ctx.getSource().getClient().getInstance();
        client.schedule(() -> client.gui.setScreen(new MenuScreen(client.gui.screen())));
        return 1;
    }

    private static int sendChatMessage(CommandContext<FabricClientCommandSource> ctx, String msg)
    {
        ConfigManager configManager = ConfigManager.getInstance();
        DiscordConnection discordConnection = DiscordConnection.getInstance();

        if (!discordConnection.isConnected())
        {
            ctx.getSource().sendFeedback(FormattingUtils.chatMessage(Component.translatable("commands.selectium-mod.sendChatMessage.invalid")
                    .withStyle(ChatFormatting.RED)));
        }
        else if (!configManager.getEnableInfo() || !configManager.getEnableChat())
        {
            ctx.getSource().sendFeedback(FormattingUtils.chatMessage(Component.translatable("commands.selectium-mod.sendChatMessage.failed")
                    .withStyle(ChatFormatting.RED)));
        }
        else
        {
            discordConnection.pushData(DiscordConnection.Actions.CHAT, msg);
        }

        return 1;
    }
}
