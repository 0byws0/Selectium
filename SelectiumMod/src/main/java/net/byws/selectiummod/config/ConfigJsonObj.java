package net.byws.selectiummod.config;

import com.google.gson.annotations.SerializedName;
import net.minecraft.ChatFormatting;

import java.util.HashMap;
import java.util.UUID;

public class ConfigJsonObj
{
    public enum Category
    {
        ALLY(ChatFormatting.GREEN, ChatFormatting.DARK_GREEN),
        NEUTRAL(ChatFormatting.YELLOW, ChatFormatting.GOLD),
        TARGET(ChatFormatting.RED, ChatFormatting.DARK_RED);

        public final ChatFormatting PERSONAL_COLOR_FORMAT, SHARED_COLOR_FORMAT;

        Category(ChatFormatting personalColorFormatting, ChatFormatting sharedColorFormatting)
        {
            this.PERSONAL_COLOR_FORMAT = personalColorFormatting;
            this.SHARED_COLOR_FORMAT = sharedColorFormatting;
        }
    }

    public static class PlayerData
    {
        @SerializedName(value = "personalCategory", alternate = {"clientType", "type"})
        public Category personalCategory;
        @SerializedName(value = "sharedCategory", alternate = {"serverType"})
        public Category sharedCategory;
        public String personalGroup;
        @SerializedName(value = "sharedGroup", alternate = {"group"})
        public String sharedGroup;
        public String personalNickname;
        @SerializedName(value = "sharedNickname", alternate = {"nickname"})
        public String sharedNickname;

        public PlayerData(PlayerData playerData)
        {
            this(playerData.personalCategory, playerData.sharedCategory,
                    playerData.personalGroup, playerData.sharedGroup,
                    playerData.personalNickname, playerData.sharedNickname);
        }

        public PlayerData(Category personalCategory, Category sharedCategory,
                          String personalGroup, String sharedGroup,
                          String personalNickname, String sharedNickname)
        {
            this.personalCategory = personalCategory;
            this.sharedCategory = sharedCategory;
            this.personalGroup = personalGroup;
            this.sharedGroup = sharedGroup;
            this.personalNickname = personalNickname;
            this.sharedNickname = sharedNickname;
        }

        public ChatFormatting getDominantColor()
        {
            if (personalCategory != null && personalCategory != sharedCategory) return personalCategory.PERSONAL_COLOR_FORMAT;
            if (sharedCategory != null) return sharedCategory.SHARED_COLOR_FORMAT;
            return ChatFormatting.WHITE;
        }

        public String getDominantGroup() { return (!personalGroup.isEmpty()) ? personalGroup : sharedGroup; }

        public String getDominantNickname() { return (!personalNickname.isEmpty()) ? personalNickname : sharedNickname; }
    }
    
    public HashMap<UUID, String> tokens = new HashMap<>();
    public HashMap<UUID, PlayerData> playerList = new HashMap<>();
    public HashMap<String, UUID> playerNameList = new HashMap<>();
    @SerializedName(value = "personalKills", alternate = {"clientKills"})
    public int personalKills = 0;
    @SerializedName(value = "sharedKills", alternate = {"serverKills"})
    public int sharedKills = 0;
    public boolean enableInfo = true;
    @SerializedName(value = "enableGroup", alternate = {"enableGroupInfo"})
    public boolean enableGroup = true;
    @SerializedName(value = "enableNickname", alternate = {"enableNicknameInfo"})
    public boolean enableNickname = true;
    public boolean enableAutoNickname = true;
    public int hitboxWidth = 1;
    public boolean enableDynamicHitbox = true;
    public boolean enableChat = true;

    public void migrateData()
    {
        for (PlayerData playerData : playerList.values())
        {
            if (playerData.personalCategory == null && playerData.sharedCategory == null)
            {
                playerData.personalCategory = Category.ALLY;
            }

            if (playerData.personalGroup == null) playerData.personalGroup = "";
            if (playerData.sharedGroup == null) playerData.sharedGroup = "";

            if (playerData.personalNickname == null) playerData.personalNickname = "";
            if (playerData.sharedNickname == null) playerData.sharedNickname = "";
        }
    }
}
