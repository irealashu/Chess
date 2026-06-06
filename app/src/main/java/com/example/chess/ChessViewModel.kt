package com.example.chess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GameMode {
    LOCAL_MULTIPLAYER,
    VS_AI
}

enum class PlayerColorSelection {
    WHITE, BLACK, RANDOM
}

enum class BoardTheme(
    val displayName: String,
    val lightSquare: Long,
    val darkSquare: Long,
    val selectedColor: Long,
    val validMoveColor: Long,
    val lastMoveHighlight: Long,
    val background: Long,
    val accent: Long
) {
    CLASSIC_WOOD(
        displayName = "Walnut Ivory",
        lightSquare = 0xFFF1D9B5,
        darkSquare = 0xFFB58863,
        selectedColor = 0xAA7FB3D5,
        validMoveColor = 0x885D6D7E,
        lastMoveHighlight = 0x66F1C40F,
        background = 0xFF1E140C,
        accent = 0xFFD35400
    ),
    MIDNIGHT_CYBER(
        displayName = "Midnight Cyber",
        lightSquare = 0xFF243B55,
        darkSquare = 0xFF141E30,
        selectedColor = 0xCC00FFCC,
        validMoveColor = 0xCCFF007F,
        lastMoveHighlight = 0x8800FFCC,
        background = 0xFF0B0F19,
        accent = 0xFF00FFCC
    ),
    ROYAL_EMERALD(
        displayName = "Royal Emerald",
        lightSquare = 0xFFECECD7,
        darkSquare = 0xFF739552,
        selectedColor = 0xAAECB280,
        validMoveColor = 0x8834495E,
        lastMoveHighlight = 0x66F39C12,
        background = 0xFF131F10,
        accent = 0xFF2ECC71
    ),
    MINIMAL_SLATE(
        displayName = "Nordic Slate",
        lightSquare = 0xFFECEFF1,
        darkSquare = 0xFF78909C,
        selectedColor = 0xAA90CAF9,
        validMoveColor = 0x8837474F,
        lastMoveHighlight = 0x55FBC02D,
        background = 0xFF1A2226,
        accent = 0xFF90A4AE
    )
}

data class ChessUiState(
    var board: Map<Square, ChessPiece> = emptyMap(),
    var activeColor: PieceColor = PieceColor.WHITE,
    var enPassantCol: Int? = null,
    var selectedSquare: Square? = null,
    var highlightedSquares: List<Square> = emptyList(),
    var lastMove: ChessMove? = null,
    var isCheck: Boolean = false,
    var isGameOver: Boolean = false,
    var isDraw: Boolean = false,
    var winner: PieceColor? = null,
    var capturedPieces: List<ChessPiece> = emptyList(),
    var isAiThinking: Boolean = false,
    var moveHistory: List<ChessMove> = emptyList(),

    // Settings / Preferences
    var boardTheme: BoardTheme = BoardTheme.CLASSIC_WOOD,
    var gameMode: GameMode = GameMode.VS_AI,
    var aiDifficulty: Difficulty = Difficulty.MEDIUM,
    var playerColorSelection: PlayerColorSelection = PlayerColorSelection.WHITE,
    var actualPlayerColor: PieceColor = PieceColor.WHITE, // For VS AI, which color is physical player (WHITE or BLACK)
    var variant: ChessVariant = ChessVariant.STANDARD,
    var whiteCheckCount: Int = 0,
    var blackCheckCount: Int = 0,
    var soundEnabled: Boolean = true,

    // Promotion Dialog Status
    var promotionPendingMove: ChessMove? = null
)

class ChessViewModel : ViewModel() {
    private val chessBoard = ChessBoard()

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    init {
        startNewGame()
    }

    fun startNewGame() {
        chessBoard.resetBoard(_uiState.value.variant)

        // Distribute colors for AI mode
        val actualColor = when (_uiState.value.playerColorSelection) {
            PlayerColorSelection.WHITE -> PieceColor.WHITE
            PlayerColorSelection.BLACK -> PieceColor.BLACK
            PlayerColorSelection.RANDOM -> if (Math.random() < 0.5) PieceColor.WHITE else PieceColor.BLACK
        }

        _uiState.update { currentState ->
            currentState.copy(
                board = chessBoard.board,
                activeColor = chessBoard.activeColor,
                enPassantCol = chessBoard.enPassantCol,
                selectedSquare = null,
                highlightedSquares = emptyList(),
                lastMove = null,
                isCheck = chessBoard.isCheck,
                isGameOver = chessBoard.isGameOver,
                isDraw = chessBoard.isDraw,
                winner = chessBoard.winner,
                capturedPieces = chessBoard.capturedPieces.toList(),
                isAiThinking = false,
                moveHistory = chessBoard.moveHistory.toList(),
                actualPlayerColor = actualColor,
                promotionPendingMove = null,
                whiteCheckCount = chessBoard.whiteCheckCount,
                blackCheckCount = chessBoard.blackCheckCount
            )
        }

        triggerAiIfRequired()
    }

    fun onSquareSelected(square: Square) {
        val state = _uiState.value
        if (state.isGameOver || state.isAiThinking) return

        // If playing AI, block if it is not player's turn
        if (state.gameMode == GameMode.VS_AI && state.activeColor != state.actualPlayerColor) {
            return
        }

        val selectedSquare = state.selectedSquare
        val pieceOnSquare = state.board[square]

        if (selectedSquare == null) {
            // First click: select a piece of current turn color
            if (pieceOnSquare != null && pieceOnSquare.color == state.activeColor) {
                val legalMoves = chessBoard.getLegalMovesForPiece(square)
                _uiState.update {
                    it.copy(
                        selectedSquare = square,
                        highlightedSquares = legalMoves.map { move -> move.to }
                    )
                }
            }
        } else {
            // Second click: attempt to execute a move
            if (square == selectedSquare) {
                // Clicking same square deselects
                clearSelection()
            } else {
                val legalMoves = chessBoard.getLegalMovesForPiece(selectedSquare)
                val targetMove = legalMoves.firstOrNull { it.to == square }

                if (targetMove != null) {
                    if (targetMove.isPromotion) {
                        // Show promotion choice selector and hold progress
                        _uiState.update { it.copy(promotionPendingMove = targetMove) }
                    } else {
                        executeUserMove(targetMove)
                    }
                } else if (pieceOnSquare != null && pieceOnSquare.color == state.activeColor) {
                    // Quick select another of player's own pieces
                    val freshMoves = chessBoard.getLegalMovesForPiece(square)
                    _uiState.update {
                        it.copy(
                            selectedSquare = square,
                            highlightedSquares = freshMoves.map { m -> m.to }
                        )
                    }
                } else {
                    // Clicked on a random/invalid square, clear selection
                    if (state.soundEnabled) {
                        ChessSoundManager.playSound(ChessSoundManager.SoundType.ERROR)
                    }
                    clearSelection()
                }
            }
        }
    }

    private fun executeUserMove(move: ChessMove, promoteTo: PieceType = PieceType.QUEEN) {
        chessBoard.executeMove(move, promoteTo)
        updateGameBoardState(lastExecutedMove = move)
        clearSelection()

        // Wait brief instant and trigger AI if game mode says CPU turn is up
        triggerAiIfRequired()
    }

    fun onPromotionSelected(promoteTo: PieceType) {
        val pending = _uiState.value.promotionPendingMove ?: return
        _uiState.update { it.copy(promotionPendingMove = null) }
        executeUserMove(pending, promoteTo)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(promotionPendingMove = null) }
        clearSelection()
    }

    fun undoLastMove() {
        if (_uiState.value.isAiThinking) return

        // In VS AI mode, undoing should revert BOTH the AI's move AND the player's last move, so the board yields back to player's turn!
        if (_uiState.value.gameMode == GameMode.VS_AI) {
            if (chessBoard.moveHistory.size >= 2) {
                chessBoard.undoMove() // Undo AI move
                chessBoard.undoMove() // Undo Player move
            } else if (chessBoard.moveHistory.size == 1 && chessBoard.activeColor == _uiState.value.actualPlayerColor) {
                // AI hasn't moved yet or player started, just undo 1
                chessBoard.undoMove()
            }
        } else {
            // Local multiplayer, just reverse once
            if (chessBoard.moveHistory.isNotEmpty()) {
                chessBoard.undoMove()
            }
        }

        val lastMove = chessBoard.moveHistory.lastOrNull()
        updateGameBoardState(lastExecutedMove = lastMove, isUndo = true)
        clearSelection()
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun updateTheme(theme: BoardTheme) {
        _uiState.update { it.copy(boardTheme = theme) }
    }

    fun updateGameMode(mode: GameMode) {
        _uiState.update { it.copy(gameMode = mode) }
        startNewGame()
    }

    fun updateDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(aiDifficulty = difficulty) }
    }

    fun updatePlayerColorSelection(selection: PlayerColorSelection) {
        _uiState.update { it.copy(playerColorSelection = selection) }
        startNewGame()
    }

    private fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedSquare = null,
                highlightedSquares = emptyList()
            )
        }
    }

    fun updateVariant(variant: ChessVariant) {
        _uiState.update { it.copy(variant = variant) }
        startNewGame()
    }

    private fun updateGameBoardState(lastExecutedMove: ChessMove?, isUndo: Boolean = false) {
        _uiState.update { currentState ->
            currentState.copy(
                board = chessBoard.board,
                activeColor = chessBoard.activeColor,
                enPassantCol = chessBoard.enPassantCol,
                lastMove = lastExecutedMove,
                isCheck = chessBoard.isCheck,
                isGameOver = chessBoard.isGameOver,
                isDraw = chessBoard.isDraw,
                winner = chessBoard.winner,
                capturedPieces = chessBoard.capturedPieces.toList(),
                moveHistory = chessBoard.moveHistory.toList(),
                whiteCheckCount = chessBoard.whiteCheckCount,
                blackCheckCount = chessBoard.blackCheckCount
            )
        }

        if (_uiState.value.soundEnabled) {
            val state = _uiState.value
            when {
                state.isGameOver -> {
                    ChessSoundManager.playSound(ChessSoundManager.SoundType.GAME_OVER)
                }
                isUndo -> {
                    ChessSoundManager.playSound(ChessSoundManager.SoundType.UNDO)
                }
                state.isCheck -> {
                    ChessSoundManager.playSound(ChessSoundManager.SoundType.CHECK)
                }
                lastExecutedMove != null -> {
                    if (lastExecutedMove.capturedPiece != null || lastExecutedMove.isEnPassant) {
                        ChessSoundManager.playSound(ChessSoundManager.SoundType.CAPTURE)
                    } else {
                        ChessSoundManager.playSound(ChessSoundManager.SoundType.MOVE)
                    }
                }
            }
        }
    }

    private fun triggerAiIfRequired() {
        val state = _uiState.value
        if (state.isGameOver) return

        if (state.gameMode == GameMode.VS_AI && state.activeColor != state.actualPlayerColor) {
            viewModelScope.launch {
                _uiState.update { it.copy(isAiThinking = true) }

                // Non-blocking computation offloaded to Dispatchers.Default
                val resultMove = withContext(Dispatchers.Default) {
                    val boardClone = chessBoard.clone()
                    // Minimum visual delay to make it feel organic
                    val start = System.currentTimeMillis()
                    val best = ChessAI.getBestMove(boardClone, state.aiDifficulty)
                    val elapsed = System.currentTimeMillis() - start
                    if (elapsed < 800) {
                        delay(800 - elapsed)
                    }
                    best
                }

                if (resultMove != null) {
                    chessBoard.executeMove(resultMove)
                    updateGameBoardState(lastExecutedMove = resultMove)
                }

                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }
}
