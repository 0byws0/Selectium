import discord
from discord.ext import commands

from src.config import GUILD_CHANNEL_IDS, LEADERBOARD_CHANNEL_IDS, ALLY_CHANNEL_IDS, NEUTRAL_CHANNEL_IDS, TARGET_CHANNEL_IDS, ORDERED_ROLES_IDS
from src.database.player_model import Player
from src.database.display_model import Display
from src.database.database_manager import DatabaseManager

class Announcements(commands.Cog):
    NO_SUBGROUP = "Others / Otros"

    DISPLAYS = {Display.Type.GUILD: (GUILD_CHANNEL_IDS, "SELECTIUM PLAYER LIST <:Selectium:1345924666526793848>"),
                Display.Type.ALLY: (ALLY_CHANNEL_IDS, "ALLY LIST <:Cubecraft:1468618358982443111>"),
                Display.Type.NEUTRAL: (NEUTRAL_CHANNEL_IDS, "NEUTRAL LIST 🤚🏻"),
                Display.Type.TARGET: (TARGET_CHANNEL_IDS, "TARGET LIST ⚔️"),
                Display.Type.LEADERBOARD: (LEADERBOARD_CHANNEL_IDS, "TARGET ELIMINATIONS LEADERBOARD")}

    def __init__(self, bot):
        self.bot = bot
        self.player_list = {}

    async def append_list_player(self, guild, player_data: Player):
        if not self.player_list:
            for role_id in reversed(ORDERED_ROLES_IDS):
                try:
                    (self.player_list.setdefault(Display.Type.GUILD, {})
                     .setdefault((guild.get_role(role_id) or await guild.fetch_role(role_id)).name, {}))
                except discord.DiscordException:
                    pass

        if player_data.org == guild.name:
            player_group = Display.Type.GUILD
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
            player_group = Display.Type[player_data.cat.name]
            player_subgroup = player_data.org or self.NO_SUBGROUP

        if player_data.vanquishes is not None:
            leaderboard_entry = self.player_list.setdefault(Display.Type.LEADERBOARD, {}).setdefault(player_data.alias, [])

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
        for field, (channel_ids, title) in self.DISPLAYS.items():
            subgroups = self.player_list.get(field, {})

            match field:
                case Display.Type.GUILD:
                    display_str = "# " + title + "\n" + "".join(
                        (f"## {subgroup}\n" + " ".join(
                            f"`{alias} = {' / '.join(sorted(members, key=str.lower))}`" if alias else
                            " ".join(f"`{m}`" for m in sorted(members, key=str.lower))
                            for alias, members in sorted(aliases.items(), key=lambda x: (x[0] is not None, (x[0] or "").lower()))
                        ) + "\n\n")
                        for subgroup, aliases in subgroups.items()
                    )
                case Display.Type.LEADERBOARD:
                    rows = []
                    for alias, members in subgroups.items():
                        if alias is not None:
                            names, kills = members[0]
                            name = f"{alias} = {' / '.join(sorted(names, key=str.lower))}"
                            rows.append((name, kills))
                        else:
                            for names, kills in members:
                                for name in sorted(names, key=str.lower): rows.append((name, kills))

                    display_str = f"# {curr_datetime.strftime('%B %Y').upper()} {title}" + "\n```\n" + "".join(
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

            for channel_id in channel_ids:
                display_data = await self.bot.db.get_display_data(field, channel_id)

                try:
                    channel = self.bot.get_channel(channel_id) or await self.bot.fetch_channel(channel_id)

                    if display_data and (msg_id := display_data.msg_id):
                        dc_msg = channel.get_partial_message(msg_id)

                        if field is Display.Type.LEADERBOARD and dc_msg.created_at.strftime("%Y-%m") != curr_datetime.strftime("%Y-%m"):
                            for category in Player.Category:
                                await self.bot.db.update_player(DatabaseManager.PlayerFields.CATEGORY, category,
                                                                {DatabaseManager.PlayerFields.KILLS: None})
                            for leaderboard_id in channel_ids: await self.bot.db.upsert_display_data(field, leaderboard_id, None)
                            break
                        else:
                            await dc_msg.edit(content=display_str)
                            continue
                except discord.NotFound:
                    pass
                except discord.HTTPException:
                    continue

                try:
                    await self.bot.db.upsert_display_data(field, channel_id, (await channel.send(display_str)).id)
                except discord.DiscordException:
                    pass

        self.player_list.clear()

async def setup(bot):
    await bot.add_cog(Announcements(bot))