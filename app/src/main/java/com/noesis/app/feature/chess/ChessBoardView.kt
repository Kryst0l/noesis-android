package com.noesis.app.feature.chess

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.NoesisThemeTokens

/**
 * Minimalist Apple × Lichess AMOLED chessboard with custom vector-drawn Canvas pieces.
 * Supports board flipping, legal move dots, last move tint, check halo, and optional eval bar.
 */
@Composable
fun NoesisChessBoard(
    position: ChessPosition,
    selectedSquare: Int,
    legalTargets: Set<Int>,
    lastMove: Pair<Int, Int>? = null,
    flipped: Boolean = false,
    evalCp: Int? = null,
    onSquareTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val lightSquare = Color(0xFF2B323D)
    val darkSquare = Color(0xFF171B22)
    val selectedTint = Color(0xFF10B981).copy(alpha = 0.42f)
    val lastMoveTint = Color(0xFFF59E0B).copy(alpha = 0.25f)
    val checkTint = Color(0xFFEF4444).copy(alpha = 0.50f)

    val kingInCheckSq = if (ChessEngine.isKingInCheck(position, position.sideToMove)) {
        position.board.indexOfFirst { it?.color == position.sideToMove && it.type == PieceType.KING }
    } else -1

    Row(modifier = modifier.fillMaxWidth()) {
        if (evalCp != null) {
            val whiteRatio = ((evalCp.coerceIn(-800, 800) + 800f) / 1600f).coerceIn(0.06f, 0.94f)
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .aspectRatio(0.025f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1F242D))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val whiteH = size.height * whiteRatio
                    drawRect(
                        color = Color(0xFFE5E7EB),
                        topLeft = Offset(0f, size.height - whiteH),
                        size = Size(size.width, whiteH)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(flipped, position) {
                        detectTapGestures { offset ->
                            val cell = size.width / 8f
                            val visCol = (offset.x / cell).toInt().coerceIn(0, 7)
                            val visRow = (offset.y / cell).toInt().coerceIn(0, 7)
                            val boardRow = if (flipped) 7 - visRow else visRow
                            val boardCol = if (flipped) 7 - visCol else visCol
                            onSquareTap(boardRow * 8 + boardCol)
                        }
                    }
            ) {
                val cell = size.width / 8f
                for (visRow in 0 until 8) {
                    for (visCol in 0 until 8) {
                        val boardRow = if (flipped) 7 - visRow else visRow
                        val boardCol = if (flipped) 7 - visCol else visCol
                        val sq = boardRow * 8 + boardCol
                        val isLight = (boardRow + boardCol) % 2 == 0
                        val topLeft = Offset(visCol * cell, visRow * cell)

                        drawRect(
                            color = if (isLight) lightSquare else darkSquare,
                            topLeft = topLeft,
                            size = Size(cell, cell)
                        )

                        if (lastMove != null && (sq == lastMove.first || sq == lastMove.second)) {
                            drawRect(color = lastMoveTint, topLeft = topLeft, size = Size(cell, cell))
                        }
                        if (sq == selectedSquare) {
                            drawRect(color = selectedTint, topLeft = topLeft, size = Size(cell, cell))
                        }
                        if (sq == kingInCheckSq) {
                            drawRect(color = checkTint, topLeft = topLeft, size = Size(cell, cell))
                        }

                        val piece = position.board[sq]
                        if (piece != null) {
                            drawVectorChessPiece(piece, topLeft, cell)
                        }

                        if (sq in legalTargets) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            if (piece == null) {
                                drawCircle(
                                    color = Color(0xFF10B981).copy(alpha = 0.72f),
                                    radius = cell * 0.15f,
                                    center = center
                                )
                            } else {
                                drawCircle(
                                    color = Color(0xFF10B981).copy(alpha = 0.85f),
                                    radius = cell * 0.42f,
                                    center = center,
                                    style = Stroke(width = cell * 0.08f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean geometric Staunton-inspired vector pieces drawn directly on Compose Canvas.
 */
private fun DrawScope.drawVectorChessPiece(piece: ChessPiece, origin: Offset, cell: Float) {
    val fill = if (piece.color == PieceColor.WHITE) Color(0xFFF3F4F6) else Color(0xFF0E1015)
    val stroke = if (piece.color == PieceColor.WHITE) Color(0xFF1F242D) else Color(0xFFCBD5E1)
    val strokeWidth = (cell * 0.042f).coerceAtLeast(1.4f)
    val x = origin.x
    val y = origin.y
    val s = cell

    fun drawShape(path: Path) {
        drawPath(path = path, color = fill, style = Fill)
        drawPath(
            path = path,
            color = stroke,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    when (piece.type) {
        PieceType.PAWN -> {
            // Base + tapered stem + head
            val body = Path().apply {
                moveTo(x + s * 0.28f, y + s * 0.84f)
                lineTo(x + s * 0.72f, y + s * 0.84f)
                lineTo(x + s * 0.64f, y + s * 0.66f)
                lineTo(x + s * 0.56f, y + s * 0.44f)
                lineTo(x + s * 0.44f, y + s * 0.44f)
                lineTo(x + s * 0.36f, y + s * 0.66f)
                close()
            }
            drawShape(body)
            drawCircle(fill, radius = s * 0.145f, center = Offset(x + s * 0.50f, y + s * 0.31f))
            drawCircle(stroke, radius = s * 0.145f, center = Offset(x + s * 0.50f, y + s * 0.31f), style = Stroke(strokeWidth))
        }
        PieceType.ROOK -> {
            val rook = Path().apply {
                moveTo(x + s * 0.24f, y + s * 0.84f)
                lineTo(x + s * 0.76f, y + s * 0.84f)
                lineTo(x + s * 0.70f, y + s * 0.70f)
                lineTo(x + s * 0.66f, y + s * 0.38f)
                lineTo(x + s * 0.74f, y + s * 0.32f)
                lineTo(x + s * 0.74f, y + s * 0.18f)
                lineTo(x + s * 0.62f, y + s * 0.18f)
                lineTo(x + s * 0.62f, y + s * 0.26f)
                lineTo(x + s * 0.55f, y + s * 0.26f)
                lineTo(x + s * 0.55f, y + s * 0.18f)
                lineTo(x + s * 0.45f, y + s * 0.18f)
                lineTo(x + s * 0.45f, y + s * 0.26f)
                lineTo(x + s * 0.38f, y + s * 0.26f)
                lineTo(x + s * 0.38f, y + s * 0.18f)
                lineTo(x + s * 0.26f, y + s * 0.18f)
                lineTo(x + s * 0.26f, y + s * 0.32f)
                lineTo(x + s * 0.34f, y + s * 0.38f)
                lineTo(x + s * 0.30f, y + s * 0.70f)
                close()
            }
            drawShape(rook)
        }
        PieceType.KNIGHT -> {
            val knight = Path().apply {
                moveTo(x + s * 0.24f, y + s * 0.84f)
                lineTo(x + s * 0.76f, y + s * 0.84f)
                lineTo(x + s * 0.72f, y + s * 0.50f)
                lineTo(x + s * 0.66f, y + s * 0.24f)
                lineTo(x + s * 0.50f, y + s * 0.16f)
                lineTo(x + s * 0.42f, y + s * 0.25f)
                lineTo(x + s * 0.22f, y + s * 0.42f)
                lineTo(x + s * 0.28f, y + s * 0.54f)
                lineTo(x + s * 0.46f, y + s * 0.46f)
                lineTo(x + s * 0.34f, y + s * 0.70f)
                close()
            }
            drawShape(knight)
            drawCircle(stroke, radius = s * 0.032f, center = Offset(x + s * 0.43f, y + s * 0.33f))
        }
        PieceType.BISHOP -> {
            val bishop = Path().apply {
                moveTo(x + s * 0.25f, y + s * 0.84f)
                lineTo(x + s * 0.75f, y + s * 0.84f)
                lineTo(x + s * 0.64f, y + s * 0.68f)
                cubicTo(x + s * 0.70f, y + s * 0.46f, x + s * 0.66f, y + s * 0.30f, x + s * 0.50f, y + s * 0.20f)
                cubicTo(x + s * 0.34f, y + s * 0.30f, x + s * 0.30f, y + s * 0.46f, x + s * 0.36f, y + s * 0.68f)
                close()
            }
            drawShape(bishop)
            drawCircle(fill, radius = s * 0.06f, center = Offset(x + s * 0.50f, y + s * 0.15f))
            drawCircle(stroke, radius = s * 0.06f, center = Offset(x + s * 0.50f, y + s * 0.15f), style = Stroke(strokeWidth))
            drawLine(
                color = stroke,
                start = Offset(x + s * 0.45f, y + s * 0.36f),
                end = Offset(x + s * 0.57f, y + s * 0.48f),
                strokeWidth = strokeWidth
            )
        }
        PieceType.QUEEN -> {
            val queen = Path().apply {
                moveTo(x + s * 0.22f, y + s * 0.84f)
                lineTo(x + s * 0.78f, y + s * 0.84f)
                lineTo(x + s * 0.72f, y + s * 0.68f)
                lineTo(x + s * 0.82f, y + s * 0.30f)
                lineTo(x + s * 0.62f, y + s * 0.52f)
                lineTo(x + s * 0.50f, y + s * 0.22f)
                lineTo(x + s * 0.38f, y + s * 0.52f)
                lineTo(x + s * 0.18f, y + s * 0.30f)
                lineTo(x + s * 0.28f, y + s * 0.68f)
                close()
            }
            drawShape(queen)
            for ((cx, cy) in listOf(0.18f to 0.27f, 0.50f to 0.18f, 0.82f to 0.27f)) {
                drawCircle(fill, radius = s * 0.048f, center = Offset(x + s * cx, y + s * cy))
                drawCircle(stroke, radius = s * 0.048f, center = Offset(x + s * cx, y + s * cy), style = Stroke(strokeWidth))
            }
        }
        PieceType.KING -> {
            // Cross at top
            drawLine(stroke, Offset(x + s * 0.50f, y + s * 0.11f), Offset(x + s * 0.50f, y + s * 0.28f), strokeWidth * 1.4f)
            drawLine(stroke, Offset(x + s * 0.42f, y + s * 0.18f), Offset(x + s * 0.58f, y + s * 0.18f), strokeWidth * 1.4f)
            val king = Path().apply {
                moveTo(x + s * 0.22f, y + s * 0.84f)
                lineTo(x + s * 0.78f, y + s * 0.84f)
                lineTo(x + s * 0.72f, y + s * 0.66f)
                cubicTo(x + s * 0.82f, y + s * 0.42f, x + s * 0.70f, y + s * 0.27f, x + s * 0.50f, y + s * 0.31f)
                cubicTo(x + s * 0.30f, y + s * 0.27f, x + s * 0.18f, y + s * 0.42f, x + s * 0.28f, y + s * 0.66f)
                close()
            }
            drawShape(king)
            drawRoundRect(
                color = stroke,
                topLeft = Offset(x + s * 0.28f, y + s * 0.73f),
                size = Size(s * 0.44f, s * 0.04f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}
