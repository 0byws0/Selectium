from dataclasses import dataclass
from enum import Enum

@dataclass
class Display:
    class Type(Enum):
        GUILD = 0; LEADERBOARD = 4; ALLY = 1; NEUTRAL = 2; TARGET = 3

    display_type: Type
    channel_id: int
    msg_id: int | None