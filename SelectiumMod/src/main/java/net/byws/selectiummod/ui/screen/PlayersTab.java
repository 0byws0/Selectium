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
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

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
        this.playerList = new PlayerList(Minecraft.getInstance(), font);
        this.searchBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.translatable("gui.selectium-mod.players.search").withStyle(ChatFormatting.GRAY));
        this.searchBox.setResponder(value ->
        {
            query = value.toLowerCase(Locale.ROOT);
            playerList.refresh();
        });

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
                    savePlayer();
                    playerList.refresh();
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
        });

        this.personalLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.personal")
                .withStyle(ChatFormatting.GRAY), font);
        for (ConfigJsonObj.Category cat : ConfigJsonObj.Category.values())
        {
            categoryButtons.put(cat, Button.builder(Component.literal(cat.name()).withStyle(cat.PERSONAL_COLOR_FORMAT), b ->
            {
                selectedPlayerEntry.data.personalCategory = cat;
                savePlayer();
                updateDisplay();
            }).build());
        }
        this.groupBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.group", ""));
        this.groupBox.setMaxLength(64);
        this.groupBox.setHint(Component.translatable("gui.selectium-mod.players.group", "").withStyle(ChatFormatting.GRAY));
        this.groupBox.setResponder(value ->
        {
            if (selectedPlayerEntry.data.personalGroup == null && value.isEmpty()) return;
            selectedPlayerEntry.data.personalGroup = value;
            savePlayer();
            updateDisplay();
        });
        this.nicknameBox = new EditBox(font, 0, 0, Component.translatable("gui.selectium-mod.players.nickname", ""));
        this.nicknameBox.setMaxLength(64);
        this.nicknameBox.setHint(Component.translatable("gui.selectium-mod.players.nickname", "").withStyle(ChatFormatting.GRAY));
        this.nicknameBox.setResponder(value ->
        {
            if (selectedPlayerEntry.data.personalNickname == null && value.isEmpty()) return;
            selectedPlayerEntry.data.personalNickname = value;
            savePlayer();
            updateDisplay();
        });

        this.sharedLabel = new StringWidget(Component.translatable("gui.selectium-mod.players.shared")
                .withStyle(ChatFormatting.GRAY), font);
        this.categoryLabel = new StringWidget(Component.empty(), font);
        this.groupLabel = new StringWidget(Component.empty(), font);
        this.nicknameLabel = new StringWidget(Component.empty(), font);

        //this.removeButton = Button.builder(text("remove_personal"), button -> this.setCategory(null)).build();
        playerList.refresh();
        updateDisplay();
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

        int listWidth = Math.clamp((int)(contentWidth / 2.5), 80, 170);
        int listHeight = Math.max(0, area.height() - 34);
        int entryDetailsLeft = left + listWidth + 12;
        int entryDetailsWidth = Math.max(0, contentWidth - listWidth - 12);
        int categoryWidth = Math.max(0, (entryDetailsWidth - 4 * (categoryButtons.size() - 1)) / categoryButtons.size());
        int labelWidth = Math.max(1, entryDetailsWidth - 10);

        searchBox.setSize(listWidth, 18);
        searchBox.setPosition(left, top);
        playerList.updateSizeAndPosition(listWidth, listHeight, left, top + 22);

        playerNameLabel.setMaxWidth(labelWidth, StringWidget.TextOverflow.SCROLLING);
        playerNameLabel.setPosition(entryDetailsLeft + 10, top);
        playerUUIDLabel.setMaxWidth(labelWidth, StringWidget.TextOverflow.SCROLLING);
        playerUUIDLabel.setPosition(entryDetailsLeft + 10, top + 12);
        uuidBox.setSize(entryDetailsWidth, 18);
        uuidBox.setPosition(entryDetailsLeft, top + 2);

        personalLabel.setMaxWidth(labelWidth);
        personalLabel.setPosition(entryDetailsLeft, top + 26);
        categoryButtons.forEach((cat, b) ->
        {
            b.setSize(categoryWidth, 18);
            b.setPosition(entryDetailsLeft + cat.ordinal() * (categoryWidth + 4), top + 38);
        });
        groupBox.setSize(labelWidth, 18);
        groupBox.setPosition(entryDetailsLeft, top + 60);
        nicknameBox.setSize(labelWidth, 18);
        nicknameBox.setPosition(entryDetailsLeft, top + 82);

        sharedLabel.setMaxWidth(labelWidth);
        sharedLabel.setPosition(entryDetailsLeft, top + 106);
        categoryLabel.setMaxWidth(labelWidth, StringWidget.TextOverflow.SCROLLING);
        categoryLabel.setPosition(entryDetailsLeft + 10, top + 120);
        groupLabel.setMaxWidth(labelWidth, StringWidget.TextOverflow.SCROLLING);
        groupLabel.setPosition(entryDetailsLeft + 10, top + 134);
        nicknameLabel.setMaxWidth(labelWidth, StringWidget.TextOverflow.SCROLLING);
        nicknameLabel.setPosition(entryDetailsLeft + 10, top + 148);
    }

    private void updateDisplay()
    {
        selectedPlayerEntry.updateLabel();
        playerList.setSelected(selectedPlayerEntry);

        playerNameLabel.visible = (selectedPlayerEntry.uuid != null);
        playerUUIDLabel.visible = (selectedPlayerEntry.uuid != null);
        uuidBox.visible = (selectedPlayerEntry.uuid == null);
        playerNameLabel.setMessage(Component.translatable("gui.selectium-mod.players.username", selectedPlayerEntry.name)
                .withStyle(ChatFormatting.WHITE));
        playerUUIDLabel.setMessage(Component.translatable("gui.selectium-mod.players.uuid", (selectedPlayerEntry.uuid == null) ?
                        "" : selectedPlayerEntry.uuid).withStyle(ChatFormatting.WHITE));

        categoryButtons.forEach((cat, b) -> { b.active = (cat != selectedPlayerEntry.data.personalCategory); });

        if (!groupBox.getValue().equals(selectedPlayerEntry.data.personalGroup)) 
        {
            groupBox.setValue((selectedPlayerEntry.data.personalGroup == null) ? "" : selectedPlayerEntry.data.personalGroup);
        }
        if (!nicknameBox.getValue().equals(selectedPlayerEntry.data.personalNickname)) 
        {
            nicknameBox.setValue((selectedPlayerEntry.data.personalNickname == null) ? "" : selectedPlayerEntry.data.personalNickname);
        }

        categoryLabel.setMessage(Component.translatable("gui.selectium-mod.players.category", (selectedPlayerEntry.data.sharedCategory == null) ?
                        Component.literal( "").withStyle(ChatFormatting.WHITE) :
                        Component.literal(selectedPlayerEntry.data.sharedCategory.name()).withStyle(selectedPlayerEntry.data.sharedCategory.SHARED_COLOR_FORMAT))
                .withStyle(ChatFormatting.WHITE));
        groupLabel.setMessage(Component.translatable("gui.selectium-mod.players.group",
                (selectedPlayerEntry.data.sharedGroup == null) ? "" : selectedPlayerEntry.data.sharedGroup).withStyle(ChatFormatting.WHITE));
        nicknameLabel.setMessage(Component.translatable("gui.selectium-mod.players.nickname",
                (selectedPlayerEntry.data.sharedNickname == null) ? "" : selectedPlayerEntry.data.sharedNickname).withStyle(ChatFormatting.WHITE));
    }

    private void savePlayer()
    {
        ConfigManager configManager = ConfigManager.getInstance();

        if (selectedPlayerEntry.uuid != null && !configManager.editListPlayer(selectedPlayerEntry.uuid, true,
                selectedPlayerEntry.data.personalCategory, selectedPlayerEntry.data.personalGroup, selectedPlayerEntry.data.personalNickname))
        {
            if (selectedPlayerEntry.data.personalCategory == null) selectedPlayerEntry.data.personalCategory = ConfigJsonObj.Category.ALLY;
            if (selectedPlayerEntry.data.personalGroup == null) selectedPlayerEntry.data.personalGroup = "";
            if (selectedPlayerEntry.data.personalNickname == null) selectedPlayerEntry.data.personalNickname = "";

            configManager.addListPlayer(selectedPlayerEntry.uuid, true,
                    selectedPlayerEntry.data.personalCategory, selectedPlayerEntry.data.personalGroup, selectedPlayerEntry.data.personalNickname);
        }
    }

    private void deletePlayer()
    {
        if (selectedPlayerEntry.uuid == null || selectedPlayerEntry.data.personalCategory == null) return;

        Minecraft minecraft = Minecraft.getInstance();
        Screen parent = minecraft.screen;

        minecraft.setScreen(new ConfirmScreen(confirmed ->
        {
            if (confirmed)
            {
                ConfigManager.getInstance().removeListPlayer(selectedPlayerEntry.uuid, true);
                selectedPlayerEntry = null;
                playerList.refresh();
            }
            minecraft.setScreen(parent);
        },
                Component.translatable("gui.selectium-mod.players.removeTitle").withStyle(ChatFormatting.BOLD),
                Component.translatable("gui.selectium-mod.players.removeDescription", selectedPlayerEntry.label.getMessage().getString()),
                Component.translatable("gui.selectium-mod.players.remove"),
                Component.translatable("gui.cancel")
        ));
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
            if (selectedPlayerEntry == null || selectedPlayerEntry.uuid == null)
            {
                selectedPlayerEntry = newPlayerEntry;
                updateDisplay();
            }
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
                        if (selectedPlayerEntry != null && uuid.equals(selectedPlayerEntry.uuid))
                        {
                            selectedPlayerEntry = playerEntry;
                            updateDisplay();
                        }
                    });

            refreshScrollAmount();
        }

        @Override
        public boolean keyPressed(KeyEvent event)
        {
            if (event.key() == GLFW.GLFW_KEY_DELETE || event.key() == GLFW.GLFW_KEY_BACKSPACE && getSelected() != null)
            {
                deletePlayer();
                return true;
            }

            return super.keyPressed(event);
        }

        @Override
        protected boolean entriesCanBeSelected() { return true; }

        @Override
        public int getRowWidth() { return Math.max(0, width - 30); }

        private class PlayerEntry extends ContainerObjectSelectionList.Entry<PlayerEntry>
        {
            private final StringWidget label;
            public final String name;
            public UUID uuid;
            public final ConfigJsonObj.PlayerData data;

            private PlayerEntry()
            {
                this("", null, null);
            }

            private PlayerEntry(String name, UUID uuid, ConfigJsonObj.PlayerData playerData)
            {
                this.label = new StringWidget(Component.empty(), font);
                this.name = name;
                this.uuid = uuid;
                this.data = (playerData != null) ? playerData :
                        new ConfigJsonObj.PlayerData(null, null, null, null, null, null);
                updateLabel();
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
                if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
                selectedPlayerEntry = this;
                updateDisplay();
                return true;
            }

            public void updateLabel()
            {
                this.label.setMessage((uuid == null) ? Component.translatable("gui.selectium-mod.players.addNew").withStyle(ChatFormatting.GRAY) :
                        Component.literal(name.isEmpty() ? uuid.toString() : name).withStyle(data.getDominantColor()));
            }

            @Override
            public List<? extends GuiEventListener> children() { return Collections.singletonList(label); }

            @Override
            public List<? extends NarratableEntry> narratables() { return Collections.singletonList(label); }
        }
    }
}
