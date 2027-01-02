import aiosqlite
import os
from enum import Enum
from uuid import UUID
import hashlib

from src.database.player_model import Player
from src.database.display_model import Display

class DatabaseManager:
    class PlayerFields(Enum):
        UUID = "mc_uuid"
        USERNAME = "mc_name"
        CATEGORY = "cat"
        CLAN = "org"
        ALT = "alias"
        DISCORD = "dc_id"
        TOKEN = "token_hash"
        KILLS = "vanquishes"

        def convert(self, field_input):
            if field_input is None: return None
            try:
                match self:
                    case self.UUID:
                        return field_input.bytes if isinstance(field_input, UUID) else UUID(field_input).bytes
                    case self.USERNAME | self.CLAN | self.ALT:
                        return str(field_input)
                    case self.CATEGORY:
                        try:
                            return Player.Category[field_input].name
                        except KeyError:
                            return Player.Category(field_input).name
                    case self.DISCORD | self.KILLS:
                        return int(field_input)
                    case self.TOKEN:
                        return field_input if (isinstance(field_input, bytes) and len(field_input) == 32) else \
                            (hashlib.sha256(field_input.encode("utf-8") if isinstance(field_input, str) else field_input).digest())
            except (ValueError, TypeError, KeyError, AttributeError):
                return None

        def deconvert(self, field_input):
            if field_input is None: return None
            try:
                match self:
                    case self.UUID:
                        return UUID(bytes=field_input) if isinstance(field_input, bytes) else UUID(field_input)
                    case self.USERNAME | self.CLAN | self.ALT:
                        return str(field_input)
                    case self.CATEGORY:
                        return Player.Category[field_input]
                    case self.DISCORD | self.KILLS:
                        return int(field_input)
                    case self.TOKEN:
                        return field_input
            except (ValueError, TypeError, KeyError, AttributeError):
                return None

        def collation(self):
            return "COLLATE NOCASE" if self in (self.USERNAME, self.ALT, self.CLAN) else ""

    def __init__(self):
        self.conn = None

    async def connect(self):
        self.conn = await aiosqlite.connect("data/database.db", timeout=30, isolation_level=None)
        self.conn.row_factory = aiosqlite.Row

        await self.conn.execute("PRAGMA journal_mode=WAL")
        await self.conn.execute("PRAGMA synchronous=NORMAL")

        await self.conn.execute(f"""CREATE TABLE IF NOT EXISTS players (
                        {self.PlayerFields.UUID.value} BLOB PRIMARY KEY,
                        {self.PlayerFields.USERNAME.value} TEXT NOT NULL,
                        {self.PlayerFields.CATEGORY.value} TEXT CHECK ({self.PlayerFields.CATEGORY.value} 
                        IN ({", ".join(f"'{cat.name}'" for cat in Player.Category)})),
                        {self.PlayerFields.CLAN.value} TEXT,
                        {self.PlayerFields.ALT.value} TEXT,
                        {self.PlayerFields.DISCORD.value} INTEGER,
                        {self.PlayerFields.TOKEN.value} BLOB,
                        {self.PlayerFields.KILLS.value} INTEGER)""")

        await self.conn.execute("""CREATE TABLE IF NOT EXISTS displays(
                                    display TEXT NOT NULL,
                                    channel_id INTEGER NOT NULL,
                                    message_id INTEGER,
                                    PRIMARY KEY (display, channel_id))""")

    async def close(self):
        await self.conn.close()

    async def backup(self, curr_datetime):
        backups = [file for file in os.listdir("data") if file.startswith("database_") and file.endswith(".db")]
        if (new_backup := f"database_{curr_datetime:%Y-%m-%d}.db") in backups: return

        async with aiosqlite.connect(f"data/{new_backup}") as dst: await self.conn.backup(dst)
        backups.append(new_backup)

        for file in sorted(backups, reverse=True)[3:]: os.remove(f"data/{file}")

    def _row_to_player(self, row) -> Player:
        return Player(**{f.value:f.deconvert(row[f.value]) for f in self.PlayerFields})

    async def get_field(self, field: PlayerFields):
        if not isinstance(field, self.PlayerFields): raise TypeError("field is not a valid PlayerFields enum")
        rows = await self.conn.execute_fetchall(f"SELECT DISTINCT {field.value} from players "
                                      f"WHERE {field.value} IS NOT NULL")
        return [field.deconvert(row[0]) for row in rows]

    async def get_player(self, field: PlayerFields = None, field_input = None):
        if field is None:
            rows = await self.conn.execute_fetchall(f"SELECT * FROM players ORDER BY {self.PlayerFields.UUID.value}")
        else:
            if not isinstance(field, self.PlayerFields): raise TypeError("field is not a valid PlayerFields enum")

            field_input = field.convert(field_input)
            rows = await self.conn.execute_fetchall(f"SELECT * FROM players "
                                                    f"WHERE {field.value}=:input "
                                                    f"{field.collation()} "
                                                    f"ORDER BY {self.PlayerFields.UUID.value}",
                                                    {"input": field_input})

        return [self._row_to_player(row) for row in rows]

    async def insert_player(self, player_data: Player):
        cur = await self.conn.execute(f"INSERT INTO players "
                                      f"VALUES (:mc_uuid, :mc_name, :cat, :org, :alias, :dc_id, :token_hash, :vanquishes) "
                                      f"ON CONFLICT ({self.PlayerFields.UUID.value}) DO NOTHING",
                                      {"mc_uuid": player_data.mc_uuid.bytes,
                                       "mc_name": player_data.mc_name,
                                       "cat": player_data.cat.name,
                                       "org": player_data.org,
                                       "alias": player_data.alias,
                                       "dc_id": player_data.dc_id,
                                       "token_hash":player_data.token_hash,
                                       "vanquishes":player_data.vanquishes})

        return cur.rowcount != 0

    async def update_player(self, field: PlayerFields, field_input, updates):
        if not isinstance(field, self.PlayerFields): raise TypeError("field is not a valid PlayerFields enum")

        set_clauses = []
        payload = {"input":field.convert(field_input)}

        for column, col_input in updates.items():
            if not isinstance(column, self.PlayerFields): raise TypeError("column is not a valid PlayerFields enum")

            set_clauses.append(f"{column.value}=:{column.value}")
            payload[column.value] = column.convert(col_input)

        if not set_clauses: raise TypeError("No parameters provided")

        rows = await self.conn.execute_fetchall(f"UPDATE players SET "
                                                f"{', '.join(set_clauses)} "
                                                f"WHERE {field.value}=:input "
                                                f"{field.collation()} "
                                                f"RETURNING *",
                                                payload)

        return [self._row_to_player(row) for row in rows]

    async def remove_player(self, field: PlayerFields, field_input):
        if not isinstance(field, self.PlayerFields): raise TypeError("field is not a valid PlayerFields enum")

        field_input = field.convert(field_input)
        rows = await self.conn.execute_fetchall(f"DELETE FROM players "
                                                f"WHERE {field.value}=:input "
                                                f"{field.collation()} "
                                                f"RETURNING *",
                                                {"input":field_input})

        return [self._row_to_player(row) for row in rows]

    async def get_display_data(self, display: Display.Type, channel: int):
        row = await self.conn.execute_fetchall("SELECT channel_id, message_id FROM displays "
                                                "WHERE display=:display AND channel_id=:channel_id",
                                                {"display": display.name, "channel_id": channel})

        return Display(display, row[0]["channel_id"], row[0]["message_id"]) if row else None

    async def upsert_display_data(self, display: Display.Type, channel: int, msg: int | None):
        await self.conn.execute("INSERT INTO displays (display, channel_id, message_id) VALUES (:display, :channel_id, :message_id) "
                                "ON CONFLICT (display, channel_id) DO UPDATE SET message_id=:message_id",
                                {"display": display.name, "channel_id": channel, "message_id": msg})
