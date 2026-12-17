package net.byws.selectiummod.ui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.narration.NarratableEntry;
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
    private final StringWidget personalLabel, sharedLabel;
    private final StringWidget playerNameLabel, playerUUIDLabel;
    private final EnumMap<ConfigJsonObj.Category, Button> categoryButtons = new EnumMap<>(ConfigJsonObj.Category.class);
    private final EditBox uuidBox, groupBox, nicknameBox;
    private final StringWidget categoryLabel, groupLabel, nicknameLabel;
    //private final Button removeButton;

    private String query;
    private PlayerList.PlayerEntry selectedPlayerEntry;

    public PlayersTab(Font font)
    {
        this.selectedPlayerEntry = null;
        this.query = "";
        this.searchBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.translatable("gui.selectium-mod.players.search").withStyle(ChatFormatting.GRAY));
        this.searchBox.setResponder(value ->
        {
            query = value.toLowerCase(Locale.ROOT);
            updateState();
        });
        this.playerList = new PlayerList(Minecraft.getInstance(), font);

        this.playerNameLabel = new StringWidget(Component.empty(), font);
        this.playerUUIDLabel = new StringWidget(Component.empty(), font);
        this.uuidBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.uuid", ""));
        this.uuidBox.setMaxLength(64);
        this.uuidBox.setHint(Component.translatable("gui.selectium-mod.players.uuid", "").withStyle(ChatFormatting.GRAY));
        this.uuidBox.setResponder(value ->
        {
            if (value.length() == 36)
            {
                try
                {
                    selectedPlayerEntry.uuid = UUID.fromString(value);
                }
                catch (IllegalArgumentException e)
                {
                    selectedPlayerEntry.uuid = null;
                }
            }
            else
            {
                selectedPlayerEntry.uuid = null;
            }
            updateState();
        });

        this.personalLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.personal")
                .withStyle(ChatFormatting.GRAY), font);
        for (ConfigJsonObj.Category cat : ConfigJsonObj.Category.values())
        {
            categoryButtons.put(cat, Button.builder(Component.literal(cat.name()).withStyle(cat.CLIENT_COLOR_FORMAT), b ->
            {
                selectedPlayerEntry.data.clientType = cat;
                updateState();
            }).build());
        }
        this.groupBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.group", ""));
        this.groupBox.setMaxLength(64);
        this.groupBox.setHint(Component.translatable("gui.selectium-mod.players.group", "").withStyle(ChatFormatting.GRAY));
        this.groupBox.setResponder(value ->
        {
            selectedPlayerEntry.data.group = value;
            updateState();
        });
        this.nicknameBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.nickname", ""));
        this.nicknameBox.setMaxLength(64);
        this.nicknameBox.setHint(Component.translatable("gui.selectium-mod.players.nickname", "").withStyle(ChatFormatting.GRAY));
        this.nicknameBox.setResponder(value ->
        {
            selectedPlayerEntry.data.nickname = value;
            updateState();
        });

        this.sharedLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.shared")
                .withStyle(ChatFormatting.GRAY), font);
        this.categoryLabel = new StringWidget(Component.empty(), font);
        this.groupLabel = new StringWidget(Component.empty(), font);
        this.nicknameLabel = new StringWidget(Component.empty(), font);

        //this.removeButton = Button.builder(text("remove_personal"), button -> this.setCategory(null)).build();
        updateState();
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
        childrenConsumer.accept(uuidBox);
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
        int contentWidth = Math.clamp(area.width() - 40, 0, 640);
        int left = area.left() + (area.width() - contentWidth) / 2;
        int top = area.top();

        int rosterWidth = Math.clamp((int)(contentWidth / 2.5), 80, 170); //(contentWidth - 20) * 36 / 100
        int detailsLeft = left + rosterWidth + 12;
        int detailsWidth = Math.max(0, contentWidth - rosterWidth - 12);
        int listHeight = Math.max(0, area.height() - 34);

        searchBox.setSize(rosterWidth, 18);
        searchBox.setPosition(left, top);
        playerList.updateSizeAndPosition(rosterWidth, listHeight, left, top + 22);

        playerNameLabel.setMaxWidth(detailsWidth, StringWidget.TextOverflow.SCROLLING);
        playerNameLabel.setPosition(detailsLeft + 10, top);
        playerUUIDLabel.setMaxWidth(detailsWidth + 10, StringWidget.TextOverflow.SCROLLING);
        playerUUIDLabel.setPosition(detailsLeft + 10, top + 12);
        uuidBox.setSize(detailsWidth, 18);
        uuidBox.setPosition(detailsLeft, top + 2);

        int categoryWidth = Math.max(0, (detailsWidth - 4 * (categoryButtons.size() - 1)) / categoryButtons.size());

        personalLabel.setMaxWidth(detailsWidth);
        personalLabel.setPosition(detailsLeft, top + 26);
        categoryButtons.forEach((cat, b) ->
        {
            b.setSize(categoryWidth, 18);
            b.setPosition(detailsLeft + cat.ordinal() * (categoryWidth + 4), top + 38);
        });
        groupBox.setSize(detailsWidth, 18);
        groupBox.setPosition(detailsLeft, top + 60);
        nicknameBox.setSize(detailsWidth, 18);
        nicknameBox.setPosition(detailsLeft, top + 82);

        sharedLabel.setMaxWidth(detailsWidth);
        sharedLabel.setPosition(detailsLeft, top + 106);
        categoryLabel.setPosition(detailsLeft + 10, top + 120);
        groupLabel.setPosition(detailsLeft + 10, top + 134);
        nicknameLabel.setPosition(detailsLeft + 10, top + 148);
    }

    private void updateState()
    {
        ConfigManager configManager = ConfigManager.getInstance();

        if (selectedPlayerEntry != null && selectedPlayerEntry.uuid != null)
        {
            playerNameLabel.visible = true;
            playerUUIDLabel.visible = true;
            uuidBox.visible = false;

            if (!configManager.editListPlayer(selectedPlayerEntry.uuid, true,
                    selectedPlayerEntry.data.clientType, selectedPlayerEntry.data.group, selectedPlayerEntry.data.nickname) &&
                    selectedPlayerEntry.data.clientType != null)
            {
                configManager.addListPlayer(selectedPlayerEntry.uuid, true,
                        selectedPlayerEntry.data.clientType, selectedPlayerEntry.data.group, selectedPlayerEntry.data.nickname);
            }
        }
        else
        {
            playerNameLabel.visible = false;
            playerUUIDLabel.visible = false;
            uuidBox.visible = true;
        }

        playerList.refresh();

        playerNameLabel.setMessage(Component.translatable("gui.selectium-mod.players.username", selectedPlayerEntry.name)
                .withStyle(ChatFormatting.WHITE));
        playerUUIDLabel.setMessage(Component.translatable("gui.selectium-mod.players.uuid", (selectedPlayerEntry.uuid == null) ?
                        "" : selectedPlayerEntry.uuid)
                .withStyle(ChatFormatting.WHITE));

        categoryButtons.forEach((cat, b) -> { b.active = (cat != selectedPlayerEntry.data.clientType); });

        if (!groupBox.getValue().equals(selectedPlayerEntry.data.group)) groupBox.setValue(selectedPlayerEntry.data.group);
        if (!nicknameBox.getValue().equals(selectedPlayerEntry.data.nickname)) nicknameBox.setValue(selectedPlayerEntry.data.nickname);

        categoryLabel.setMessage(Component.translatable("gui.selectium-mod.players.category", (selectedPlayerEntry.data.serverType == null) ?
                        Component.literal( "").withStyle(ChatFormatting.WHITE) :
                        Component.literal(selectedPlayerEntry.data.serverType.name()).withStyle(selectedPlayerEntry.data.serverType.SERVER_COLOR_FORMAT))
                .withStyle(ChatFormatting.WHITE));
        groupLabel.setMessage(Component.translatable("gui.selectium-mod.players.group", selectedPlayerEntry.data.group)
                .withStyle(ChatFormatting.WHITE));
        nicknameLabel.setMessage(Component.translatable("gui.selectium-mod.players.nickname", selectedPlayerEntry.data.nickname)
                .withStyle(ChatFormatting.WHITE));
    }

    private class PlayerList extends ContainerObjectSelectionList<PlayerList.PlayerEntry>
    {
        private final Font font;

        private PlayerList(Minecraft minecraft, Font font)
        {
            super(minecraft, 140, 180, 0, 20);
            this.font = font;
        }

        private void refresh()
        {
            ConfigManager configManager = ConfigManager.getInstance();

            clearEntries();

            PlayerEntry newPlayerEntry = new PlayerEntry();
            if (selectedPlayerEntry == null) selectedPlayerEntry = newPlayerEntry;
            if (selectedPlayerEntry.uuid == null) setSelected(newPlayerEntry);
            addEntry(newPlayerEntry);

            var players = configManager.getPlayerList();
            HashMap<UUID, String> names = new HashMap<>();

            players.keySet().forEach(uuid -> names.put(uuid, ""));
            configManager.getPlayerNameList().forEach((name, uuid) -> names.put(uuid, name));
            configManager.getOnlinePlayers().forEach((name, uuid) -> names.put(uuid, name));

            names.entrySet().stream()
                    .filter(entry -> entry.getValue().toLowerCase(Locale.ROOT).contains(query))
                    .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                    .forEachOrdered(entry ->
                    {
                        UUID uuid = entry.getKey();
                        PlayerEntry playerEntry = new PlayerEntry(entry.getValue(), uuid, players.get(uuid));

                        addEntry(playerEntry);
                        if (selectedPlayerEntry != null && uuid.equals(selectedPlayerEntry.uuid)) setSelected(playerEntry);
                    });

            refreshScrollAmount();
        }

        @Override
        public int getRowWidth() { return Math.max(0, width - 30); }

        @Override
        protected boolean entriesCanBeSelected() { return true; }

        private class PlayerEntry extends ContainerObjectSelectionList.Entry<PlayerEntry>
        {
            private final StringWidget label;
            public final String name;
            public UUID uuid;
            public final ConfigJsonObj.PlayerData data;

            private PlayerEntry()
            {
                this.label = new StringWidget(Component.translatable("gui.selectium-mod.players.addNew").withStyle(ChatFormatting.GRAY), font);
                this.name = "";
                this.uuid = null;
                this.data = new ConfigJsonObj.PlayerData(null, null, "", "");
            }

            private PlayerEntry(String name, UUID uuid, ConfigJsonObj.PlayerData playerData)
            {
                this.label = new StringWidget(Component.literal(name.isEmpty() ? uuid.toString() : name)
                        .withStyle((playerData == null) ? ChatFormatting.WHITE : playerData.getDominantColor()), font);
                this.name = name;
                this.uuid = uuid;
                this.data = (playerData == null) ? new ConfigJsonObj.PlayerData(null, null, "", "") : playerData;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering, float partialTick)
            {
                label.setMaxWidth(getContentWidth());
                label.setPosition(getContentX(), getContentYMiddle() - 5);
                label.extractRenderState(graphics, mouseX, mouseY, partialTick);
            }

            @Override
            public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick)
            {
                selectedPlayerEntry = this;
                setSelected(this);
                updateState();
                return true;
            }

            @Override
            public List<? extends GuiEventListener> children() { return List.of(label); }

            @Override
            public List<? extends NarratableEntry> narratables() { return List.of(label); }
        }
    }
}
