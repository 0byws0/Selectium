import discord
from discord.ext import commands

from src.config import GUILD_CHANNEL_ID, LEADERBOARD_CHANNEL_ID, ALLY_CHANNEL_ID, NEUTRAL_CHANNEL_ID, TARGET_CHANNEL_ID, ORDERED_ROLES_IDS
from src.database.player_handler import Player
from src.database.database_manager import DatabaseManager

class Announcements(commands.Cog):
    NO_SUBGROUP = "Others / Otros"

    DISPLAYS = {DatabaseManager.GuildFields.GUILD: (GUILD_CHANNEL_ID, "SELECTIUM PLAYER LIST <:Selectium:1345924666526793848>"),
                DatabaseManager.GuildFields.ALLY: (ALLY_CHANNEL_ID, "ALLY LIST <:Cubecraft:1468618358982443111>"),
                DatabaseManager.GuildFields.NEUTRAL: (NEUTRAL_CHANNEL_ID, "NEUTRAL LIST 🤚🏻"),
                DatabaseManager.GuildFields.TARGET: (TARGET_CHANNEL_ID, "TARGET LIST ⚔️"),
                DatabaseManager.GuildFields.LEADERBOARD: (LEADERBOARD_CHANNEL_ID, "TARGETS ELIMINATED LEADERBOARD")}

    def __init__(self, bot):
        self.bot = bot
        self.player_list = {}

    async def append_list_player(self, guild, player_data: Player):
        if not self.player_list:
            for role_id in reversed(ORDERED_ROLES_IDS):
                try:
                    (self.player_list.setdefault(DatabaseManager.GuildFields.GUILD, {})
                     .setdefault((guild.get_role(role_id) or await guild.fetch_role(role_id)).name, {}))
                except discord.DiscordException:
                    pass

        if player_data.org == guild.name:
            player_group = DatabaseManager.GuildFields.GUILD
            player_subgroup = self.NO_SUBGROUP

            try:
                if player_data.dc_id is not None:
                    dc_member = guild.get_member(player_data.dc_id) or await guild.fetch_member(player_data.dc_id)

                    if highest_role := next((r for role_id in reversed(ORDERED_ROLES_IDS)
                                             if (r := dc_member.get_role(role_id))), None):
                        player_subgroup = highest_role.name
            except discord.DiscordException:
                pass
        else:
            player_group = DatabaseManager.GuildFields[player_data.cat.name]
            player_subgroup = player_data.org or self.NO_SUBGROUP

        if player_data.vanquishes is not None:
            leaderboard_entry = self.player_list.setdefault(DatabaseManager.GuildFields.LEADERBOARD, {}).setdefault(player_data.alias, [])

            if player_data.alias is None or not leaderboard_entry:
                leaderboard_player = [[], 0]
                leaderboard_entry.append(leaderboard_player)
            else:
                leaderboard_player = leaderboard_entry[0]

            leaderboard_player[0].append(player_data.mc_name)
            leaderboard_player[1] += player_data.vanquishes

        (self.player_list.setdefault(player_group, {})
         .setdefault(player_subgroup, {})
         .setdefault(player_data.alias, [])
         .append(player_data.mc_name))

    async def push_list_update(self, curr_datetime):
        guild_config = await self.bot.db.get_server_data()
        updates = {}

        for field, (channel_id, title) in self.DISPLAYS.items():
            subgroups = self.player_list.get(field, {})

            match field:
                case DatabaseManager.GuildFields.GUILD:
                    display_str = "# " + title + "\n" + "".join(
                        (f"## {subgroup}\n" + " ".join(
                            f"`{alias} = {' / '.join(sorted(members, key=str.lower))}`" if alias else
                            " ".join(f"`{m}`" for m in sorted(members, key=str.lower))
                            for alias, members in sorted(aliases.items(), key=lambda x: (x[0] is not None, (x[0] or "").lower()))
                        ) + "\n\n")
                        for subgroup, aliases in subgroups.items()
                    )
                case DatabaseManager.GuildFields.LEADERBOARD:
                    rows = []
                    for alias, members in subgroups.items():
                        if alias is not None:
                            names, kills = members[0]
                            name = f"{alias} = {' / '.join(sorted(names, key=str.lower))}"
                            rows.append((name, kills))
                        else:
                            for names, kills in members:
                                for name in sorted(names, key=str.lower): rows.append((name, kills))

                    display_str = f"# {curr_datetime:%B %Y} {title}" + "\n```\n" + "".join(
                        f"{f'{name}:':<25} {f'{kills} kills':>15}\n"
                        for name, kills in sorted(rows, key=lambda x: x[1], reverse=True)) + "\n```"
                case _:
                    display_str = "# " + title + "\n" + "".join(
                        (f"## {subgroup}\n" + " ".join(
                            f"`{alias} = {' / '.join(sorted(members, key=str.lower))}`" if alias else
                            " ".join(f"`{m}`" for m in sorted(members, key=str.lower))
                            for alias, members in sorted(aliases.items(), key=lambda x: (x[0] is not None, (x[0] or "").lower()))
                        ) + "\n\n")
                        for subgroup, aliases in sorted(subgroups.items(), key=lambda x: (x[0] == self.NO_SUBGROUP, (x[0] or "").lower()))
                    )

            try:
                channel = self.bot.get_channel(channel_id) or await self.bot.fetch_channel(channel_id)
                
                if msg_id := getattr(guild_config, field.value):
                    dc_msg = channel.get_partial_message(msg_id)

                    if (field is DatabaseManager.GuildFields.LEADERBOARD and
                            dc_msg.created_at.strftime("%Y-%m") != curr_datetime.strftime("%Y-%m")):
                        for category in Player.Category:
                            await self.bot.db.update_player(DatabaseManager.PlayerFields.CATEGORY, category,
                                                            {DatabaseManager.PlayerFields.KILLS: None})
                        updates[field] = None
                    else:
                        await dc_msg.edit(content=display_str)

                    continue
            except discord.NotFound:
                pass
            except discord.HTTPException:
                continue

            try:
                updates[field] = (await channel.send(display_str)).id
            except discord.DiscordException:
                pass

        self.player_list.clear()
        if updates: await self.bot.db.update_server_data(updates)

async def setup(bot):
    await bot.add_cog(Announcements(bot))