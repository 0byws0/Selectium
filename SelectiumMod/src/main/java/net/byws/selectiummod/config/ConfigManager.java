package net.byws.selectiummod.config;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import com.google.gson.Gson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.UUID;

public class ConfigManager
{
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("config-selectium-mod.json");

    private static ConfigManager instance;
    private final Logger logger;
    private final Gson gson;
    
    private ConfigJsonObj config;
    private boolean requiresSave;
    private final HashMap<String, UUID> onlinePlayers = new HashMap<>();
    private int pendingSharedKills;

    private ConfigManager(Logger modLogger, Gson gson)
    {
        this.logger = modLogger;
        this.gson = gson;
        this.config = new ConfigJsonObj();
        this.requiresSave = false;
        this.pendingSharedKills = 0;
    }

    public static void init(final Logger modLogger, final Gson gson)
    {
        if (instance != null) return;
        instance = new ConfigManager(modLogger, gson);
        instance.load();
    }

    public static ConfigManager getInstance()
    {
        if (instance == null) throw new IllegalStateException("ConfigManager not initialized");
        return instance;
    }

    private void load()
    {
        if (!Files.exists(CONFIG_PATH)) save();

        try
        {
            ConfigJsonObj loaded = gson.fromJson(Files.readString(CONFIG_PATH), ConfigJsonObj.class);
            if (loaded != null) config = loaded;

            config.migrateData();
        }
        catch (IOException e)
        {
            logger.error("Failed to load config: {}", e.getMessage());
        }
    }

    private void save()
    {
        try
        {
            Files.writeString(CONFIG_PATH, gson.toJson(config));
        }
        catch (IOException e)
        {
            logger.error("Failed to save config: {}", e.getMessage());
        }
    }

    public void flush()
    {
        if (requiresSave) save();
        requiresSave = false;
    }

    public HashMap<String, UUID> getOnlinePlayers() { return new HashMap<>(onlinePlayers); }

    public HashMap<UUID, ConfigJsonObj.PlayerData> getPlayerList()
    {
        HashMap<UUID, ConfigJsonObj.PlayerData> copy = new HashMap<>();
        config.playerList.forEach((uuid, playerData) -> copy.put(uuid, new ConfigJsonObj.PlayerData(playerData)));
        return copy;
    }

    public HashMap<String, UUID> getPlayerNameList() { return new HashMap<>(config.playerNameList); }

    public ConfigJsonObj.PlayerData getPlayerData(String playerName) { return getPlayerData(config.playerNameList.get(playerName)); }

    public ConfigJsonObj.PlayerData getPlayerData(UUID playerUUID)
    {
        ConfigJsonObj.PlayerData playerData = config.playerList.get(playerUUID);
        return (playerData == null) ? null : new ConfigJsonObj.PlayerData(playerData);
    }

    public int getKills(boolean personal) { return (personal) ? config.personalKills : config.sharedKills; }

    public boolean getEnableInfo() { return config.enableInfo; }

    public boolean getEnableGroup() { return config.enableGroup; }

    public boolean getEnableNickname() { return config.enableNickname; }

    public boolean getEnableAutoNickname() { return config.enableAutoNickname; }

    public int getHitboxWidth() { return config.hitboxWidth; }

    public boolean getEnableDynamicHitbox() { return config.enableDynamicHitbox; }

    public boolean getEnableChat() { return config.enableChat; }

    public String getToken() { return config.tokens.get(Minecraft.getInstance().getUser().getProfileId()); }

    public void updatePlayerData()
    {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;

        onlinePlayers.clear();

        for (var playerInfo : connection.getOnlinePlayers())
        {
            UUID playerUUID = playerInfo.getProfile().id();
            String playerName = playerInfo.getProfile().name();
            onlinePlayers.put(playerName, playerUUID);
            ConfigJsonObj.PlayerData player = config.playerList.get(playerUUID);

            if (player == null)
            {
                player = config.playerList.get(config.playerNameList.get(playerName));
            }
            else if (!playerUUID.equals(config.playerNameList.get(playerName)))
            {
                config.playerNameList.values().remove(playerUUID);
                config.playerNameList.put(playerName, playerUUID);
                requiresSave = true;
            }

            if (config.enableAutoNickname && player != null && player.personalNickname.isEmpty() && player.sharedNickname.isEmpty())
            {
                player.personalNickname = playerName;
                requiresSave = true;
            }
        }

        flush();
    }

    public boolean addListPlayer(UUID playerUUID, boolean personal, ConfigJsonObj.Category type, String group, String nickname)
    {
        if (type == null) type = ConfigJsonObj.Category.ALLY;
        if (group == null) group = "";
        if (nickname == null) nickname = "";

        if (playerUUID != null && config.playerList.putIfAbsent(playerUUID, new ConfigJsonObj.PlayerData(
                (personal) ? type : null, (personal) ? null : type, 
                (personal) ? group : "", (personal) ? "" : group, 
                (personal) ? nickname : "", (personal) ? "" : nickname)) == null)
        {
            requiresSave = true;
            return true;
        }

        return false;
    }

    public boolean editListPlayer(UUID playerUUID, boolean personal, ConfigJsonObj.Category type, String group, String nickname)
    {
        ConfigJsonObj.PlayerData player = config.playerList.get(playerUUID);
        if (player == null) return false;

        if (type != null)
        {
            if (personal) player.personalCategory = type;
            else player.sharedCategory = type;
        }
        if (group != null)
        {
            if (personal) player.personalGroup = group;
            else player.sharedGroup = group;
        }
        if (nickname != null)
        {
            if (personal) player.personalNickname = nickname;
            else player.sharedNickname = nickname;
        }
        requiresSave = true;

        return true;
    }

    public boolean removeListPlayer(UUID playerUUID, boolean personal)
    {
        ConfigJsonObj.PlayerData player = config.playerList.get(playerUUID);
        if (player == null) return false;

        if (personal)
        {
            player.personalCategory = null;
            player.personalGroup = "";
            player.personalNickname = "";
        }
        else
        {
            player.sharedCategory = null;
            player.sharedGroup = "";
            player.sharedNickname = "";
        }

        if (player.personalCategory == null && player.sharedCategory == null)
        {
            config.playerList.remove(playerUUID);
            config.playerNameList.values().remove(playerUUID);
        }
        requiresSave = true;

        return true;
    }

    public void addKills(int kills, boolean personal)
    {
        if (personal)
        {
            config.personalKills += kills;
            requiresSave = true;
        }
        else
        {
            pendingSharedKills += kills;
        }
    }

    public int takePendingKills()
    {
        int kills = pendingSharedKills;
        pendingSharedKills = 0;

        config.sharedKills += kills;
        requiresSave = true;

        return kills;
    }

    public void setEnableInfo(boolean enable)
    {
        config.enableInfo = enable;
        requiresSave = true;
    }

    public void setEnableGroup(boolean enable)
    {
        config.enableGroup = enable;
        requiresSave = true;
    }

    public void setEnableNickname(boolean enable)
    {
        config.enableNickname = enable;
        requiresSave = true;
    }

    public void setEnableAutoNickname(boolean enable)
    {
        config.enableAutoNickname = enable;
        requiresSave = true;
    }

    public void setHitboxWidth(int width)
    {
        config.hitboxWidth = width;
        requiresSave = true;
    }

    public void setEnableDynamicHitbox(boolean enable)
    {
        config.enableDynamicHitbox = enable;
        requiresSave = true;
    }

    public void setEnableChat(boolean enable)
    {
        config.enableChat = enable;
        requiresSave = true;
    }

    public void setToken(String token)
    {
        config.tokens.put(Minecraft.getInstance().getUser().getProfileId(), token);
        requiresSave = true;
    }
}
