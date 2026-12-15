package dev.kichess

import android.os.Bundle
import android.content.Intent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.os.Build
import dev.kichess.overlay.FloatingOverlayService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import dev.kichess.engine.EngineAnalysis
import dev.kichess.engine.EvaluationFormatter
import dev.kichess.engine.FenPosition
import dev.kichess.engine.MoveReviewClassifier
import dev.kichess.engine.MoveReviewResult
import dev.kichess.engine.SideToMove
import dev.kichess.engine.StockfishRuntime
import dev.kichess.engine.UciEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val START_FEN =
    "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9BCB8D))) {
                KiChessHome()
            }
        }
    }
}

@Composable
private fun KiChessHome() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val cropPreferences = remember {
        context.getSharedPreferences("board_crop_preferences", Context.MODE_PRIVATE)
    }
    var screenshotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cropRect by remember {
        mutableStateOf(
            BoardCropRect(
                cropPreferences.getFloat("left", 0.08f),
                cropPreferences.getFloat("top", 0.08f),
                cropPreferences.getFloat("right", 0.92f),
                cropPreferences.getFloat("bottom", 0.92f)
            ).clamped()
        )
    }
    var cropSaved by remember { mutableStateOf(cropPreferences.getBoolean("saved", false)) }
    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
                    }.getOrNull()
                }
                screenshotBitmap = loaded
                cropSaved = false
                cropRect = BoardCropRect(0.08f, 0.08f, 0.92f, 0.92f)
            }
        }
    }
    var engine by remember { mutableStateOf<UciEngine?>(null) }
    var engineStatus by remember { mutableStateOf("Loading Stockfish 19…") }
    var isAnalyzing by remember { mutableStateOf(false) }
    var analysis by remember { mutableStateOf<EngineAnalysis?>(null) }
    var opponentReply by remember { mutableStateOf<String?>(null) }
    var moveReview by remember { mutableStateOf<MoveReviewResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fenInput by remember { mutableStateOf(START_FEN) }
    var playedMoveInput by remember { mutableStateOf("") }
    var activeFen by remember { mutableStateOf(START_FEN) }
    var activeSide by remember { mutableStateOf(SideToMove.WHITE) }
    var analysisDepth by remember { mutableIntStateOf(16) }
    var multiPvCount by remember { mutableIntStateOf(3) }
    var stopRequested by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val created = runCatching { StockfishRuntime.createEngine(context) }
        if (created.isFailure) {
            engineStatus = "Engine unavailable"
            errorMessage = created.exceptionOrNull()?.message
        } else {
            val instance = created.getOrThrow()
            val started = instance.start()
            if (started.isSuccess) {
                engine = instance
                engineStatus = "Stockfish 19 ready"
            } else {
                engineStatus = "Engine failed to start"
                errorMessage = started.exceptionOrNull()?.message
            }
        }
    }

    DisposableEffect(engine) {
        onDispose {
            engine?.let { closingEngine ->
                // Use an independent IO scope because the composition scope is
                // cancelled as this screen is disposed.
                CoroutineScope(Dispatchers.IO).launch {
                    closingEngine.stop()
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF101512)) {
        Column(
            Modifier.fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("KiChess", fontSize = 28.sp, color = Color(0xFFF0F3EF))
                    Text(
                        "STOCKFISH ANALYSIS",
                        fontSize = 10.sp,
                        color = Color(0xFF91A096),
                        letterSpacing = 2.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        engineStatus,
                        fontSize = 10.sp,
                        color = if (engine != null) Color(0xFFB8D6AA) else Color(0xFFE0B77D)
                    )
                    TextButton(
                        onClick = {
                            if (!Settings.canDrawOverlays(context)) {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            } else {
                                val intent = Intent(context, FloatingOverlayService::class.java)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text("Enable floating", fontSize = 11.sp)
                    }
                }
            }

            BoardScreenshotReviewCard(
                bitmap = screenshotBitmap,
                cropRect = cropRect,
                cropSaved = cropSaved,
                onPickScreenshot = { screenshotPicker.launch("image/*") },
                onCropChanged = {
                    cropRect = it
                    cropSaved = false
                },
                onSaveCrop = {
                    cropPreferences.edit()
                        .putFloat("left", cropRect.left)
                        .putFloat("top", cropRect.top)
                        .putFloat("right", cropRect.right)
                        .putFloat("bottom", cropRect.bottom)
                        .putBoolean("saved", true)
                        .apply()
                    cropSaved = true
                }
            )

            ChessBoard(
                fen = activeFen,
                bestMove = analysis?.bestMove?.move,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF1A211D), RoundedCornerShape(14.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("Analysis settings", color = Color.White, fontSize = 14.sp)
                Text("Search depth", color = Color(0xFF91A096), fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(12, 16, 20, 24).forEach { value ->
                        FilterChip(
                            selected = analysisDepth == value,
                            onClick = { analysisDepth = value },
                            label = { Text(value.toString()) }
                        )
                    }
                }
                Text("Candidate lines (MultiPV)", color = Color(0xFF91A096), fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(1, 3, 5).forEach { value ->
                        FilterChip(
                            selected = multiPvCount == value,
                            onClick = { multiPvCount = value },
                            label = { Text(value.toString()) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = fenInput,
                onValueChange = { fenInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Position FEN") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Ascii
                ),
                colors = inputColors()
            )

            OutlinedTextField(
                value = playedMoveInput,
                onValueChange = { playedMoveInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Your move (optional, e.g. e2e4)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Ascii
                ),
                colors = inputColors()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                InfoCard(
                    "EVALUATION",
                    analysis?.evaluation?.let {
                        EvaluationFormatter.display(it, activeSide)
                    } ?: "—",
                    Modifier.weight(1f)
                )
                InfoCard(
                    "DEPTH",
                    analysis?.primaryLine?.depth?.toString() ?: "—",
                    Modifier.weight(1f)
                )
                InfoCard(
                    "LINES",
                    analysis?.lines?.size?.toString() ?: "—",
                    Modifier.weight(1f)
                )
            }

            Column(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF1A211D), RoundedCornerShape(16.dp))
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Best move", color = Color.White, fontSize = 16.sp)
                Text(
                    analysis?.bestMove?.move?.let(::formatUciMove) ?: "Waiting for analysis",
                    color = Color(0xFFB8D6AA),
                    fontSize = 23.sp
                )
                Text(
                    analysis?.bestMove?.ponder?.let { "Follow-up: ${formatUciMove(it)}" }
                        ?: "Arrow shows the engine's top recommendation.",
                    color = Color(0xFF9AA79E),
                    fontSize = 12.sp
                )
            }

            Column(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF1A211D), RoundedCornerShape(14.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Move review", color = Color.White, fontSize = 14.sp)
                Text(
                    moveReview?.let {
                        "${it.quality.label}  •  ${it.centipawnLoss} cp loss"
                    } ?: "Enter your move to review its quality.",
                    color = Color(0xFFB8C5BB),
                    fontSize = 13.sp
                )
            }

            Column(
                Modifier.fillMaxWidth()
                    .background(Color(0xFF1A211D), RoundedCornerShape(14.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Opponent's best reply", color = Color.White, fontSize = 14.sp)
                Text(
                    opponentReply?.let(::formatUciMove) ?: "Run analysis to inspect the reply.",
                    color = Color(0xFFB8C5BB),
                    fontSize = 13.sp
                )
            }

            if ((analysis?.lines?.size ?: 0) > 1) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Color(0xFF1A211D), RoundedCornerShape(14.dp))
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("Candidate lines", color = Color.White, fontSize = 14.sp)
                    analysis?.lines?.forEach { line ->
                        val score = line.score?.let {
                            EvaluationFormatter.display(it, activeSide)
                        } ?: "—"
                        Text(
                            "${line.multiPv}.  ${score}   ${line.principalVariation.take(5).joinToString(" ")}",
                            color = Color(0xFFB8C5BB),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            errorMessage?.let {
                Text(it, color = Color(0xFFE5A0A0), fontSize = 11.sp)
            }

            if (isAnalyzing) {
                OutlinedButton(
                    onClick = {
                        stopRequested = true
                        scope.launch { engine?.stopAnalysis() }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Stop analysis")
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val parsedFen = FenPosition.parse(fenInput)
                        if (parsedFen.isFailure) {
                            errorMessage = parsedFen.exceptionOrNull()?.message ?: "Invalid FEN"
                            return@launch
                        }

                        activeFen = fenInput.trim()
                        activeSide = parsedFen.getOrThrow().sideToMove
                        analysis = null
                        opponentReply = null
                        moveReview = null

                        val activeEngine = engine ?: run {
                            errorMessage = "Stockfish 19 is not ready yet."
                            return@launch
                        }

                        isAnalyzing = true
                        stopRequested = false
                        errorMessage = null

                        val rootResult = activeEngine.analyzeDetailed(
                            activeFen,
                            depth = analysisDepth,
                            multiPv = multiPvCount
                        )

                        if (rootResult.isFailure) {
                            errorMessage = rootResult.exceptionOrNull()?.message ?: "Analysis failed"
                        } else {
                            val rootAnalysis = rootResult.getOrThrow()
                            analysis = rootAnalysis

                            val typedMove = playedMoveInput.trim().lowercase()
                            val candidateMove = typedMove.ifBlank {
                                rootAnalysis.bestMove?.move.orEmpty()
                            }

                            if (!stopRequested && candidateMove.isNotBlank() &&
                                candidateMove != "(none)" &&
                                candidateMove != "0000"
                            ) {
                                val afterResult = activeEngine.analyzeAfterMoveDetailed(
                                    activeFen,
                                    candidateMove,
                                    depth = minOf(analysisDepth, 16)
                                )

                                if (afterResult.isSuccess) {
                                    val afterAnalysis = afterResult.getOrThrow()
                                    val reply = afterAnalysis.bestMove?.move
                                    opponentReply = reply?.takeUnless {
                                        it == "(none)" || it == "0000"
                                    }

                                    if (typedMove.isNotBlank()) {
                                        moveReview = MoveReviewClassifier.classify(
                                            playedMove = typedMove,
                                            bestMove = rootAnalysis.bestMove?.move.orEmpty(),
                                            bestPositionScore = rootAnalysis.evaluation,
                                            afterPlayedMoveScore = afterAnalysis.evaluation
                                        )
                                        if (moveReview == null) {
                                            errorMessage = "Move review is unavailable for this position."
                                        }
                                    }
                                } else {
                                    errorMessage = afterResult.exceptionOrNull()?.message
                                        ?: "Could not analyze that move."
                                }
                            }
                        }

                        isAnalyzing = false
                    }
                },
                enabled = engine != null && !isAnalyzing,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isAnalyzing) "Analyzing…" else "Analyze position")
            }
        }
    }
}

@Composable
private fun BoardScreenshotReviewCard(
    bitmap: Bitmap?,
    cropRect: BoardCropRect,
    cropSaved: Boolean,
    onPickScreenshot: () -> Unit,
    onCropChanged: (BoardCropRect) -> Unit,
    onSaveCrop: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF1A211D), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("Board crop · post-game review", color = Color.White, fontSize = 15.sp)
        Text(
            "Import a finished-game screenshot, then drag across the board to mark its bounds. The crop is saved on this device.",
            color = Color(0xFF9AA79E),
            fontSize = 11.sp
        )

        if (bitmap == null) {
            OutlinedButton(
                onClick = onPickScreenshot,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Choose board screenshot")
            }
        } else {
            var dragStart by remember(bitmap) { mutableStateOf<Offset?>(null) }
            Box(
                Modifier.fillMaxWidth()
                    .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                    .pointerInput(bitmap) {
                        detectDragGestures(
                            onDragStart = { point ->
                                dragStart = point
                                onCropChanged(
                                    BoardCropRect.fromPoints(point, point, size.width.toFloat(), size.height.toFloat())
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragStart?.let { start ->
                                    onCropChanged(
                                        BoardCropRect.fromPoints(
                                            start,
                                            change.position,
                                            size.width.toFloat(),
                                            size.height.toFloat()
                                        )
                                    )
                                }
                            },
                            onDragEnd = { dragStart = null },
                            onDragCancel = { dragStart = null }
                        )
                    }
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Imported chess game screenshot",
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(Modifier.fillMaxSize()) {
                    val left = cropRect.left * size.width
                    val top = cropRect.top * size.height
                    val width = (cropRect.right - cropRect.left) * size.width
                    val height = (cropRect.bottom - cropRect.top) * size.height
                    drawRect(
                        color = Color(0x5539A96B),
                        topLeft = Offset(left, top),
                        size = Size(width, height)
                    )
                    drawRect(
                        color = Color(0xFF9BCB8D),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                    )
                }
            }
            Text(
                if (cropSaved) "Crop saved on this device" else "Drag on the image to select the board area",
                color = if (cropSaved) Color(0xFFB8D6AA) else Color(0xFFB8C5BB),
                fontSize = 11.sp
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onPickScreenshot, modifier = Modifier.weight(1f)) {
                    Text("Change image")
                }
                Button(onClick = onSaveCrop, modifier = Modifier.weight(1f)) {
                    Text("Save crop")
                }
            }
        }
    }
}

@Composable
private fun inputColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color(0xFFE8EEE8),
    unfocusedTextColor = Color(0xFFE8EEE8),
    focusedBorderColor = Color(0xFF9BCB8D),
    unfocusedBorderColor = Color(0xFF526158),
    focusedLabelColor = Color(0xFFB8D6AA),
    unfocusedLabelColor = Color(0xFF91A096),
    cursorColor = Color(0xFFB8D6AA)
)

@Composable
private fun ChessBoard(fen: String, bestMove: String?, modifier: Modifier = Modifier) {
    val board = remember(fen) {
        val placement = fen.substringBefore(' ')
        placement.split('/').flatMap { rank ->
            rank.flatMap { symbol ->
                if (symbol.isDigit()) List(symbol.digitToInt()) { ' ' } else listOf(symbol)
            }
        }
    }

    BoxWithConstraints(modifier.aspectRatio(1f)) {
        Column(Modifier.fillMaxSize()) {
            repeat(8) { row ->
                Row(Modifier.weight(1f)) {
                    repeat(8) { column ->
                        val light = (row + column) % 2 == 0
                        val piece = board.getOrNull(row * 8 + column) ?: ' '
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .background(if (light) Color(0xFFD5DDCC) else Color(0xFF718875)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (piece != ' ') {
                                Text(
                                    piece.toChessGlyph(),
                                    fontSize = 28.sp,
                                    color = if (piece.isUpperCase()) Color(0xFF344A3A) else Color(0xFF17231B)
                                )
                            }
                        }
                    }
                }
            }
        }

        bestMove?.let { move ->
            if (move.length >= 4) {
                Canvas(Modifier.fillMaxSize()) {
                    val fromFile = move[0] - 'a'
                    val fromRank = 8 - move[1].digitToIntOrNull().orZero()
                    val toFile = move[2] - 'a'
                    val toRank = 8 - move[3].digitToIntOrNull().orZero()
                    if (fromFile in 0..7 && toFile in 0..7 && fromRank in 0..7 && toRank in 0..7) {
                        val start = Offset(
                            (fromFile + 0.5f) * size.width / 8f,
                            (fromRank + 0.5f) * size.height / 8f
                        )
                        val end = Offset(
                            (toFile + 0.5f) * size.width / 8f,
                            (toRank + 0.5f) * size.height / 8f
                        )
                        val color = Color(0xFF315F43).copy(alpha = 0.88f)
                        drawLine(color, start, end, strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)

                        val angle = kotlin.math.atan2(end.y - start.y, end.x - start.x)
                        val headLength = 18.dp.toPx()
                        val spread = 0.55f
                        val path = Path().apply {
                            moveTo(end.x, end.y)
                            lineTo(
                                end.x - headLength * kotlin.math.cos(angle - spread),
                                end.y - headLength * kotlin.math.sin(angle - spread)
                            )
                            lineTo(
                                end.x - headLength * kotlin.math.cos(angle + spread),
                                end.y - headLength * kotlin.math.sin(angle + spread)
                            )
                            close()
                        }
                        drawPath(path, color)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color(0xFF1A211D), RoundedCornerShape(13.dp)).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, fontSize = 9.sp, color = Color(0xFF91A096), letterSpacing = 1.sp)
        Text(value, fontSize = 14.sp, color = Color(0xFFE8EEE8))
    }
}

private fun Char.toChessGlyph(): String = when (this) {
    'K' -> "♔"
    'Q' -> "♕"
    'R' -> "♖"
    'B' -> "♗"
    'N' -> "♘"
    'P' -> "♙"
    'k' -> "♚"
    'q' -> "♛"
    'r' -> "♜"
    'b' -> "♝"
    'n' -> "♞"
    'p' -> "♟"
    else -> ""
}

private fun Int?.orZero(): Int = this ?: 0

private fun formatUciMove(move: String): String =
    if (move.length >= 4) "${move.substring(0, 2)} → ${move.substring(2, 4)}" else move
