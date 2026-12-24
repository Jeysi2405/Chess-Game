package com.jeysi.chess.multiplayer

import com.jeysi.chess.engine.PieceColor
import com.jeysi.chess.engine.PieceType
import org.json.JSONObject

enum class MultiplayerTransportType(val label: String) {
    HOTSPOT_WIFI("Hotspot / Wi-Fi"),
    BLUETOOTH("Bluetooth")
}

enum class MultiplayerRole {
    HOST,
    GUEST
}

data class DiscoveredPeer(
    val id: String,
    val name: String,
    val address: String,
    val transport: MultiplayerTransportType,
    val timeControlId: String? = null,
    val hostColor: PieceColor? = null,
    val isPaired: Boolean = false,
    val isChessHost: Boolean = false,
    val lastSeenMs: Long = System.currentTimeMillis()
)

sealed class ConnectionState {
    data object Idle : ConnectionState()
    data class Hosting(
        val transport: MultiplayerTransportType,
        val localInfo: String,
        val hostColor: PieceColor,
        val timeControlId: String
    ) : ConnectionState()

    data class Connecting(val targetName: String) : ConnectionState()

    data class Connected(
        val transport: MultiplayerTransportType,
        val role: MultiplayerRole,
        val peerName: String,
        val localColor: PieceColor,
        val timeControlId: String
    ) : ConnectionState()

    data class Error(val message: String) : ConnectionState()
}

sealed class WireMessage {
    data class Hello(
        val playerName: String,
        val hostColor: PieceColor,
        val timeControlId: String
    ) : WireMessage()

    data class HelloAck(val playerName: String) : WireMessage()

    data class MoveMsg(
        val fromRank: Int,
        val fromFile: Int,
        val toRank: Int,
        val toFile: Int,
        val promotion: PieceType?,
        val whiteTimeMs: Long,
        val blackTimeMs: Long
    ) : WireMessage()

    data object ResignMsg : WireMessage()
    data object DrawOfferMsg : WireMessage()
    data object DrawAcceptMsg : WireMessage()
    data object DrawDeclineMsg : WireMessage()
    data object UndoRequestMsg : WireMessage()
    data object UndoAcceptMsg : WireMessage()
    data object UndoDeclineMsg : WireMessage()
    data object RematchRequestMsg : WireMessage()
    data object RematchAcceptMsg : WireMessage()
    data class TimeoutMsg(val timedOutColor: PieceColor) : WireMessage()

    fun toJsonLine(): String {
        val obj = JSONObject()
        when (this) {
            is Hello -> {
                obj.put("type", "HELLO")
                obj.put("playerName", playerName)
                obj.put("hostColor", hostColor.name)
                obj.put("timeControlId", timeControlId)
            }
            is HelloAck -> {
                obj.put("type", "HELLO_ACK")
                obj.put("playerName", playerName)
            }
            is MoveMsg -> {
                obj.put("type", "MOVE")
                obj.put("fr", fromRank)
                obj.put("ff", fromFile)
                obj.put("tr", toRank)
                obj.put("tf", toFile)
                if (promotion != null) obj.put("promo", promotion.name)
                obj.put("wMs", whiteTimeMs)
                obj.put("bMs", blackTimeMs)
            }
            ResignMsg -> obj.put("type", "RESIGN")
            DrawOfferMsg -> obj.put("type", "DRAW_OFFER")
            DrawAcceptMsg -> obj.put("type", "DRAW_ACCEPT")
            DrawDeclineMsg -> obj.put("type", "DRAW_DECLINE")
            UndoRequestMsg -> obj.put("type", "UNDO_REQ")
            UndoAcceptMsg -> obj.put("type", "UNDO_ACCEPT")
            UndoDeclineMsg -> obj.put("type", "UNDO_DECLINE")
            RematchRequestMsg -> obj.put("type", "REMATCH_REQ")
            RematchAcceptMsg -> obj.put("type", "REMATCH_ACCEPT")
            is TimeoutMsg -> {
                obj.put("type", "TIMEOUT")
                obj.put("color", timedOutColor.name)
            }
        }
        return obj.toString()
    }

    companion object {
        fun fromJsonLine(line: String): WireMessage? {
            return try {
                val obj = JSONObject(line.trim())
                when (obj.optString("type")) {
                    "HELLO" -> Hello(
                        playerName = obj.optString("playerName", "Host"),
                        hostColor = runCatching { PieceColor.valueOf(obj.optString("hostColor")) }
                            .getOrDefault(PieceColor.WHITE),
                        timeControlId = obj.optString("timeControlId", "rapid_10_0")
                    )
                    "HELLO_ACK" -> HelloAck(
                        playerName = obj.optString("playerName", "Guest")
                    )
                    "MOVE" -> {
                        val promoStr = obj.optString("promo", "")
                        val promo = if (promoStr.isNotEmpty()) {
                            runCatching { PieceType.valueOf(promoStr) }.getOrNull()
                        } else null
                        MoveMsg(
                            fromRank = obj.getInt("fr"),
                            fromFile = obj.getInt("ff"),
                            toRank = obj.getInt("tr"),
                            toFile = obj.getInt("tf"),
                            promotion = promo,
                            whiteTimeMs = obj.optLong("wMs", 0L),
                            blackTimeMs = obj.optLong("bMs", 0L)
                        )
                    }
                    "RESIGN" -> ResignMsg
                    "DRAW_OFFER" -> DrawOfferMsg
                    "DRAW_ACCEPT" -> DrawAcceptMsg
                    "DRAW_DECLINE" -> DrawDeclineMsg
                    "UNDO_REQ" -> UndoRequestMsg
                    "UNDO_ACCEPT" -> UndoAcceptMsg
                    "UNDO_DECLINE" -> UndoDeclineMsg
                    "REMATCH_REQ" -> RematchRequestMsg
                    "REMATCH_ACCEPT" -> RematchAcceptMsg
                    "TIMEOUT" -> TimeoutMsg(
                        timedOutColor = runCatching { PieceColor.valueOf(obj.optString("color")) }
                            .getOrDefault(PieceColor.WHITE)
                    )
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
