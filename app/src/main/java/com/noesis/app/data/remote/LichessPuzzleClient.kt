package com.noesis.app.data.remote

import com.noesis.app.feature.chess.ChessEngine
import com.noesis.app.feature.chess.ChessTacticPuzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Strictly user-initiated read-only client for the open Lichess Daily Puzzle API.
 * Never makes background requests or transmits user data.
 */
object LichessPuzzleClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchDailyPuzzle(): Result<ChessTacticPuzzle> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://lichess.org/api/puzzle/daily")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Lichess вернул код ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val root = json.parseToJsonElement(body).jsonObject
                val gameObj = root["game"]?.jsonObject ?: error("Отсутствует блок game")
                val puzzleObj = root["puzzle"]?.jsonObject ?: error("Отсутствует блок puzzle")

                val pgn = gameObj["pgn"]?.jsonPrimitive?.content.orEmpty()
                val initialPly = puzzleObj["initialPly"]?.jsonPrimitive?.int ?: 0
                val rating = puzzleObj["rating"]?.jsonPrimitive?.int ?: 1500
                val puzzleId = puzzleObj["id"]?.jsonPrimitive?.content ?: "daily"
                val themes = puzzleObj["themes"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.content }
                    ?.take(3)
                    ?.joinToString(" · ")
                    .orEmpty()
                    .ifBlank { "Тактика дня" }
                val solution = puzzleObj["solution"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.content }
                    .orEmpty()

                if (solution.isEmpty()) error("Пустое решение задачи")

                // Lichess daily puzzle returns PGN + initialPly; replay SAN moves if needed or fallback safely
                val startPos = replaySanPrefix(pgn, initialPly)
                    ?: error("Не удалось реконструировать позицию из PGN (ply=$initialPly)")

                ChessTacticPuzzle(
                    id = "lichess_$puzzleId",
                    title = "Lichess Daily #$puzzleId",
                    motif = themes,
                    rating = rating,
                    fen = startPos.toFen(),
                    solutionUci = solution,
                    hint = "Оцените форсированные ходы: шахи, взятия и угрозы мата.",
                    explanation = "Официальная дневная задача Lichess (рейтинг $rating). Решение: ${solution.joinToString(" → ")}.",
                    source = "LICHESS"
                )
            }
        }
    }

    /**
     * Minimal SAN replayer sufficient to reconstruct Lichess PGN move lists into a valid ChessPosition.
     */
    private fun replaySanPrefix(pgn: String, targetPly: Int): com.noesis.app.feature.chess.ChessPosition? {
        var pos = ChessEngine.startPosition()
        val tokens = pgn.trim().split(Regex("\\s+")).filter { it.isNotBlank() && !it.endsWith(".") }
        val limit = minOf(targetPly + 1, tokens.size)
        for (i in 0 until limit) {
            val san = tokens[i].replace("+", "").replace("#", "").replace("!", "").replace("?", "")
            val legal = ChessEngine.legalMoves(pos)
            val matched = findMoveMatchingSan(pos, legal, san) ?: return null
            pos = ChessEngine.applyMove(pos, matched) ?: return null
        }
        return pos
    }

    private fun findMoveMatchingSan(
        pos: com.noesis.app.feature.chess.ChessPosition,
        legal: List<com.noesis.app.feature.chess.ChessMove>,
        san: String
    ): com.noesis.app.feature.chess.ChessMove? {
        if (san == "O-O" || san == "0-0") {
            val from = if (pos.sideToMove == com.noesis.app.feature.chess.PieceColor.WHITE) 60 else 4
            val to = if (pos.sideToMove == com.noesis.app.feature.chess.PieceColor.WHITE) 62 else 6
            return legal.firstOrNull { it.from == from && it.to == to }
        }
        if (san == "O-O-O" || san == "0-0-0") {
            val from = if (pos.sideToMove == com.noesis.app.feature.chess.PieceColor.WHITE) 60 else 4
            val to = if (pos.sideToMove == com.noesis.app.feature.chess.PieceColor.WHITE) 58 else 2
            return legal.firstOrNull { it.from == from && it.to == to }
        }

        var clean = san
        var promo: com.noesis.app.feature.chess.PieceType? = null
        if ('=' in clean) {
            val pChar = clean.substringAfter('=').firstOrNull()?.lowercaseChar()
            promo = when (pChar) {
                'q' -> com.noesis.app.feature.chess.PieceType.QUEEN
                'r' -> com.noesis.app.feature.chess.PieceType.ROOK
                'b' -> com.noesis.app.feature.chess.PieceType.BISHOP
                'n' -> com.noesis.app.feature.chess.PieceType.KNIGHT
                else -> null
            }
            clean = clean.substringBefore('=')
        }

        val pieceType = when (clean.firstOrNull()) {
            'N' -> com.noesis.app.feature.chess.PieceType.KNIGHT
            'B' -> com.noesis.app.feature.chess.PieceType.BISHOP
            'R' -> com.noesis.app.feature.chess.PieceType.ROOK
            'Q' -> com.noesis.app.feature.chess.PieceType.QUEEN
            'K' -> com.noesis.app.feature.chess.PieceType.KING
            else -> com.noesis.app.feature.chess.PieceType.PAWN
        }
        val body = if (pieceType == com.noesis.app.feature.chess.PieceType.PAWN) clean else clean.drop(1)
        val noCapture = body.replace("x", "")
        if (noCapture.length < 2) return null
        val destStr = noCapture.takeLast(2)
        val destSq = com.noesis.app.feature.chess.ChessMove.parseSquare(destStr)
        if (destSq < 0) return null
        val disambig = noCapture.dropLast(2)

        return legal.firstOrNull { mv ->
            val p = pos.board[mv.from] ?: return@firstOrNull false
            if (p.type != pieceType || mv.to != destSq) return@firstOrNull false
            if (promo != null && mv.promotion != promo) return@firstOrNull false
            if (disambig.isEmpty()) return@firstOrNull true
            val fromName = com.noesis.app.feature.chess.ChessMove.squareName(mv.from)
            disambig.all { ch -> ch == fromName[0] || ch == fromName[1] }
        }
    }
}
