"""
Baby Monitor - Servidor WebSocket con FastAPI
Actúa como relay de audio entre el emisor (bebé) y el receptor (padre).
"""

from fastapi import FastAPI, WebSocket, WebSocketDisconnect
from typing import Optional
import asyncio
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI(title="Baby Monitor Server")

# Estado global de la sala de monitoreo
class MonitorRoom:
    def __init__(self):
        self.emitter: Optional[WebSocket] = None   # dispositivo en la habitación
        self.receiver: Optional[WebSocket] = None  # dispositivo del cuidador

    async def disconnect_emitter(self):
        if self.emitter:
            try:
                await self.emitter.close()
            except Exception:
                pass
            self.emitter = None
            logger.info("Emisor desconectado")

    async def disconnect_receiver(self):
        if self.receiver:
            try:
                await self.receiver.close()
            except Exception:
                pass
            self.receiver = None
            logger.info("Receptor desconectado")

room = MonitorRoom()


@app.get("/")
async def root():
    return {
        "status": "online",
        "emitter_connected": room.emitter is not None,
        "receiver_connected": room.receiver is not None,
    }


@app.websocket("/ws/emitter")
async def emitter_endpoint(websocket: WebSocket):
    """
    El dispositivo emisor (en la habitación) se conecta aquí.
    Envía chunks de audio PCM en bruto (bytes).
    """
    await websocket.accept()

    if room.emitter is not None:
        await websocket.send_text("ERROR: Ya hay un emisor conectado.")
        await websocket.close()
        return

    room.emitter = websocket
    logger.info("Emisor conectado")

    try:
        while True:
            # Recibir chunk de audio (bytes)
            data = await websocket.receive_bytes()

            # Retransmitir al receptor si está conectado
            if room.receiver is not None:
                try:
                    await room.receiver.send_bytes(data)
                except Exception as e:
                    logger.warning(f"Error enviando al receptor: {e}")
                    await room.disconnect_receiver()

    except WebSocketDisconnect:
        logger.info("Emisor desconectado (WebSocketDisconnect)")
    except Exception as e:
        logger.error(f"Error en emisor: {e}")
    finally:
        room.emitter = None


@app.websocket("/ws/receiver")
async def receiver_endpoint(websocket: WebSocket):
    """
    El dispositivo receptor (cuidador) se conecta aquí.
    Recibe chunks de audio PCM en bruto (bytes) y los reproduce.
    """
    await websocket.accept()

    if room.receiver is not None:
        await websocket.send_text("ERROR: Ya hay un receptor conectado.")
        await websocket.close()
        return

    room.receiver = websocket
    logger.info("Receptor conectado")

    try:
        # El receptor solo escucha; mantenemos la conexión abierta
        while True:
            # Esperar mensajes de control (ping / stop)
            msg = await websocket.receive_text()
            if msg == "stop":
                break
    except WebSocketDisconnect:
        logger.info("Receptor desconectado (WebSocketDisconnect)")
    except Exception as e:
        logger.error(f"Error en receptor: {e}")
    finally:
        room.receiver = None
