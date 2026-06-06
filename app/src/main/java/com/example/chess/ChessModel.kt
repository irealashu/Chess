package com.example.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE, BLACK;
    fun opponent() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType {
    PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING;

    val value: Int
        get() = when (this) {
            PAWN -> 100
            KNIGHT -> 320
            BISHOP -> 330
            ROOK -> 500
            QUEEN -> 900
            KING -> 20000
        }
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor,
    val hasMoved: Boolean = false
) {
    fun getSymbol(useFancy: Boolean = true): String {
        return if (useFancy) {
            when (color) {
                PieceColor.WHITE -> when (type) {
                    PieceType.PAWN -> "♙"
                    PieceType.KNIGHT -> "♘"
                    PieceType.BISHOP -> "♗"
                    PieceType.ROOK -> "♖"
                    PieceType.QUEEN -> "♕"
                    PieceType.KING -> "♔"
                }
                PieceColor.BLACK -> when (type) {
                    PieceType.PAWN -> "♟"
                    PieceType.KNIGHT -> "♞"
                    PieceType.BISHOP -> "♝"
                    PieceType.ROOK -> "♜"
                    PieceType.QUEEN -> "♛"
                    PieceType.KING -> "♚"
                }
            }
        } else {
            when (type) {
                PieceType.PAWN -> "P"
                PieceType.KNIGHT -> "N"
                PieceType.BISHOP -> "B"
                PieceType.ROOK -> "R"
                PieceType.QUEEN -> "Q"
                PieceType.KING -> "K"
            }
        }
    }
}

data class Square(val row: Int, val col: Int) {
    fun isValid() = row in 0..7 && col in 0..7
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val piece: ChessPiece,
    val capturedPiece: ChessPiece? = null,
    val isCastlingKingSide: Boolean = false,
    val isCastlingQueenSide: Boolean = false,
    val isPromotion: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedEnPassantSquare: Square? = null,
    val oldFromPieceHasMoved: Boolean = false,
    val oldRookHasMoved: Boolean = false,
    val oldEnPassantCol: Int? = null,
    val oldWhiteChecks: Int = 0,
    val oldBlackChecks: Int = 0
)

enum class ChessVariant(
    val displayName: String,
    val description: String
) {
    STANDARD("Standard", "Classic chess rules."),
    CHESS960("Chess960", "Fischer Random starting backrank layouts."),
    KING_OF_THE_HILL("King of the Hill", "First king to reach center (d4, d5, e4, e5) wins."),
    THREE_CHECK("Three-Check", "First player to check opponent's king 3 times wins."),
    ANTICHESS("Antichess", "Compulsory captures. Lose all pieces to win. Stalemates win.")
}

class ChessBoard {
    var board: Map<Square, ChessPiece> = emptyMap()
        private set

    var activeColor: PieceColor = PieceColor.WHITE
        private set

    // Col index (0..7) where an En Passant move is possible this turn
    var enPassantCol: Int? = null
        private set

    var moveHistory: MutableList<ChessMove> = mutableListOf()
        private set

    var capturedPieces: MutableList<ChessPiece> = mutableListOf()
        private set

    var isGameOver: Boolean = false
        private set

    var winner: PieceColor? = null
        private set

    var isCheck: Boolean = false
        private set

    var isDraw: Boolean = false
        private set

    var variant: ChessVariant = ChessVariant.STANDARD
        private set

    // Counters for Three-Check Mode
    var whiteCheckCount: Int = 0
        private set
    var blackCheckCount: Int = 0
        private set

    init {
        resetBoard()
    }

    fun resetBoard(variant: ChessVariant = ChessVariant.STANDARD) {
        this.variant = variant
        this.whiteCheckCount = 0
        this.blackCheckCount = 0
        this.isGameOver = false
        this.winner = null
        this.isCheck = false
        this.isDraw = false
        this.enPassantCol = null
        this.moveHistory.clear()
        this.capturedPieces.clear()

        val initialMap = mutableMapOf<Square, ChessPiece>()

        if (variant == ChessVariant.CHESS960) {
            val backRowTypes = generateChess960BackRow()
            // Black pieces
            for (col in 0..7) {
                initialMap[Square(0, col)] = ChessPiece(backRowTypes[col], PieceColor.BLACK)
                initialMap[Square(1, col)] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            }
            // White pieces
            for (col in 0..7) {
                initialMap[Square(6, col)] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                initialMap[Square(7, col)] = ChessPiece(backRowTypes[col], PieceColor.WHITE)
            }
        } else {
            val backRowTypes = listOf(
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
            )
            // Black pieces
            for (col in 0..7) {
                initialMap[Square(0, col)] = ChessPiece(backRowTypes[col], PieceColor.BLACK)
                initialMap[Square(1, col)] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
            }
            // White pieces
            for (col in 0..7) {
                initialMap[Square(6, col)] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                initialMap[Square(7, col)] = ChessPiece(backRowTypes[col], PieceColor.WHITE)
            }
        }

        this.board = initialMap
        this.activeColor = PieceColor.WHITE
        if (variant != ChessVariant.ANTICHESS) {
            updateCheckStatus()
        }
    }

    private fun generateChess960BackRow(): List<PieceType> {
        val spaces = arrayOfNulls<PieceType>(8)
        val random = kotlin.random.Random.Default

        // Place Bishops on opposite colors
        val b1 = random.nextInt(4) * 2 // 0, 2, 4, 6
        spaces[b1] = PieceType.BISHOP
        val b2 = random.nextInt(4) * 2 + 1 // 1, 3, 5, 7
        spaces[b2] = PieceType.BISHOP

        // Queen
        var q = random.nextInt(8)
        while (spaces[q] != null) {
            q = random.nextInt(8)
        }
        spaces[q] = PieceType.QUEEN

        // Knights
        for (i in 0..1) {
            var n = random.nextInt(8)
            while (spaces[n] != null) {
                n = random.nextInt(8)
            }
            spaces[n] = PieceType.KNIGHT
        }

        // Remaining 3 spaces filled by Rook, King, Rook (King must be between Rooks)
        val remainingIndices = mutableListOf<Int>()
        for (i in 0..7) {
            if (spaces[i] == null) {
                remainingIndices.add(i)
            }
        }
        spaces[remainingIndices[0]] = PieceType.ROOK
        spaces[remainingIndices[1]] = PieceType.KING
        spaces[remainingIndices[2]] = PieceType.ROOK

        return spaces.filterNotNull()
    }

    fun clone(): ChessBoard {
        val copy = ChessBoard()
        copy.board = this.board.toMap()
        copy.activeColor = this.activeColor
        copy.enPassantCol = this.enPassantCol
        copy.moveHistory = this.moveHistory.toMutableList()
        copy.capturedPieces = this.capturedPieces.toMutableList()
        copy.isGameOver = this.isGameOver
        copy.winner = this.winner
        copy.isCheck = this.isCheck
        copy.isDraw = this.isDraw
        copy.variant = this.variant
        copy.whiteCheckCount = this.whiteCheckCount
        copy.blackCheckCount = this.blackCheckCount
        return copy
    }

    fun isSquareUnderAttack(square: Square, attackerColor: PieceColor): Boolean {
        for ((attackerSquare, piece) in board) {
            if (piece.color == attackerColor) {
                if (canPieceAttack(piece, attackerSquare, square)) {
                    return true
                }
            }
        }
        return false
    }

    fun canPieceAttack(piece: ChessPiece, from: Square, to: Square): Boolean {
        if (!to.isValid() || from == to) return false
        val rowDiff = to.row - from.row
        val colDiff = to.col - from.col

        return when (piece.type) {
            PieceType.PAWN -> {
                val direction = if (piece.color == PieceColor.WHITE) -1 else 1
                rowDiff == direction && abs(colDiff) == 1
            }
            PieceType.KNIGHT -> {
                (abs(rowDiff) == 2 && abs(colDiff) == 1) || (abs(rowDiff) == 1 && abs(colDiff) == 2)
            }
            PieceType.BISHOP -> {
                if (abs(rowDiff) != abs(colDiff)) return false
                isPathEmpty(from, to)
            }
            PieceType.ROOK -> {
                if (rowDiff != 0 && colDiff != 0) return false
                isPathEmpty(from, to)
            }
            PieceType.QUEEN -> {
                if (rowDiff == 0 || colDiff == 0) {
                    isPathEmpty(from, to)
                } else if (abs(rowDiff) == abs(colDiff)) {
                    isPathEmpty(from, to)
                } else {
                    false
                }
            }
            PieceType.KING -> {
                abs(rowDiff) <= 1 && abs(colDiff) <= 1
            }
        }
    }

    private fun isPathEmpty(from: Square, to: Square): Boolean {
        val rStep = if (to.row > from.row) 1 else if (to.row < from.row) -1 else 0
        val cStep = if (to.col > from.col) 1 else if (to.col < from.col) -1 else 0

        var currRow = from.row + rStep
        var currCol = from.col + cStep

        while (currRow != to.row || currCol != to.col) {
            if (board.containsKey(Square(currRow, currCol))) {
                return false
            }
            currRow += rStep
            currCol += cStep
        }
        return true
    }

    fun getKingSquare(color: PieceColor): Square? {
        return board.entries.firstOrNull { it.value.type == PieceType.KING && it.value.color == color }?.key
    }

    fun updateCheckStatus() {
        if (variant == ChessVariant.ANTICHESS) {
            isCheck = false
            return
        }
        val kingSquare = getKingSquare(activeColor)
        isCheck = if (kingSquare != null) {
            isSquareUnderAttack(kingSquare, activeColor.opponent())
        } else {
            false
        }
    }

    fun getLegalMovesForPiece(square: Square): List<ChessMove> {
        val piece = board[square] ?: return emptyList()
        if (piece.color != activeColor) return emptyList()

        if (variant == ChessVariant.ANTICHESS) {
            val allFriendlyPseudo = getAllPseudoLegalMoves(activeColor)
            val hasCaptures = allFriendlyPseudo.any { it.capturedPiece != null }

            val piecePseudo = getPseudoLegalMoves(square, piece)
            return if (hasCaptures) {
                piecePseudo.filter { it.capturedPiece != null }
            } else {
                piecePseudo
            }
        }

        val pseudoMoves = getPseudoLegalMoves(square, piece)
        return pseudoMoves.filter { isMoveLegal(it) }
    }

    private fun getAllPseudoLegalMoves(color: PieceColor): List<ChessMove> {
        val list = mutableListOf<ChessMove>()
        for ((sq, piece) in board) {
            if (piece.color == color) {
                list.addAll(getPseudoLegalMoves(sq, piece))
            }
        }
        return list
    }

    fun getPseudoLegalMoves(from: Square, piece: ChessPiece): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val direction = if (piece.color == PieceColor.WHITE) -1 else 1

        when (piece.type) {
            PieceType.PAWN -> {
                // 1 step forward
                val oneStep = Square(from.row + direction, from.col)
                if (oneStep.isValid() && !board.containsKey(oneStep)) {
                    val isPromotion = (piece.color == PieceColor.WHITE && oneStep.row == 0) ||
                            (piece.color == PieceColor.BLACK && oneStep.row == 7)
                    moves.add(
                        ChessMove(
                            from = from,
                            to = oneStep,
                            piece = piece,
                            isPromotion = isPromotion,
                            oldFromPieceHasMoved = piece.hasMoved,
                            oldEnPassantCol = enPassantCol,
                            oldWhiteChecks = whiteCheckCount,
                            oldBlackChecks = blackCheckCount
                        )
                    )

                    // 2 steps forward
                    val startingRow = if (piece.color == PieceColor.WHITE) 6 else 1
                    if (from.row == startingRow) {
                        val twoSteps = Square(from.row + 2 * direction, from.col)
                        if (twoSteps.isValid() && !board.containsKey(twoSteps)) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = twoSteps,
                                    piece = piece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        }
                    }
                }

                // Diagonal captures
                val captureCols = listOf(from.col - 1, from.col + 1)
                for (col in captureCols) {
                    val target = Square(from.row + direction, col)
                    if (target.isValid()) {
                        val targetPiece = board[target]
                        if (targetPiece != null && targetPiece.color != piece.color) {
                            val isPromotion = (piece.color == PieceColor.WHITE && target.row == 0) ||
                                    (piece.color == PieceColor.BLACK && target.row == 7)
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    capturedPiece = targetPiece,
                                    isPromotion = isPromotion,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        }
                    }
                }

                // En Passant captures
                val epRow = if (piece.color == PieceColor.WHITE) 3 else 4
                if (from.row == epRow && enPassantCol != null) {
                    for (col in captureCols) {
                        if (col == enPassantCol) {
                            val target = Square(from.row + direction, col)
                            val capturedPawnSquare = Square(from.row, col)
                            val capturedPawn = board[capturedPawnSquare]
                            if (target.isValid() && capturedPawn != null && capturedPawn.color != piece.color) {
                                moves.add(
                                    ChessMove(
                                        from = from,
                                        to = target,
                                        piece = piece,
                                        capturedPiece = capturedPawn,
                                        isEnPassant = true,
                                        capturedEnPassantSquare = capturedPawnSquare,
                                        oldFromPieceHasMoved = piece.hasMoved,
                                        oldEnPassantCol = enPassantCol,
                                        oldWhiteChecks = whiteCheckCount,
                                        oldBlackChecks = blackCheckCount
                                    )
                                )
                            }
                        }
                    }
                }
            }

            PieceType.KNIGHT -> {
                val offsets = listOf(
                    Pair(-2, -1), Pair(-2, 1), Pair(-1, -2), Pair(-1, 2),
                    Pair(1, -2), Pair(1, 2), Pair(2, -1), Pair(2, 1)
                )
                for (offset in offsets) {
                    val target = Square(from.row + offset.first, from.col + offset.second)
                    if (target.isValid()) {
                        val targetPiece = board[target]
                        if (targetPiece == null || targetPiece.color != piece.color) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    capturedPiece = targetPiece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        }
                    }
                }
            }

            PieceType.BISHOP -> {
                val searchDirs = listOf(Pair(-1, -1), Pair(-1, 1), Pair(1, -1), Pair(1, 1))
                for (dir in searchDirs) {
                    var mult = 1
                    while (true) {
                        val target = Square(from.row + dir.first * mult, from.col + dir.second * mult)
                        if (!target.isValid()) break
                        val targetPiece = board[target]
                        if (targetPiece == null) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        } else {
                            if (targetPiece.color != piece.color) {
                                moves.add(
                                    ChessMove(
                                        from = from,
                                        to = target,
                                        piece = piece,
                                        capturedPiece = targetPiece,
                                        oldFromPieceHasMoved = piece.hasMoved,
                                        oldEnPassantCol = enPassantCol,
                                        oldWhiteChecks = whiteCheckCount,
                                        oldBlackChecks = blackCheckCount
                                    )
                                )
                            }
                            break
                        }
                        mult++
                    }
                }
            }

            PieceType.ROOK -> {
                val searchDirs = listOf(Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1))
                for (dir in searchDirs) {
                    var mult = 1
                    while (true) {
                        val target = Square(from.row + dir.first * mult, from.col + dir.second * mult)
                        if (!target.isValid()) break
                        val targetPiece = board[target]
                        if (targetPiece == null) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        } else {
                            if (targetPiece.color != piece.color) {
                                moves.add(
                                    ChessMove(
                                        from = from,
                                        to = target,
                                        piece = piece,
                                        capturedPiece = targetPiece,
                                        oldFromPieceHasMoved = piece.hasMoved,
                                        oldEnPassantCol = enPassantCol,
                                        oldWhiteChecks = whiteCheckCount,
                                        oldBlackChecks = blackCheckCount
                                    )
                                )
                            }
                            break
                        }
                        mult++
                    }
                }
            }

            PieceType.QUEEN -> {
                val searchDirs = listOf(
                    Pair(-1, -1), Pair(-1, 1), Pair(1, -1), Pair(1, 1),
                    Pair(-1, 0), Pair(1, 0), Pair(0, -1), Pair(0, 1)
                )
                for (dir in searchDirs) {
                    var mult = 1
                    while (true) {
                        val target = Square(from.row + dir.first * mult, from.col + dir.second * mult)
                        if (!target.isValid()) break
                        val targetPiece = board[target]
                        if (targetPiece == null) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        } else {
                            if (targetPiece.color != piece.color) {
                                moves.add(
                                    ChessMove(
                                        from = from,
                                        to = target,
                                        piece = piece,
                                        capturedPiece = targetPiece,
                                        oldFromPieceHasMoved = piece.hasMoved,
                                        oldEnPassantCol = enPassantCol,
                                        oldWhiteChecks = whiteCheckCount,
                                        oldBlackChecks = blackCheckCount
                                    )
                                )
                            }
                            break
                        }
                        mult++
                    }
                }
            }

            PieceType.KING -> {
                val offsets = listOf(
                    Pair(-1, -1), Pair(-1, 0), Pair(-1, 1),
                    Pair(0, -1),             Pair(0, 1),
                    Pair(1, -1),  Pair(1, 0),  Pair(1, 1)
                )
                for (offset in offsets) {
                    val target = Square(from.row + offset.first, from.col + offset.second)
                    if (target.isValid()) {
                        val targetPiece = board[target]
                        if (targetPiece == null || targetPiece.color != piece.color) {
                            moves.add(
                                ChessMove(
                                    from = from,
                                    to = target,
                                    piece = piece,
                                    capturedPiece = targetPiece,
                                    oldFromPieceHasMoved = piece.hasMoved,
                                    oldEnPassantCol = enPassantCol,
                                    oldWhiteChecks = whiteCheckCount,
                                    oldBlackChecks = blackCheckCount
                                )
                            )
                        }
                    }
                }

                // Castling Options (Disabled in Fischer Random Chess960 and Antichess)
                if (variant == ChessVariant.STANDARD || variant == ChessVariant.KING_OF_THE_HILL || variant == ChessVariant.THREE_CHECK) {
                    if (!piece.hasMoved && !isCheck) {
                        val kingRow = if (piece.color == PieceColor.WHITE) 7 else 0

                        // 1. Kingside castling
                        val kingRookSquare = Square(kingRow, 7)
                        val rookRight = board[kingRookSquare]
                        if (rookRight != null && rookRight.type == PieceType.ROOK && !rookRight.hasMoved) {
                            val pathSquares = listOf(Square(kingRow, 5), Square(kingRow, 6))
                            val isPathClear = pathSquares.all { !board.containsKey(it) }
                            if (isPathClear) {
                                val noCheckAlongWay = pathSquares.all { !isSquareUnderAttack(it, piece.color.opponent()) }
                                if (noCheckAlongWay) {
                                    moves.add(
                                        ChessMove(
                                            from = from,
                                            to = Square(kingRow, 6),
                                            piece = piece,
                                            isCastlingKingSide = true,
                                            oldFromPieceHasMoved = piece.hasMoved,
                                            oldRookHasMoved = rookRight.hasMoved,
                                            oldEnPassantCol = enPassantCol,
                                            oldWhiteChecks = whiteCheckCount,
                                            oldBlackChecks = blackCheckCount
                                        )
                                    )
                                }
                            }
                        }

                        // 2. Queenside castling
                        val queenRookSquare = Square(kingRow, 0)
                        val rookLeft = board[queenRookSquare]
                        if (rookLeft != null && rookLeft.type == PieceType.ROOK && !rookLeft.hasMoved) {
                            val pathSquares = listOf(Square(kingRow, 1), Square(kingRow, 2), Square(kingRow, 3))
                            val isPathClear = pathSquares.all { !board.containsKey(it) }
                            if (isPathClear) {
                                val noCheckAlongWay = listOf(Square(kingRow, 2), Square(kingRow, 3)).all {
                                    !isSquareUnderAttack(it, piece.color.opponent())
                                }
                                if (noCheckAlongWay) {
                                    moves.add(
                                        ChessMove(
                                            from = from,
                                            to = Square(kingRow, 2),
                                            piece = piece,
                                            isCastlingQueenSide = true,
                                            oldFromPieceHasMoved = piece.hasMoved,
                                            oldRookHasMoved = rookLeft.hasMoved,
                                            oldEnPassantCol = enPassantCol,
                                            oldWhiteChecks = whiteCheckCount,
                                            oldBlackChecks = blackCheckCount
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        return moves
    }

    private fun isMoveLegal(move: ChessMove): Boolean {
        if (variant == ChessVariant.ANTICHESS) return true // King can be captured, no actual check constraint applies
        val result = executeMoveVirtual(move)
        val selfKingChecked = getKingSquare(move.piece.color)?.let { kingSq ->
            isSquareUnderAttack(kingSq, move.piece.color.opponent())
        } ?: false
        undoMoveVirtual(move, result)
        return !selfKingChecked
    }

    data class VirtualMoveResult(
        val capturedPosition: Square?,
        val capturedPiece: ChessPiece?,
        val oldBoard: Map<Square, ChessPiece>
    )

    private fun executeMoveVirtual(move: ChessMove): VirtualMoveResult {
        val oldBoardCopy = board.toMap()
        val mutableBoard = board.toMutableMap()

        mutableBoard.remove(move.from)

        if (move.capturedPiece != null) {
            val capturedSq = move.capturedEnPassantSquare ?: move.to
            mutableBoard.remove(capturedSq)
        }

        var updatedPiece = move.piece.copy(hasMoved = true)
        if (move.isPromotion) {
            updatedPiece = updatedPiece.copy(type = PieceType.QUEEN)
        }
        mutableBoard[move.to] = updatedPiece

        val row = if (move.piece.color == PieceColor.WHITE) 7 else 0
        if (move.isCastlingKingSide) {
            val oldRookSq = Square(row, 7)
            val newRookSq = Square(row, 5)
            val rook = mutableBoard.remove(oldRookSq)
            if (rook != null) {
                mutableBoard[newRookSq] = rook.copy(hasMoved = true)
            }
        } else if (move.isCastlingQueenSide) {
            val oldRookSq = Square(row, 0)
            val newRookSq = Square(row, 3)
            val rook = mutableBoard.remove(oldRookSq)
            if (rook != null) {
                mutableBoard[newRookSq] = rook.copy(hasMoved = true)
            }
        }

        board = mutableBoard
        return VirtualMoveResult(
            capturedPosition = move.capturedEnPassantSquare ?: (if (move.capturedPiece != null) move.to else null),
            capturedPiece = move.capturedPiece,
            oldBoard = oldBoardCopy
        )
    }

    private fun undoMoveVirtual(move: ChessMove, result: VirtualMoveResult) {
        board = result.oldBoard
    }

    fun getAllLegalMoves(color: PieceColor): List<ChessMove> {
        val legalMoves = mutableListOf<ChessMove>()
        for ((square, piece) in board) {
            if (piece.color == color) {
                legalMoves.addAll(getLegalMovesForPiece(square))
            }
        }
        return legalMoves
    }

    fun executeMove(move: ChessMove, promoteTo: PieceType = PieceType.QUEEN) {
        if (isGameOver) return

        val mutableBoard = board.toMutableMap()

        // 1. Remove from source
        mutableBoard.remove(move.from)

        // 2. Handle captures
        if (move.capturedPiece != null) {
            val capturedSq = move.capturedEnPassantSquare ?: move.to
            mutableBoard.remove(capturedSq)
            capturedPieces.add(move.capturedPiece)
        }

        // 3. Move Custom piece to target & update hasMoved
        var finalPiece = move.piece.copy(hasMoved = true)
        if (move.isPromotion) {
            finalPiece = finalPiece.copy(type = promoteTo)
        }
        mutableBoard[move.to] = finalPiece

        // 4. Move Rook for Castling
        val row = if (move.piece.color == PieceColor.WHITE) 7 else 0
        if (move.isCastlingKingSide) {
            val oldRookSq = Square(row, 7)
            val newRookSq = Square(row, 5)
            val rook = mutableBoard.remove(oldRookSq)
            if (rook != null) {
                mutableBoard[newRookSq] = rook.copy(hasMoved = true)
            }
        } else if (move.isCastlingQueenSide) {
            val oldRookSq = Square(row, 0)
            val newRookSq = Square(row, 3)
            val rook = mutableBoard.remove(oldRookSq)
            if (rook != null) {
                mutableBoard[newRookSq] = rook.copy(hasMoved = true)
            }
        }

        board = mutableBoard

        // 5. Update En Passant capability
        if (move.piece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            enPassantCol = move.to.col
        } else {
            enPassantCol = null
        }

        // 6. Record history
        moveHistory.add(move)

        // 7. Toggle turn
        activeColor = activeColor.opponent()

        // 8. Update check status (not relevant in Antichess)
        if (variant != ChessVariant.ANTICHESS) {
            updateCheckStatus()
        }

        // Increment Three-Check Counters
        if (variant == ChessVariant.THREE_CHECK && isCheck) {
            // Note: After activeColor is flipped, check is placed on the NEW active color, so the checker is opponent!
            if (activeColor == PieceColor.BLACK) {
                whiteCheckCount++
            } else {
                blackCheckCount++
            }
        }

        // 9. Evaluate ending rules
        evaluateGameEndConditions()
    }

    fun undoMove() {
        if (moveHistory.isEmpty()) return

        val lastMove = moveHistory.removeAt(moveHistory.size - 1)
        val mutableBoard = board.toMutableMap()

        // 1. Restore piece
        mutableBoard.remove(lastMove.to)
        mutableBoard[lastMove.from] = lastMove.piece.copy(hasMoved = lastMove.oldFromPieceHasMoved)

        // 2. Restore captured piece
        if (lastMove.capturedPiece != null) {
            val capturedSq = lastMove.capturedEnPassantSquare ?: lastMove.to
            mutableBoard[capturedSq] = lastMove.capturedPiece
            capturedPieces.removeAt(capturedPieces.size - 1)
        }

        // 3. Rollback Castling
        val row = if (lastMove.piece.color == PieceColor.WHITE) 7 else 0
        if (lastMove.isCastlingKingSide) {
            val oldRookSq = Square(row, 7)
            val newRookSq = Square(row, 5)
            val rook = mutableBoard.remove(newRookSq)
            if (rook != null) {
                mutableBoard[oldRookSq] = rook.copy(hasMoved = lastMove.oldRookHasMoved)
            }
        } else if (lastMove.isCastlingQueenSide) {
            val oldRookSq = Square(row, 0)
            val newRookSq = Square(row, 3)
            val rook = mutableBoard.remove(newRookSq)
            if (rook != null) {
                mutableBoard[oldRookSq] = rook.copy(hasMoved = lastMove.oldRookHasMoved)
            }
        }

        board = mutableBoard

        // 4. Restore settings
        activeColor = activeColor.opponent()
        enPassantCol = lastMove.oldEnPassantCol
        whiteCheckCount = lastMove.oldWhiteChecks
        blackCheckCount = lastMove.oldBlackChecks

        // 5. Recalculate status
        isGameOver = false
        winner = null
        isDraw = false
        if (variant != ChessVariant.ANTICHESS) {
            updateCheckStatus()
        }
    }

    private fun evaluateGameEndConditions() {
        // 1. King of the Hill center square race
        if (variant == ChessVariant.KING_OF_THE_HILL) {
            val centerSquares = setOf(Square(3, 3), Square(3, 4), Square(4, 3), Square(4, 4))
            for (color in PieceColor.values()) {
                val kingSq = getKingSquare(color)
                if (kingSq != null && centerSquares.contains(kingSq)) {
                    isGameOver = true
                    winner = color
                    return
                }
            }
        }

        // 2. Three Check limit
        if (variant == ChessVariant.THREE_CHECK) {
            if (whiteCheckCount >= 3) {
                isGameOver = true
                winner = PieceColor.WHITE
                return
            }
            if (blackCheckCount >= 3) {
                isGameOver = true
                winner = PieceColor.BLACK
                return
            }
        }

        // 3. Antichess piece extinction or stalemates
        if (variant == ChessVariant.ANTICHESS) {
            val whitePieces = board.values.filter { it.color == PieceColor.WHITE }
            val blackPieces = board.values.filter { it.color == PieceColor.BLACK }

            if (whitePieces.isEmpty()) {
                isGameOver = true
                winner = PieceColor.WHITE
                return
            }
            if (blackPieces.isEmpty()) {
                isGameOver = true
                winner = PieceColor.BLACK
                return
            }

            // If active player has no moves left: Stalemate! In Antichess, the stalemated active player WINS.
            val legalMoves = getAllLegalMoves(activeColor)
            if (legalMoves.isEmpty()) {
                isGameOver = true
                winner = activeColor
                return
            }
            return
        }

        // 4. Standard ending rule checks
        val legalMoves = getAllLegalMoves(activeColor)
        if (legalMoves.isEmpty()) {
            isGameOver = true
            if (isCheck) {
                winner = activeColor.opponent()
            } else {
                isDraw = true
            }
        } else if (isInsufficientMaterial()) {
            isGameOver = true
            isDraw = true
        }
    }

    private fun isInsufficientMaterial(): Boolean {
        if (board.size > 4) return false
        val activePieces = board.values.toList()

        if (activePieces.size == 2) return true

        if (activePieces.size == 3) {
            return activePieces.any { it.type == PieceType.BISHOP || it.type == PieceType.KNIGHT }
        }

        return false
    }
}
