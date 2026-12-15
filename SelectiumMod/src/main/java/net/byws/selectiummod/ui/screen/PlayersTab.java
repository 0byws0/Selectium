package net.byws.selectiummod.ui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.*;
import java.util.function.Consumer;

import net.byws.selectiummod.config.ConfigJsonObj;
import net.byws.selectiummod.config.ConfigManager;

public final class PlayersTab implements Tab
{
    private final EditBox searchBox;
    private final PlayerList playerList;
    private final StringWidget playerNameLabel;
    private final StringWidget playerUUIDLabel;
    private final StringWidget personalLabel;
    private final EnumMap<ConfigJsonObj.Category, Button> categoryButtons = new EnumMap<>(ConfigJsonObj.Category.class);
    private final EditBox groupBox;
    private final EditBox nicknameBox;
    private final StringWidget sharedLabel;
    private final StringWidget categoryLabel;
    private final StringWidget groupLabel;
    private final StringWidget nicknameLabel;
    //private final Button removeButton;

    private String query = "";
    private UUID selectedPlayerUUID;

    public PlayersTab(Font font)
    {
        ConfigManager configManager = ConfigManager.getInstance();

        this.selectedPlayerUUID = null;
        this.searchBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.translatable("gui.selectium-mod.players.search").withStyle(ChatFormatting.GRAY));
        this.searchBox.setResponder(value ->
        {
            query = value.toLowerCase();
            update();
        });
        this.playerList = new PlayerList(Minecraft.getInstance(), font);

        this.playerNameLabel = new StringWidget(Component.empty(), font);
        this.playerUUIDLabel = new StringWidget(Component.empty(), font);

        this.personalLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.personal")
                .withStyle(ChatFormatting.GRAY), font);
        for (ConfigJsonObj.Category cat : ConfigJsonObj.Category.values())
        {
            categoryButtons.put(cat, Button.builder(Component.literal(cat.name()).withStyle(cat.CLIENT_COLOR_FORMAT), b ->
            {
                configManager.editListPlayer(selectedPlayerUUID, true, cat, null, null);
                update();
            }).build());
        }
        this.groupBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.group", ""));
        this.groupBox.setMaxLength(64);
        this.groupBox.setHint(Component.translatable("gui.selectium-mod.players.group", "").withStyle(ChatFormatting.GRAY));
        this.groupBox.setResponder(value ->
        {
            configManager.editListPlayer(selectedPlayerUUID, true, null, value, null);
            update();
        });
        this.nicknameBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.nickname", ""));
        this.nicknameBox.setMaxLength(64);
        this.nicknameBox.setHint(Component.translatable("gui.selectium-mod.players.nickname", "").withStyle(ChatFormatting.GRAY));
        this.nicknameBox.setResponder(value ->
        {
            configManager.editListPlayer(selectedPlayerUUID, true, null, null, value);
            update();
        });

        this.sharedLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.shared")
                .withStyle(ChatFormatting.GRAY), font);
        this.categoryLabel = new StringWidget(Component.empty(), font);
        this.groupLabel = new StringWidget(Component.empty(), font);
        this.nicknameLabel = new StringWidget(Component.empty(), font);

        //this.removeButton = Button.builder(text("remove_personal"), button -> this.setCategory(null)).build();
        update();
    }

    @Override
    public Component getTabTitle() { return Component.translatable("gui.selectium-mod.players"); }

    @Override
    public Component getTabExtraNarration() { return this.getTabTitle(); }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer)
    {
        childrenConsumer.accept(searchBox);
        childrenConsumer.accept(playerList);
        childrenConsumer.accept(playerNameLabel);
        childrenConsumer.accept(playerUUIDLabel);
        childrenConsumer.accept(personalLabel);
        categoryButtons.values().forEach(childrenConsumer);
        childrenConsumer.accept(groupBox);
        childrenConsumer.accept(nicknameBox);
        childrenConsumer.accept(sharedLabel);
        childrenConsumer.accept(categoryLabel);
        childrenConsumer.accept(groupLabel);
        childrenConsumer.accept(nicknameLabel);
        // childrenConsumer.accept(removeButton);
    }

    @Override
    public void doLayout(ScreenRectangle area)
    {
        int contentWidth = Math.clamp(area.width() - 32, 0, 640);
        int left = area.left() + (area.width() - contentWidth) / 2;
        int top = area.top();

        int rosterWidth = Math.clamp((contentWidth - 20) * 36 / 100, 80, 170);
        int detailsLeft = left + rosterWidth + 12;
        int detailsWidth = Math.max(0, contentWidth - rosterWidth - 12);
        int listHeight = Math.max(0, area.height() - 34);

        this.searchBox.setSize(rosterWidth, 18);
        this.searchBox.setPosition(left, top);

        this.playerList.setSize(rosterWidth, listHeight);
        this.playerList.setPosition(left, top + 22);

        playerNameLabel.setMaxWidth(detailsWidth);
        playerNameLabel.setPosition(detailsLeft, top);
        playerUUIDLabel.setMaxWidth(detailsWidth);
        playerUUIDLabel.setPosition(detailsLeft, top + 12);
        personalLabel.setPosition(detailsLeft, top + 26);

        int categoryWidth = Math.max(0, (detailsWidth - 4 * (categoryButtons.size() - 1)) / categoryButtons.size());
        for (ConfigJsonObj.Category cat : ConfigJsonObj.Category.values())
        {
            categoryButtons.get(cat).setSize(categoryWidth, 18);
            categoryButtons.get(cat).setPosition(detailsLeft + cat.ordinal() * (categoryWidth + 4), top + 38);
        }

        groupBox.setSize(detailsWidth, 18);
        groupBox.setPosition(detailsLeft, top + 60);
        nicknameBox.setSize(detailsWidth, 18);
        nicknameBox.setPosition(detailsLeft, top + 82);

        sharedLabel.setMaxWidth(detailsWidth);
        sharedLabel.setPosition(detailsLeft, top + 106);
        categoryLabel.setPosition(detailsLeft, top + 120);
        groupLabel.setPosition(detailsLeft, top + 134);
        nicknameLabel.setPosition(detailsLeft, top + 148);
    }

    private void update()
    {
        ConfigManager configManager = ConfigManager.getInstance();
        var players = configManager.getPlayerList();
        TreeMap<String, UUID> playerListEntries = new TreeMap<>();

        configManager.getPlayerNameList().forEach((name, uuid) ->
        {
            if (!name.contains(query)) return;
            playerListEntries.put(name, uuid);
            players.remove(uuid);
        });
        players.forEach((uuid, data) -> playerListEntries.put(uuid.toString(), uuid));

        playerList.refresh(playerListEntries);



        ConfigJsonObj.PlayerData playerData = ConfigManager.getInstance().getPlayerData(selectedPlayerUUID);

        if (playerData == null) return;

        categoryLabel.setMessage(Component.translatable("gui.selectium-mod.players.category", ": " + playerData.serverType.name())
                .withStyle(ChatFormatting.WHITE));
        groupLabel.setMessage(Component.translatable("gui.selectium-mod.players.group", ": " + playerData.group)
                .withStyle(ChatFormatting.WHITE));
        nicknameLabel.setMessage(Component.translatable("gui.selectium-mod.players.nickname", ": " + playerData.nickname)
                .withStyle(ChatFormatting.WHITE));
    }

    private class PlayerList extends ObjectSelectionList<PlayerList.Entry>
    {
        private final Font listFont;

        private PlayerList(Minecraft minecraft, Font font)
        {
            super(minecraft, 140, 180, 0, 20);
            this.listFont = font;
        }

        public void refresh(TreeMap<String, UUID> players)
        {
            clearEntries();
            players.forEach((name, uuid) ->
            {
                Entry playerEntry = new Entry(name, uuid);
                addEntry(playerEntry);
                if (uuid.equals(selectedPlayerUUID)) setSelected(playerEntry);
            });
        }

        @Override
        public int getRowWidth() { return Math.max(0, width - 8); }

        private class Entry extends ObjectSelectionList.Entry<Entry>
        {
            private final String name;
            private final UUID uuid;

            private Entry(String name, UUID uuid)
            {
                this.name = name;
                this.uuid = uuid;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int index, int rowTop,
                                       boolean hovering, float partialTick)
            {
                ConfigJsonObj.PlayerData data = ConfigManager.getInstance().getPlayerData(uuid);
                boolean selected = uuid.equals(selectedPlayerUUID);
                ChatFormatting formatting = data == null ? null : data.getDominantColor();
                int color = formatting == null ? (selected ? 0xFFFFAA : 0xFFFFFF) : formatting.getColor();
                int availableWidth = Math.max(0, getRowWidth() - 4);
                String visibleName = listFont.plainSubstrByWidth(name, availableWidth);

                graphics.text(listFont, visibleName, getRowLeft() + 2,
                        rowTop + 5, color, false);
            }

            @Override
            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick)
            {
                selectedPlayerUUID = uuid;
                setSelected(this);
                update();
                return true;
            }

            @Override
            public Component getNarration() { return Component.literal(name); }
        }
    }
}
