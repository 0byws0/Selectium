package net.byws.selectiummod.ui;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.byws.selectiummod.ui.screen.MenuScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public class Commands
{
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher)
    {
        dispatcher.register(
                ClientCommands.literal("selectium")
                        .then(ClientCommands.literal("menu").
                                executes(Commands::openMenu))

                        .executes(Commands::openMenu)
        );
    }

    private static int openMenu(CommandContext<FabricClientCommandSource> ctx)
    {
        var client = ctx.getSource().getClient().getInstance();
        client.schedule(() -> client.setScreen(new MenuScreen(client.screen)));
        return 1;
    }
}
