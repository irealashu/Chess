package com.example.chess

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class Difficulty {
    EASY, MEDIUM, HARD
}

object ChessAI {

    // Piece-Square tables encourage pieces to play in active, strategically sound areas.
    // Coordinates match (row, col) from White's perspective (row 0: Black's backrank, row 7: White's backrank)
    private val pawnTable = arrayOf(
        intArrayOf(0,  0,  0,  0,  0,  0,  0,  0),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
        intArrayOf(5,  5, 10, 25, 25, 10,  5,  5),
        intArrayOf(0,  0,  0, 20, 20,  0,  0,  0),
        intArrayOf(5, -5,-10,  0,  0,-10, -5,  5),
        intArrayOf(5, 10, 10,-20,-20, 10, 10,  5),
        intArrayOf(0,  0,  0,  0,  0,  0,  0,  0)
    )

    private val knightTable = arrayOf(
        intArrayOf(-50,-40,-30,-30,-30,-30,-40,-50),
        intArrayOf(-40,-20,  0,  0,  0,  0,-20,-40),
        intArrayOf(-30,  0, 10, 15, 15, 10,  0,-30),
        intArrayOf(-30,  5, 15, 20, 20, 15,  5,-30),
        intArrayOf(-30,  0, 15, 20, 20, 15,  0,-30),
        intArrayOf(-30,  5, 10, 15, 15, 10,  5,-30),
        intArrayOf(-40,-20,  0,  5,  5,  0,-20,-40),
        intArrayOf(-50,-40,-30,-30,-30,-30,-40,-50)
    )

    private val bishopTable = arrayOf(
        intArrayOf(-20,-10,-10,-10,-10,-10,-10,-20),
        intArrayOf(-10,  0,  0,  0,  0,  0,  0,-10),
        intArrayOf(-10,  0,  5, 10, 10,  5,  0,-10),
        intArrayOf(-10,  5,  5, 10, 10,  5,  5,-10),
        intArrayOf(-10,  0, 10, 10, 10, 10,  0,-10),
        intArrayOf(-10, 10, 10, 10, 10, 10, 10,-10),
        intArrayOf(-10,  5,  0,  0,  0,  0,  5,-10),
        intArrayOf(-20,-10,-10,-10,-10,-10,-10,-20)
    )

    private val rookTable = arrayOf(
        intArrayOf(0,  0,  0,  0,  0,  0,  0,  0),
        intArrayOf(5, 10, 10, 10, 10, 10, 10,  5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(-5,  0,  0,  0,  0,  0,  0, -5),
        intArrayOf(0,  0,  0,  5,  5,  5,  0,  0)
    )

    private val queenTable = arrayOf(
        intArrayOf(-20,-10,-10, -5, -5,-10,-10,-20),
        intArrayOf(-10,  0,  0,  0,  0,  0,  0,-10),
        intArrayOf(-10,  0,  5,  5,  5,  5,  0,-10),
        intArrayOf(-5,  0,  5,  5,  5,  5,  0, -5),
        intArrayOf(0,  0,  5,  5,  5,  5,  0, -5),
        intArrayOf(-10,  5,  5,  5,  5,  5,  0,-10),
        intArrayOf(-10,  0,  5,  0,  0,  5,  0,-10),
        intArrayOf(-20,-10,-10, -5, -5,-10,-10,-20)
    )

    private val kingMiddleGameTable = arrayOf(
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30),
        intArrayOf(-20,-30,-30,-40,-40,-30,-30,-20),
        intArrayOf(-10,-20,-20,-20,-20,-20,-20,-10),
        intArrayOf(20, 20,  0,  0,  0,  0, 20, 20),
        intArrayOf(20, 30, 10,  0,  0, 10, 30, 20)
    )

    // Evaluate current board in integers. Positive favors WHITE, Negative favors BLACK.
    fun evaluateBoard(board: ChessBoard): Int {
        if (board.isGameOver) {
            return when {
                board.winner == PieceColor.WHITE -> 100000
                board.winner == PieceColor.BLACK -> -100000
                else -> 0
            }
        }

        var score = 0
        val isAntichess = board.variant == ChessVariant.ANTICHESS

        for ((square, piece) in board.board) {
            val baseVal = if (isAntichess && piece.type == PieceType.KING) 320 else piece.type.value
            val pstVal = getPositionalValue(piece, square)

            val pieceScore = baseVal + pstVal
            if (piece.color == PieceColor.WHITE) {
                score += pieceScore
            } else {
                score -= pieceScore
            }
        }

        // King of the Hill tracking: encourage keeping King close tocenter squares
        if (board.variant == ChessVariant.KING_OF_THE_HILL) {
            val whiteKing = board.getKingSquare(PieceColor.WHITE)
            val blackKing = board.getKingSquare(PieceColor.BLACK)
            if (whiteKing != null) {
                val dist = abs(3.5 - whiteKing.row) + abs(3.5 - whiteKing.col)
                score += ((7.0 - dist) * 150).toInt()
            }
            if (blackKing != null) {
                val dist = abs(3.5 - blackKing.row) + abs(3.5 - blackKing.col)
                score -= ((7.0 - dist) * 150).toInt()
            }
        }

        // Three-Check tracking: prize each check delivered
        if (board.variant == ChessVariant.THREE_CHECK) {
            score += board.whiteCheckCount * 1200
            score -= board.blackCheckCount * 1200
        }

        return if (isAntichess) -score else score
    }

    private fun getPositionalValue(piece: ChessPiece, square: Square): Int {
        // Mirror row index for black
        val row = if (piece.color == PieceColor.WHITE) square.row else 7 - square.row
        val col = square.col

        return when (piece.type) {
            PieceType.PAWN -> pawnTable[row][col]
            PieceType.KNIGHT -> knightTable[row][col]
            PieceType.BISHOP -> bishopTable[row][col]
            PieceType.ROOK -> rookTable[row][col]
            PieceType.QUEEN -> queenTable[row][col]
            PieceType.KING -> kingMiddleGameTable[row][col]
        }
    }

    // Get the recommended move based on difficulty
    fun getBestMove(board: ChessBoard, difficulty: Difficulty): ChessMove? {
        val color = board.activeColor
        val legalMoves = board.getAllLegalMoves(color)
        if (legalMoves.isEmpty()) return null

        return when (difficulty) {
            Difficulty.EASY -> {
                // Easy: prefers capturing moves (capturing a higher value piece is highly prioritized 30% of the time,
                // or just pick some safe random move).
                val captureMoves = legalMoves.filter { it.capturedPiece != null }
                if (captureMoves.isNotEmpty() && Random.nextFloat() < 0.4f) {
                    captureMoves.maxByOrNull { it.capturedPiece?.type?.value ?: 0 }
                } else {
                    legalMoves.randomOrNull()
                }
            }
            Difficulty.MEDIUM -> {
                // Medium: Depth 2 Minimax search
                minimaxDecision(board, depth = 2, maxPlayer = (color == PieceColor.WHITE))
            }
            Difficulty.HARD -> {
                // Hard: Depth 3 Minimax search with Alpha-Beta
                minimaxDecision(board, depth = 3, maxPlayer = (color == PieceColor.WHITE))
            }
        }
    }

    private fun minimaxDecision(board: ChessBoard, depth: Int, maxPlayer: Boolean): ChessMove? {
        val activeColor = board.activeColor
        val legalMoves = board.getAllLegalMoves(activeColor)
        if (legalMoves.isEmpty()) return null

        // Soft-order moves: Prefer captures and promotion options first to optimize alpha-beta pruning speed.
        val orderedMoves = legalMoves.sortedWith(compareByDescending { move ->
            var score = 0
            if (move.capturedPiece != null) {
                // Capture evaluation prioritizes capturing high-value pieces with low-value pieces
                score += (move.capturedPiece.type.value * 10) - move.piece.type.value
            }
            if (move.isPromotion) {
                score += 800
            }
            score
        })

        var bestMove: ChessMove? = null

        if (maxPlayer) {
            var bestValue = Int.MIN_VALUE
            var alpha = Int.MIN_VALUE
            val beta = Int.MAX_VALUE

            for (move in orderedMoves) {
                val tempBoard = board.clone()
                tempBoard.executeMove(move)

                val value = alphaBeta(tempBoard, depth - 1, alpha, beta, false)
                if (value > bestValue) {
                    bestValue = value
                    bestMove = move
                }
                alpha = max(alpha, value)
                if (beta <= alpha) break // beta prune
            }
        } else {
            var bestValue = Int.MAX_VALUE
            val alpha = Int.MIN_VALUE
            var beta = Int.MAX_VALUE

            for (move in orderedMoves) {
                val tempBoard = board.clone()
                tempBoard.executeMove(move)

                val value = alphaBeta(tempBoard, depth - 1, alpha, beta, true)
                if (value < bestValue) {
                    bestValue = value
                    bestMove = move
                }
                beta = min(beta, value)
                if (beta <= alpha) break // alpha prune
            }
        }

        // Fallback safely if prune/search returned null
        return bestMove ?: legalMoves.randomOrNull()
    }

    private fun alphaBeta(
        board: ChessBoard,
        depth: Int,
        initialAlpha: Int,
        initialBeta: Int,
        maxPlayer: Boolean
    ): Int {
        var alpha = initialAlpha
        var beta = initialBeta

        if (depth == 0 || board.isGameOver) {
            if (board.isGameOver) {
                return when {
                    board.winner == PieceColor.WHITE -> 100000 + depth // Prefer quicker mates
                    board.winner == PieceColor.BLACK -> -100000 - depth
                    else -> 0 // Draw
                }
            }
            return evaluateBoard(board)
        }

        val legalMoves = board.getAllLegalMoves(board.activeColor)
        if (legalMoves.isEmpty()) {
            return if (board.variant == ChessVariant.ANTICHESS) {
                evaluateBoard(board)
            } else {
                if (board.isCheck) {
                    if (maxPlayer) -100000 else 100000 // Checked and no move = Checkmate!
                } else {
                    0 // Stalemate
                }
            }
        }

        if (maxPlayer) {
            var maxEval = Int.MIN_VALUE
            for (move in legalMoves) {
                val tempBoard = board.clone()
                tempBoard.executeMove(move)

                val eval = alphaBeta(tempBoard, depth - 1, alpha, beta, false)
                maxEval = max(maxEval, eval)
                alpha = max(alpha, eval)
                if (beta <= alpha) break
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in legalMoves) {
                val tempBoard = board.clone()
                tempBoard.executeMove(move)

                val eval = alphaBeta(tempBoard, depth - 1, alpha, beta, true)
                minEval = min(minEval, eval)
                beta = min(beta, eval)
                if (beta <= alpha) break
            }
            return minEval
        }
    }
}
