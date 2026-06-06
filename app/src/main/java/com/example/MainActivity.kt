package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.chess.BoardTheme
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.ChessUiState
import com.example.chess.ChessViewModel
import com.example.chess.ChessVariant
import com.example.chess.Difficulty
import com.example.chess.GameMode
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.PlayerColorSelection
import com.example.chess.Square
import com.example.ui.theme.MyApplicationTheme
import kotlin.math.min

class MainActivity : ComponentActivity() {
    private val viewModel: ChessViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ChessGameApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun ChessGameApp(
    viewModel: ChessViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val isFlipped = state.gameMode == GameMode.VS_AI && state.actualPlayerColor == PieceColor.BLACK
    var showSettings by remember { mutableStateOf(false) }

    // Display gradient background depending on Selected Board Theme
    val bgThemeColor = Color(state.boardTheme.background)
    val gradBrush = Brush.verticalGradient(
        colors = listOf(
            bgThemeColor.copy(alpha = 0.92f),
            bgThemeColor
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradBrush)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant Top Header Bar
            HeaderBar(
                state = state,
                onSettingsClicked = { showSettings = true },
                onRestartClicked = { viewModel.startNewGame() },
                onUndoClicked = { viewModel.undoLastMove() }
            )

            // Direct Game Mode and Difficulty Selector controls on the main screen
            PlayControlsPanel(
                state = state,
                onModeSelected = { viewModel.updateGameMode(it) },
                onDifficultySelected = { viewModel.updateDifficulty(it) }
            )

            // Adaptive Main Panel (Fits Board and statistics cleanly)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                // Ensure layout handles tablets and mobile screens gracefully (Landscape vs Portrait)
                val isLandscape = maxWidth > maxHeight

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ChessBoardView(
                                state = state,
                                onSquareClicked = { viewModel.onSquareSelected(it) },
                                modifier = Modifier.aspectRatio(1f)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.8f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Dynamically choose top captured row depending on which side is at the top
                            val topCapturedPieces = if (isFlipped) {
                                state.capturedPieces.filter { it.color == PieceColor.BLACK } // Captured by White
                            } else {
                                state.capturedPieces.filter { it.color == PieceColor.WHITE } // Captured by Black
                            }
                            val topTitle = if (isFlipped) "Captured by White:" else "Captured by Black:"

                            CapturedPiecesRow(
                                pieces = topCapturedPieces,
                                title = topTitle,
                                accentColor = Color(state.boardTheme.accent)
                            )

                            StatusAndCapturedPanel(
                                state = state,
                                widthScale = true
                            )

                            // Dynamically choose bottom captured row depending on which side is at the bottom
                            val bottomCapturedPieces = if (isFlipped) {
                                state.capturedPieces.filter { it.color == PieceColor.WHITE } // Captured by Black
                            } else {
                                state.capturedPieces.filter { it.color == PieceColor.BLACK } // Captured by White
                            }
                            val bottomTitle = if (isFlipped) "Captured by Black:" else "Captured by White:"

                            CapturedPiecesRow(
                                pieces = bottomCapturedPieces,
                                title = bottomTitle,
                                accentColor = Color(state.boardTheme.accent)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Dynamically choose top captured row depending on which side is at the top
                        val topCapturedPieces = if (isFlipped) {
                            state.capturedPieces.filter { it.color == PieceColor.BLACK } // Captured by White
                        } else {
                            state.capturedPieces.filter { it.color == PieceColor.WHITE } // Captured by Black
                        }
                        val topTitle = if (isFlipped) "Captured by White:" else "Captured by Black:"

                        CapturedPiecesRow(
                            pieces = topCapturedPieces,
                            title = topTitle,
                            accentColor = Color(state.boardTheme.accent)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Unified Chess Board Card
                        Card(
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .aspectRatio(1f)
                                .shadow(12.dp, RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(state.boardTheme.darkSquare))
                        ) {
                            ChessBoardView(
                                state = state,
                                onSquareClicked = { viewModel.onSquareSelected(it) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Dynamically choose bottom captured row depending on which side is at the bottom
                        val bottomCapturedPieces = if (isFlipped) {
                            state.capturedPieces.filter { it.color == PieceColor.WHITE } // Captured by Black
                        } else {
                            state.capturedPieces.filter { it.color == PieceColor.BLACK } // Captured by White
                        }
                        val bottomTitle = if (isFlipped) "Captured by Black:" else "Captured by White:"

                        CapturedPiecesRow(
                            pieces = bottomCapturedPieces,
                            title = bottomTitle,
                            accentColor = Color(state.boardTheme.accent)
                        )

                        // Bottom Actions and status cards
                        StatusAndCapturedPanel(
                            state = state,
                            widthScale = false
                        )
                    }
                }
            }
        }

        // Action Overlay Alerts (Checkmate, Stalemate, Draw)
        AnimatedVisibility(
            visible = state.isGameOver,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.align(Alignment.Center)
        ) {
            GameOverOverlay(
                state = state,
                onRestart = { viewModel.startNewGame() }
            )
        }

        // Promotion selection dialog
        if (state.promotionPendingMove != null) {
            PromotionDialog(
                variant = state.variant,
                onPieceChosen = { viewModel.onPromotionSelected(it) },
                onCancelled = { viewModel.cancelPromotion() }
            )
        }

        // Dynamic Chess Settings Overlay Dialog
        if (showSettings) {
            SettingsDialog(
                state = state,
                onDismiss = { showSettings = false },
                onThemeSelected = { viewModel.updateTheme(it) },
                onModeSelected = { viewModel.updateGameMode(it) },
                onDifficultySelected = { viewModel.updateDifficulty(it) },
                onColorSelected = { viewModel.updatePlayerColorSelection(it) },
                onVariantSelected = { viewModel.updateVariant(it) },
                onSoundToggled = { viewModel.toggleSound() }
            )
        }
    }
}

@Composable
fun HeaderBar(
    state: ChessUiState,
    onSettingsClicked: () -> Unit,
    onRestartClicked: () -> Unit,
    onUndoClicked: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(state.boardTheme.darkSquare).copy(alpha = 0.25f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(state.boardTheme.lightSquare).copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Mode Details
            Column {
                Text(
                    text = if (state.variant != ChessVariant.STANDARD) "CHESS • ${state.variant.displayName.uppercase()}" else "CHESS",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = Color.White
                )
                Text(
                    text = when (state.gameMode) {
                        GameMode.LOCAL_MULTIPLAYER -> "👥 Local pass & play"
                        GameMode.VS_AI -> "🤖 CPU (${state.aiDifficulty.name.lowercase().replaceFirstChar { it.uppercase() }})"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(state.boardTheme.lightSquare)
                )
            }

            // AI/Turn Status Indicator
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                if (state.isAiThinking) {
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 0.4f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(650),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "alpha"
                    )

                    Row(
                        modifier = Modifier
                            .alpha(alpha)
                            .background(
                                Color(state.boardTheme.accent).copy(alpha = 0.25f),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(state.boardTheme.accent), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI is thinking...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                } else {
                    val activeLabel = if (state.gameMode == GameMode.VS_AI) {
                        if (state.activeColor == state.actualPlayerColor) "Your turn" else "Computer's turn"
                    } else {
                        "${state.activeColor.name.lowercase().replaceFirstChar { it.uppercase() }}'s turn"
                    }

                    val colorPill = if (state.activeColor == PieceColor.WHITE) Color.White else Color(0xFF1E293B)
                    val textPill = if (state.activeColor == PieceColor.WHITE) Color(0xFF1E293B) else Color.White

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(colorPill, RoundedCornerShape(20.dp))
                            .border(1.dp, Color(state.boardTheme.lightSquare).copy(0.3f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(textPill, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.variant == ChessVariant.THREE_CHECK) {
                                "$activeLabel (W:${state.whiteCheckCount}/3 B:${state.blackCheckCount}/3)"
                            } else {
                                activeLabel
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPill
                        )
                    }
                }
            }

            // Quick Controller Buttons (Undo, Restart, Settings)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndoClicked,
                    enabled = state.moveHistory.isNotEmpty() && !state.isAiThinking,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("undo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close, // Cancel symbol for back operations
                        contentDescription = "Undo Move",
                        tint = if (state.moveHistory.isNotEmpty()) Color.White else Color.White.copy(0.3f)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onRestartClicked,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("restart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart Game",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onSettingsClicked,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ChessBoardView(
    state: ChessUiState,
    onSquareClicked: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    // If VS AI and Player is BLACK, flip the board vertically/horizontally
    val isFlipped = state.gameMode == GameMode.VS_AI && state.actualPlayerColor == PieceColor.BLACK

    val boardBg = Color(state.boardTheme.background)

    Column(
        modifier = modifier
            .background(boardBg)
            .border(4.dp, Color(state.boardTheme.darkSquare).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
    ) {
        val rowRange = if (isFlipped) 7 downTo 0 else 0..7
        val colRange = if (isFlipped) 7 downTo 0 else 0..7

        for (row in rowRange) {
            Row(modifier = Modifier.weight(1f)) {
                for (col in colRange) {
                    val square = Square(row, col)
                    val piece = state.board[square]

                    val isLightSquare = (row + col) % 2 != 0
                    val baseSquareColor = if (isLightSquare) {
                        Color(state.boardTheme.lightSquare)
                    } else {
                        Color(state.boardTheme.darkSquare)
                    }

                    // Calculate highlighted attributes
                    val isSelected = state.selectedSquare == square
                    val isHighlightedCandidate = state.highlightedSquares.contains(square)
                    val isLastMoveSquare = state.lastMove?.let { it.from == square || it.to == square } ?: false

                    val drawColor = when {
                        isSelected -> baseSquareColor.overlay(Color(state.boardTheme.selectedColor))
                        isLastMoveSquare -> baseSquareColor.overlay(Color(state.boardTheme.lastMoveHighlight))
                        else -> baseSquareColor
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(drawColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSquareClicked(square)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Drawing Algebraic Files and Ranks inside the margin squares
                        // Let's draw files (A-H) along bottom row of the screen
                        val isBottomScreenRow = row == (if (isFlipped) 0 else 7)
                        val isLeftScreenCol = col == (if (isFlipped) 7 else 0)

                        if (isBottomScreenRow) {
                            Text(
                                text = getFileChar(col),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = (if (isLightSquare) Color(state.boardTheme.darkSquare) else Color(state.boardTheme.lightSquare)).copy(0.7f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 2.dp, end = 4.dp)
                            )
                        }

                        if (isLeftScreenCol) {
                            Text(
                                text = (8 - row).toString(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = (if (isLightSquare) Color(state.boardTheme.darkSquare) else Color(state.boardTheme.lightSquare)).copy(0.7f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 2.dp, start = 4.dp)
                            )
                        }

                        // Valid Move Indicator dot/ring
                        if (isHighlightedCandidate) {
                            val dotColor = Color(state.boardTheme.validMoveColor)
                            if (piece == null) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(dotColor.copy(alpha = 0.7f), CircleShape)
                                )
                            } else {
                                // Draw elegant targeting ring around the piece
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .border(3.dp, dotColor.copy(alpha = 0.8f), CircleShape)
                                )
                            }
                        }

                        // Piece display
                        if (piece != null) {
                            ChessPieceView(piece = piece)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChessPieceView(
    piece: ChessPiece,
    modifier: Modifier = Modifier,
    baseFontSize: Int = 34
) {
    val glyph = when (piece.type) {
        PieceType.PAWN -> "♟"
        PieceType.KNIGHT -> "♞"
        PieceType.BISHOP -> "♝"
        PieceType.ROOK -> "♜"
        PieceType.QUEEN -> "♛"
        PieceType.KING -> "♚"
    }

    val shadowSize = (baseFontSize * 1.15f).sp
    val outlineSize = (baseFontSize * 1.09f).sp
    val coreSize = (baseFontSize * 0.97f).sp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        // Subtle piece-shadow support
        Text(
            text = glyph,
            color = if (piece.color == PieceColor.WHITE) Color(0x77000000) else Color(0x99000000),
            fontSize = shadowSize,
            modifier = Modifier.padding(top = (baseFontSize * 0.09f).dp, start = (baseFontSize * 0.03f).dp)
        )

        // Outer Contour/Glow Outline (Darn fine look)
        Text(
            text = glyph,
            color = if (piece.color == PieceColor.WHITE) Color(0xFF1A1A1A) else Color(0xFFECEFF1),
            fontSize = outlineSize,
            style = androidx.compose.ui.text.TextStyle(
                shadow = Shadow(
                    color = Color.Black.copy(0.5f),
                    offset = Offset(0f, 2f),
                    blurRadius = 6f
                )
            )
        )

        // Inner Core Glow fill
        Text(
            text = glyph,
            color = if (piece.color == PieceColor.WHITE) Color(0xFFF8FAFC) else Color(0xFF1E293B),
            fontSize = coreSize
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapturedPiecesRow(
    pieces: List<ChessPiece>,
    title: String,
    accentColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(0.6f)
            )

            // Gather and count captured elements
            if (pieces.isEmpty()) {
                Text(
                    text = "None yet",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.padding(end = 4.dp)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    maxItemsInEachRow = 12
                ) {
                    val grouped = pieces.groupBy { it.type }.toList().sortedBy { it.first.value }
                    for ((type, items) in grouped) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChessPieceView(
                                piece = items.first(),
                                modifier = Modifier.size(20.dp),
                                baseFontSize = 18
                            )
                            if (items.size > 1) {
                                Text(
                                    text = "×${items.size}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(start = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusAndCapturedPanel(
    state: ChessUiState,
    widthScale: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Red Pulsating check dialog if current turn in check
        if (state.isCheck && !state.isGameOver) {
            val checkAnimTransition = rememberInfiniteTransition("checkPulse")
            val checkAlpha by checkAnimTransition.animateFloat(
                initialValue = 0.4f,
                targetValue = 0.95f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "checkAlpha"
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD32F2F).copy(alpha = checkAlpha)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth(if (widthScale) 0.8f else 1f)
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Warning Check",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "⚠️ KING IN CHECK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Display recent moves layout log
        MoveHistoryCard(state = state)
    }
}

@Composable
fun MoveHistoryCard(
    state: ChessUiState
) {
    val scrollState = rememberLazyListState()

    // Smooth scroll to the end whenever the move history expands
    LaunchedEffect(state.moveHistory.size) {
        if (state.moveHistory.isNotEmpty()) {
            scrollState.animateScrollToItem(state.moveHistory.size - 1)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .border(BorderStroke(1.dp, Color.White.copy(0.05f)), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Text(
                text = "MOVE HISTORY (${state.moveHistory.size} total)",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(0.5f),
                modifier = Modifier.padding(bottom = 3.dp)
            )

            if (state.moveHistory.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Text(
                        text = "First move is up. White opens.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(0.35f)
                    )
                }
            } else {
                LazyColumn(
                    state = scrollState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val pairedHistory = state.moveHistory.chunked(2)
                    itemsIndexed(pairedHistory) { index, couplet ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(state.boardTheme.accent),
                                modifier = Modifier.width(24.dp)
                            )

                            // White Move
                            val moveWhite = couplet.firstOrNull()
                            Text(
                                text = moveWhite?.let { getAlgebraicNotation(it) } ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            // Black Move
                            val moveBlack = if (couplet.size > 1) couplet[1] else null
                            Text(
                                text = moveBlack?.let { getAlgebraicNotation(it) } ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(0.8f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    state: ChessUiState,
    onRestart: () -> Unit
) {
    Dialog(onDismissRequest = { /* Game over cannot dismiss */ }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .shadow(16.dp, RoundedCornerShape(20.dp)),
            border = BorderStroke(2.dp, Color(state.boardTheme.accent))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Victory Trophy",
                    tint = Color(0xFFF5B041),
                    modifier = Modifier.size(54.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                val winner = state.winner
                val announcementTitle = when {
                    winner == PieceColor.WHITE -> "WHITE VICTORIOUS!"
                    winner == PieceColor.BLACK -> "BLACK VICTORIOUS!"
                    else -> "STALEMATE DRAW"
                }

                val descText = when {
                    winner != null -> {
                        val winType = if (state.isCheck) "Checkmate!" else "Resignation!"
                        "The matches concluded. Victory belongs to ${winner.name} via $winType"
                    }
                    else -> "No valid legal moves remaining. Board resulted in an official Draw."
                }

                Text(
                    text = announcementTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = descText,
                    fontSize = 12.sp,
                    color = Color.White.copy(0.7f),
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(state.boardTheme.accent)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("end_restart_button")
                ) {
                    Text(
                        text = "Play Again",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun PromotionDialog(
    variant: ChessVariant = ChessVariant.STANDARD,
    onPieceChosen: (PieceType) -> Unit,
    onCancelled: () -> Unit
) {
    Dialog(onDismissRequest = onCancelled) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .width(280.dp)
                .shadow(12.dp, RoundedCornerShape(16.dp)),
            border = BorderStroke(1.dp, Color.White.copy(0.1f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pawn Promotion",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "Pick the chess figure to promote your pawn:",
                    fontSize = 11.sp,
                    color = Color.White.copy(0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                val optionPieces = mutableListOf(
                    Pair(PieceType.QUEEN, "♕ Queen"),
                    Pair(PieceType.ROOK, "♖ Rook"),
                    Pair(PieceType.BISHOP, "♗ Bishop"),
                    Pair(PieceType.KNIGHT, "♘ Knight")
                )
                if (variant == ChessVariant.ANTICHESS) {
                    optionPieces.add(Pair(PieceType.KING, "♔ King"))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for ((type, label) in optionPieces) {
                        Button(
                            onClick = { onPieceChosen(type) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.06f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = onCancelled
                ) {
                    Text(
                        text = "Cancel Move",
                        color = Color.White.copy(0.5f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    state: ChessUiState,
    onDismiss: () -> Unit,
    onThemeSelected: (BoardTheme) -> Unit,
    onModeSelected: (GameMode) -> Unit,
    onDifficultySelected: (Difficulty) -> Unit,
    onColorSelected: (PlayerColorSelection) -> Unit,
    onVariantSelected: (ChessVariant) -> Unit,
    onSoundToggled: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A21)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            border = BorderStroke(1.dp, Color(state.boardTheme.accent).copy(0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Settings Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Preferences",
                            tint = Color(state.boardTheme.accent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chess Preferences",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close settings Dialog",
                            tint = Color.White.copy(0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Setting Sections
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Chess Variant Choice
                    item {
                        SettingSectionHeader(title = "CHESS VARIANT RULESET")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (v in ChessVariant.values()) {
                                val isSelected = state.variant == v
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color.White.copy(0.08f) else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (isSelected) Color(state.boardTheme.accent) else Color.White.copy(0.05f)
                                            ),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onVariantSelected(v) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.5f)) {
                                        Text(
                                            text = v.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = v.description,
                                            fontSize = 9.sp,
                                            color = Color.White.copy(0.5f)
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Active variant",
                                            tint = Color(state.boardTheme.accent),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Player Choice Color (Only visible if Game Mode is VS AI)
                    if (state.gameMode == GameMode.VS_AI) {
                        item {
                            SettingSectionHeader(title = "PLAY AS SIDE")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val choices = listOf(
                                    Pair(PlayerColorSelection.WHITE, "♔ White"),
                                    Pair(PlayerColorSelection.BLACK, "♚ Black"),
                                    Pair(PlayerColorSelection.RANDOM, "🔀 Random")
                                )

                                for ((choice, label) in choices) {
                                    val isSelected = state.playerColorSelection == choice
                                    Button(
                                        onClick = { onColorSelected(choice) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) Color(state.boardTheme.accent) else Color.White.copy(0.06f)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else Color.White.copy(0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Board Color Themes
                    item {
                        SettingSectionHeader(title = "CHESSBOARD WOOD & METALS")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (theme in BoardTheme.values()) {
                                val isSelected = state.boardTheme == theme
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color.White.copy(0.08f) else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (isSelected) Color(theme.accent) else Color.White.copy(0.05f)
                                            ),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onThemeSelected(theme) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = theme.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Aesthetic themes selection",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(0.5f)
                                        )
                                    }

                                    // Render a tiny miniature 2x2 board demo
                                    Row(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .background(Color(theme.lightSquare))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .background(Color(theme.darkSquare))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .background(Color(theme.darkSquare))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .background(Color(theme.lightSquare))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Audio preferences section
                    item {
                        SettingSectionHeader(title = "AUDIO & SOUND EFFECTS")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(0.04f), RoundedCornerShape(12.dp))
                                .border(BorderStroke(1.dp, Color.White.copy(0.05f)), RoundedCornerShape(12.dp))
                                .clickable { onSoundToggled() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Chess Sound Effects",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (state.soundEnabled) "Interactive Audio Plays (ON)" else "Interactive Audio Muted (OFF)",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(0.5f)
                                )
                            }
                            Switch(
                                checked = state.soundEnabled,
                                onCheckedChange = { onSoundToggled() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(state.boardTheme.accent),
                                    uncheckedThumbColor = Color.White.copy(0.4f),
                                    uncheckedTrackColor = Color.White.copy(0.1f)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Affirmation Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(state.boardTheme.accent)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Accept Choices",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White.copy(alpha = 0.5f),
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

// Algebraic file coordinates conversion helper
private fun getFileChar(col: Int): String {
    return ('a' + col).toString()
}

// Algebraic notations generator
private fun getAlgebraicNotation(move: ChessMove): String {
    val pieceLetter = when (move.piece.type) {
        PieceType.PAWN -> ""
        PieceType.KNIGHT -> "N"
        PieceType.BISHOP -> "B"
        PieceType.ROOK -> "R"
        PieceType.QUEEN -> "Q"
        PieceType.KING -> "K"
    }

    val isCaptureSign = if (move.capturedPiece != null) {
        if (move.piece.type == PieceType.PAWN) "${getFileChar(move.from.col)}x" else "x"
    } else ""

    val targetSquare = "${getFileChar(move.to.col)}${move.to.row + 1}"

    val specialAcc = when {
        move.isCastlingKingSide -> "o-o"
        move.isCastlingQueenSide -> "o-o-o"
        else -> ""
    }

    if (specialAcc.isNotEmpty()) return specialAcc

    val promotionTag = if (move.isPromotion) "=Q" else ""

    return "$pieceLetter$isCaptureSign$targetSquare$promotionTag"
}

// Quick custom extension for color tint overlapping (simulates color additions brilliantly)
private fun Color.overlay(overlayColor: Color): Color {
    val alphaFactor = overlayColor.alpha
    val invAlpha = 1f - alphaFactor
    return Color(
        red = this.red * invAlpha + overlayColor.red * alphaFactor,
        green = this.green * invAlpha + overlayColor.green * alphaFactor,
        blue = this.blue * invAlpha + overlayColor.blue * alphaFactor,
        alpha = 1f
    )
}

@Composable
fun PlayControlsPanel(
    state: ChessUiState,
    onModeSelected: (GameMode) -> Unit,
    onDifficultySelected: (Difficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(state.boardTheme.darkSquare).copy(alpha = 0.15f)),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(state.boardTheme.lightSquare).copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left selection: Mode
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1.1f)
            ) {
                val optionModes = listOf(
                    Pair(GameMode.VS_AI, "🤖 AI"),
                    Pair(GameMode.LOCAL_MULTIPLAYER, "👥 Pass/Play")
                )
                for ((mode, name) in optionModes) {
                    val isSelected = state.gameMode == mode
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) Color(state.boardTheme.accent) else Color.White.copy(0.06f),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color.White.copy(0.2f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onModeSelected(mode) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else Color.White.copy(0.7f)
                        )
                    }
                }
            }

            // Vertical divider if VS_AI
            if (state.gameMode == GameMode.VS_AI) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp)
                        .background(Color.White.copy(0.12f))
                        .padding(horizontal = 4.dp)
                )

                // Right selection: Difficulty
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1.0f)
                ) {
                    for (dif in Difficulty.values()) {
                        val isSelected = state.aiDifficulty == dif
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (isSelected) Color(state.boardTheme.accent) else Color.White.copy(0.06f),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) Color.White.copy(0.2f) else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onDifficultySelected(dif) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dif.name.lowercase().replaceFirstChar { it.uppercase() },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color.White.copy(0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
