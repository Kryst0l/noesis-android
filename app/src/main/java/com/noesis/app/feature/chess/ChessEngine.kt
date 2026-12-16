package com.noesis.app.feature.chess

import kotlin.math.abs

enum class PieceColor { WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val fenChar: Char, val valueCp: Int) {
    PAWN('p', 100),
    KNIGHT('n', 320),
    BISHOP('b', 330),
    ROOK('r', 500),
    QUEEN('q', 900),
    KING('k', 20000)
}

data class ChessPiece(val color: PieceColor, val type: PieceType) {
    fun toFenChar(): Char = if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar
}

data class ChessMove(
    val from: Int, // 0 = a8 ... 63 = h1
    val to: Int,
    val promotion: PieceType? = null
) {
    fun toUci(): String {
        val base = "${squareName(from)}${squareName(to)}"
        return if (promotion != null) "$base${promotion.fenChar}" else base
    }

    companion object {
        fun squareName(sq: Int): String {
            val file = 'a' + (sq % 8)
            val rank = '8' - (sq / 8)
            return "$file$rank"
        }

        fun parseSquare(name: String): Int {
            if (name.length != 2) return -1
            val file = name[0].lowercaseChar() - 'a'
            val rank = '8' - name[1]
            if (file !in 0..7 || rank !in 0..7) return -1
            return rank * 8 + file
        }

        fun fromUci(uci: String): ChessMove? {
            val s = uci.trim().lowercase()
            if (s.length < 4) return null
            val from = parseSquare(s.substring(0, 2))
            val to = parseSquare(s.substring(2, 4))
            if (from < 0 || to < 0) return null
            val promo = if (s.length >= 5) {
                when (s[4]) {
                    'q' -> PieceType.QUEEN
                    'r' -> PieceType.ROOK
                    'b' -> PieceType.BISHOP
                    'n' -> PieceType.KNIGHT
                    else -> null
                }
            } else null
            return ChessMove(from, to, promo)
        }
    }
}

data class ChessPosition(
    val board: List<ChessPiece?>, // length 64: index 0 = a8, 63 = h1
    val sideToMove: PieceColor = PieceColor.WHITE,
    val castling: String = "KQkq",
    val enPassantSq: Int = -1,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1
) {
    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 0 until 8) {
            var empty = 0
            for (f in 0 until 8) {
                val p = board[r * 8 + f]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ').append(if (sideToMove == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ').append(castling.ifEmpty { "-" })
        sb.append(' ').append(if (enPassantSq >= 0) ChessMove.squareName(enPassantSq) else "-")
        sb.append(' ').append(halfMoveClock).append(' ').append(fullMoveNumber)
        return sb.toString()
    }
}

/**
 * Pure Kotlin chess rules engine + lightweight positional Alpha-Beta evaluator.
 * Supports full legal move generation, pins, checks, castling, en passant, promotion, checkmate/stalemate.
 */
object ChessEngine {

    const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    fun fromFen(fen: String): ChessPosition {
        val parts = fen.trim().split(Regex("\\s+"))
        val rows = parts[0].split('/')
        val squares = MutableList<ChessPiece?>(64) { null }
        for (r in 0 until minOf(8, rows.size)) {
            var f = 0
            for (ch in rows[r]) {
                if (ch.isDigit()) {
                    f += ch.digitToInt()
                } else if (f < 8) {
                    val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val type = when (ch.lowercaseChar()) {
                        'p' -> PieceType.PAWN
                        'n' -> PieceType.KNIGHT
                        'b' -> PieceType.BISHOP
                        'r' -> PieceType.ROOK
                        'q' -> PieceType.QUEEN
                        'k' -> PieceType.KING
                        else -> null
                    }
                    if (type != null) squares[r * 8 + f] = ChessPiece(color, type)
                    f++
                }
            }
        }
        val side = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
        val castling = parts.getOrNull(2)?.let { if (it == "-") "" else it } ?: ""
        val ep = parts.getOrNull(3)?.let { if (it == "-") -1 else ChessMove.parseSquare(it) } ?: -1
        val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
        return ChessPosition(squares, side, castling, ep, half, full)
    }

    fun startPosition(): ChessPosition = fromFen(START_FEN)

    fun legalMoves(pos: ChessPosition): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(pos)
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(pos, move)
            !isKingInCheck(next, pos.sideToMove)
        }
    }

    fun legalMovesFrom(pos: ChessPosition, fromSq: Int): List<ChessMove> =
        legalMoves(pos).filter { it.from == fromSq }

    fun applyUci(pos: ChessPosition, uci: String): ChessPosition? {
        val move = ChessMove.fromUci(uci) ?: return null
        val matched = legalMoves(pos).firstOrNull {
            it.from == move.from && it.to == move.to &&
                (move.promotion == null || it.promotion == move.promotion)
        } ?: return null
        return applyMoveUnchecked(pos, matched)
    }

    fun applyMove(pos: ChessPosition, move: ChessMove): ChessPosition? {
        val legal = legalMoves(pos).firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: return null
        return applyMoveUnchecked(pos, legal)
    }

    fun isCheckmate(pos: ChessPosition): Boolean =
        isKingInCheck(pos, pos.sideToMove) && legalMoves(pos).isEmpty()

    fun isStalemate(pos: ChessPosition): Boolean =
        !isKingInCheck(pos, pos.sideToMove) && legalMoves(pos).isEmpty()

    fun isKingInCheck(pos: ChessPosition, color: PieceColor): Boolean {
        val kingSq = pos.board.indexOfFirst { it?.color == color && it.type == PieceType.KING }
        if (kingSq < 0) return false
        return isSquareAttacked(pos.board, kingSq, color.opposite())
    }

    fun isSquareAttacked(board: List<ChessPiece?>, sq: Int, byColor: PieceColor): Boolean {
        val r = sq / 8
        val f = sq % 8

        // Pawn attacks
        val pawnRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
        if (pawnRow in 0..7) {
            for (df in listOf(-1, 1)) {
                val pf = f + df
                if (pf in 0..7) {
                    val p = board[pawnRow * 8 + pf]
                    if (p?.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        val knightOffsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, df) in knightOffsets) {
            val nr = r + dr
            val nf = f + df
            if (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p?.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (df in -1..1) {
                if (dr == 0 && df == 0) continue
                val nr = r + dr
                val nf = f + df
                if (nr in 0..7 && nf in 0..7) {
                    val p = board[nr * 8 + nf]
                    if (p?.color == byColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Rook / Queen rays
        val ortho = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, df) in ortho) {
            var nr = r + dr
            var nf = f + df
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr
                nf += df
            }
        }

        // Bishop / Queen rays
        val diag = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, df) in diag) {
            var nr = r + dr
            var nf = f + df
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                nr += dr
                nf += df
            }
        }
        return false
    }

    private fun generatePseudoLegalMoves(pos: ChessPosition): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val color = pos.sideToMove
        val enemy = color.opposite()
        val board = pos.board

        for (sq in 0 until 64) {
            val piece = board[sq] ?: continue
            if (piece.color != color) continue
            val r = sq / 8
            val f = sq % 8

            when (piece.type) {
                PieceType.PAWN -> {
                    val dir = if (color == PieceColor.WHITE) -1 else 1
                    val startRow = if (color == PieceColor.WHITE) 6 else 1
                    val promoRow = if (color == PieceColor.WHITE) 0 else 7
                    val nr = r + dir
                    if (nr in 0..7) {
                        val oneSq = nr * 8 + f
                        if (board[oneSq] == null) {
                            addPawnAdvance(moves, sq, oneSq, nr == promoRow)
                            if (r == startRow) {
                                val twoSq = (r + 2 * dir) * 8 + f
                                if (board[twoSq] == null) moves.add(ChessMove(sq, twoSq))
                            }
                        }
                        for (df in listOf(-1, 1)) {
                            val nf = f + df
                            if (nf in 0..7) {
                                val capSq = nr * 8 + nf
                                val target = board[capSq]
                                if ((target != null && target.color == enemy) || capSq == pos.enPassantSq) {
                                    addPawnAdvance(moves, sq, capSq, nr == promoRow)
                                }
                            }
                        }
                    }
                }
                PieceType.KNIGHT -> {
                    val offsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                    for ((dr, df) in offsets) {
                        val nr = r + dr
                        val nf = f + df
                        if (nr in 0..7 && nf in 0..7) {
                            val to = nr * 8 + nf
                            if (board[to]?.color != color) moves.add(ChessMove(sq, to))
                        }
                    }
                }
                PieceType.BISHOP -> addSlidingMoves(board, moves, sq, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
                PieceType.ROOK -> addSlidingMoves(board, moves, sq, color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
                PieceType.QUEEN -> addSlidingMoves(
                    board, moves, sq, color,
                    listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1)
                )
                PieceType.KING -> {
                    for (dr in -1..1) {
                        for (df in -1..1) {
                            if (dr == 0 && df == 0) continue
                            val nr = r + dr
                            val nf = f + df
                            if (nr in 0..7 && nf in 0..7) {
                                val to = nr * 8 + nf
                                if (board[to]?.color != color) moves.add(ChessMove(sq, to))
                            }
                        }
                    }
                    // Castling
                    if (!isSquareAttacked(board, sq, enemy)) {
                        if (color == PieceColor.WHITE && sq == 60) {
                            if ('K' in pos.castling && board[61] == null && board[62] == null &&
                                board[63]?.type == PieceType.ROOK && board[63]?.color == PieceColor.WHITE &&
                                !isSquareAttacked(board, 61, enemy) && !isSquareAttacked(board, 62, enemy)
                            ) {
                                moves.add(ChessMove(60, 62))
                            }
                            if ('Q' in pos.castling && board[59] == null && board[58] == null && board[57] == null &&
                                board[56]?.type == PieceType.ROOK && board[56]?.color == PieceColor.WHITE &&
                                !isSquareAttacked(board, 59, enemy) && !isSquareAttacked(board, 58, enemy)
                            ) {
                                moves.add(ChessMove(60, 58))
                            }
                        } else if (color == PieceColor.BLACK && sq == 4) {
                            if ('k' in pos.castling && board[5] == null && board[6] == null &&
                                board[7]?.type == PieceType.ROOK && board[7]?.color == PieceColor.BLACK &&
                                !isSquareAttacked(board, 5, enemy) && !isSquareAttacked(board, 6, enemy)
                            ) {
                                moves.add(ChessMove(4, 6))
                            }
                            if ('q' in pos.castling && board[3] == null && board[2] == null && board[1] == null &&
                                board[0]?.type == PieceType.ROOK && board[0]?.color == PieceColor.BLACK &&
                                !isSquareAttacked(board, 3, enemy) && !isSquareAttacked(board, 2, enemy)
                            ) {
                                moves.add(ChessMove(4, 2))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addPawnAdvance(moves: MutableList<ChessMove>, from: Int, to: Int, isPromo: Boolean) {
        if (isPromo) {
            moves.add(ChessMove(from, to, PieceType.QUEEN))
            moves.add(ChessMove(from, to, PieceType.ROOK))
            moves.add(ChessMove(from, to, PieceType.BISHOP))
            moves.add(ChessMove(from, to, PieceType.KNIGHT))
        } else {
            moves.add(ChessMove(from, to))
        }
    }

    private fun addSlidingMoves(
        board: List<ChessPiece?>,
        moves: MutableList<ChessMove>,
        from: Int,
        color: PieceColor,
        dirs: List<Pair<Int, Int>>
    ) {
        val r = from / 8
        val f = from % 8
        for ((dr, df) in dirs) {
            var nr = r + dr
            var nf = f + df
            while (nr in 0..7 && nf in 0..7) {
                val to = nr * 8 + nf
                val target = board[to]
                if (target == null) {
                    moves.add(ChessMove(from, to))
                } else {
                    if (target.color != color) moves.add(ChessMove(from, to))
                    break
                }
                nr += dr
                nf += df
            }
        }
    }

    private fun applyMoveUnchecked(pos: ChessPosition, move: ChessMove): ChessPosition {
        val nextBoard = pos.board.toMutableList()
        val moving = nextBoard[move.from] ?: return pos
        val captured = nextBoard[move.to]

        nextBoard[move.from] = null
        nextBoard[move.to] = if (move.promotion != null) ChessPiece(moving.color, move.promotion) else moving

        // En passant capture removal
        if (moving.type == PieceType.PAWN && move.to == pos.enPassantSq) {
            val capSq = if (moving.color == PieceColor.WHITE) move.to + 8 else move.to - 8
            if (capSq in 0..63) nextBoard[capSq] = null
        }

        // Castling rook shift
        if (moving.type == PieceType.KING && abs(move.to - move.from) == 2) {
            when (move.to) {
                62 -> { nextBoard[61] = nextBoard[63]; nextBoard[63] = null }
                58 -> { nextBoard[59] = nextBoard[56]; nextBoard[56] = null }
                6 -> { nextBoard[5] = nextBoard[7]; nextBoard[7] = null }
                2 -> { nextBoard[3] = nextBoard[0]; nextBoard[0] = null }
            }
        }

        // Update castling rights
        var nextCastle = pos.castling
        if (moving.type == PieceType.KING) {
            nextCastle = if (moving.color == PieceColor.WHITE) nextCastle.replace("K", "").replace("Q", "")
            else nextCastle.replace("k", "").replace("q", "")
        }
        if (move.from == 63 || move.to == 63) nextCastle = nextCastle.replace("K", "")
        if (move.from == 56 || move.to == 56) nextCastle = nextCastle.replace("Q", "")
        if (move.from == 7 || move.to == 7) nextCastle = nextCastle.replace("k", "")
        if (move.from == 0 || move.to == 0) nextCastle = nextCastle.replace("q", "")

        // New en passant target
        val nextEp = if (moving.type == PieceType.PAWN && abs(move.to - move.from) == 16) {
            (move.from + move.to) / 2
        } else -1

        return ChessPosition(
            board = nextBoard,
            sideToMove = pos.sideToMove.opposite(),
            castling = nextCastle,
            enPassantSq = nextEp,
            halfMoveClock = if (moving.type == PieceType.PAWN || captured != null) 0 else pos.halfMoveClock + 1,
            fullMoveNumber = if (pos.sideToMove == PieceColor.BLACK) pos.fullMoveNumber + 1 else pos.fullMoveNumber
        )
    }

    /**
     * Static + depth-2 alpha-beta evaluation in centipawns from White's perspective.
     */
    fun evaluateCentipawns(pos: ChessPosition, depth: Int = 2): Int {
        return alphaBeta(pos, depth, -100_000, 100_000)
    }

    private fun alphaBeta(pos: ChessPosition, depth: Int, alphaInit: Int, betaInit: Int): Int {
        val moves = legalMoves(pos)
        if (moves.isEmpty()) {
            return if (isKingInCheck(pos, pos.sideToMove)) {
                if (pos.sideToMove == PieceColor.WHITE) -25_000 - depth * 100 else 25_000 + depth * 100
            } else 0
        }
        if (depth <= 0) return staticEvalWhite(pos)

        var alpha = alphaInit
        var beta = betaInit
        return if (pos.sideToMove == PieceColor.WHITE) {
            var best = -100_000
            for (m in moves.take(28)) {
                val score = alphaBeta(applyMoveUnchecked(pos, m), depth - 1, alpha, beta)
                if (score > best) best = score
                if (best > alpha) alpha = best
                if (beta <= alpha) break
            }
            best
        } else {
            var best = 100_000
            for (m in moves.take(28)) {
                val score = alphaBeta(applyMoveUnchecked(pos, m), depth - 1, alpha, beta)
                if (score < best) best = score
                if (best < beta) beta = best
                if (beta <= alpha) break
            }
            best
        }
    }

    private fun staticEvalWhite(pos: ChessPosition): Int {
        var score = 0
        for (sq in 0 until 64) {
            val p = pos.board[sq] ?: continue
            val r = sq / 8
            val f = sq % 8
            val centerBonus = (3.5 - abs(3.5 - f) + 3.5 - abs(3.5 - r)).toInt() *
                when (p.type) {
                    PieceType.KNIGHT, PieceType.BISHOP -> 7
                    PieceType.PAWN -> 5
                    PieceType.QUEEN -> 3
                    else -> 0
                }
            val value = p.type.valueCp + centerBonus
            score += if (p.color == PieceColor.WHITE) value else -value
        }
        return score
    }
}
