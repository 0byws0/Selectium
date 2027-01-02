from fastapi import APIRouter, WebSocket, WebSocketException, status, Depends, Header
import secrets

from src.database.database_manager import DatabaseManager
from src.websocket.connection_manager import ConnectionManager

DUMMY_TOKEN = DatabaseManager.PlayerFields.TOKEN.convert(secrets.token_hex(32))
ws_router = APIRouter()

async def verify_headers(websocket: WebSocket, conn_uuid: str = Header(alias="uuid"), conn_token: str = Header(alias="token")):
    database = websocket.app.state.database
    player_data = await database.get_player(DatabaseManager.PlayerFields.UUID, conn_uuid)

    player_valid = bool(player_data)
    token_valid = secrets.compare_digest(DatabaseManager.PlayerFields.TOKEN.convert(conn_token),
                                         (player_data[0].token_hash if player_valid else None) or DUMMY_TOKEN)

    if not player_valid or not token_valid: raise WebSocketException(status.WS_1008_POLICY_VIOLATION)

    return player_data[0].mc_uuid

@ws_router.websocket("/ws")
async def websocket_endpoint(websocket: WebSocket, conn_uuid = Depends(verify_headers)):
    conn_manager = websocket.app.state.conn_manager
    database = websocket.app.state.database

    message_ids = set()
    await conn_manager.connect(conn_uuid, websocket)

    try:
        await conn_manager.broadcast(ConnectionManager.Actions.LIST_UPDATE, await database.get_player(), conn_uuid)

        while True:
            received_data = await websocket.receive_json()

            if "id" not in received_data: # legacy
                player_data = (await database.get_player(DatabaseManager.PlayerFields.UUID, conn_uuid))[0]

                match received_data["action"]:
                    case "update_player_data":
                        await database.update_player(DatabaseManager.PlayerFields.UUID, conn_uuid,
                                                     {DatabaseManager.PlayerFields.KILLS: (player_data.vanquishes or 0) + received_data["payload"]["kills"]})
                    case "chat_msg":
                        await conn_manager.broadcast(ConnectionManager.Actions.CHAT, f"<{player_data.mc_name}> {received_data['payload']}")

                continue

            if received_data["id"] not in message_ids:
                player_data = (await database.get_player(DatabaseManager.PlayerFields.UUID, conn_uuid))[0]

                match received_data["action"]:
                    case "update_player_data":
                        await database.update_player(DatabaseManager.PlayerFields.UUID, conn_uuid,
                                                     {DatabaseManager.PlayerFields.KILLS: (player_data.vanquishes or 0) + received_data["payload"]["kills"]})
                    case "chat_msg":
                        await conn_manager.broadcast(ConnectionManager.Actions.CHAT, f"<{player_data.mc_name}> {received_data['payload']}")

                message_ids.add(received_data["id"])
            await conn_manager.broadcast(ConnectionManager.Actions.ACKNOWLEDGE_MSG, received_data["id"], conn_uuid)
    except Exception:
        pass
    finally:
        await conn_manager.disconnect(conn_uuid)