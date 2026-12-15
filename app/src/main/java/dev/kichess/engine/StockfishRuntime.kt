package dev.kichess.engine

import android.content.Context
import java.io.File

/**
 * Resolves the Stockfish executable packaged as an Android native library.
 *
 * The CI build places the Android arm64 executable at:
 * app/src/main/jniLibs/arm64-v8a/libstockfish.so
 */
object StockfishRuntime {
    private const val EXECUTABLE_NAME = "libstockfish.so"

    fun executable(context: Context): File {
        val directory = File(context.applicationInfo.nativeLibraryDir)
        return File(directory, EXECUTABLE_NAME)
    }

    fun isAvailable(context: Context): Boolean {
        val file = executable(context)
        return file.isFile && file.canExecute()
    }

    fun createEngine(context: Context): UciEngine {
        val file = executable(context)
        check(file.isFile) {
            "Stockfish 19 is not packaged for this device ABI."
        }
        check(file.canExecute()) {
            "Stockfish executable is not executable."
        }
        return UciEngine(file)
    }
}
