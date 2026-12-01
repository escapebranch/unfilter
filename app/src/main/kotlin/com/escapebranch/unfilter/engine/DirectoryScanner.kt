package com.escapebranch.unfilter.engine

import android.os.Build
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DirectoryScanner @Inject constructor() {

    companion object {
        private const val MAX_TRAVERSAL_DEPTH = 5
        private const val MAX_FILES_TO_SCAN = 5000
        private const val MAX_FILE_SIZE_TO_CATEGORIZE = 100 * 1024 * 1024L

        private val DATABASE_EXTENSIONS = setOf("db", "sqlite", "sqlite3", "realm", "db-shm", "db-wal")
        private val LOG_EXTENSIONS = setOf("log", "txt", "trace")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
        private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv")
        private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus")
        private val DOCUMENT_EXTENSIONS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx")
    }

    data class ScanResult(
        val totalSize: Long = 0L,
        val databasesSize: Long = 0L,
        val logsSize: Long = 0L,
        val mediaSize: Long = 0L,
        val imagesSize: Long = 0L,
        val videosSize: Long = 0L,
        val audioSize: Long = 0L,
        val documentsSize: Long = 0L,
        val residualSize: Long = 0L,
        val databaseBreakdown: Map<String, Long> = emptyMap(),
        val filesScanned: Int = 0,
        val limitReached: Boolean = false,
    )

    fun scanDirectory(
        rootDir: File,
        maxDepth: Int = MAX_TRAVERSAL_DEPTH,
        maxFiles: Int = MAX_FILES_TO_SCAN,
        checkCancelled: () -> Boolean = { Thread.currentThread().isInterrupted },
    ): ScanResult {
        if (!rootDir.exists() || !rootDir.isDirectory) return ScanResult()
        if (!rootDir.canRead()) return ScanResult(limitReached = true)

        val fileCounter = AtomicInteger(0)
        val totalSize = AtomicLong(0L)
        val databasesSize = AtomicLong(0L)
        val logsSize = AtomicLong(0L)
        val imagesSize = AtomicLong(0L)
        val videosSize = AtomicLong(0L)
        val audioSize = AtomicLong(0L)
        val documentsSize = AtomicLong(0L)
        val residualSize = AtomicLong(0L)
        val databaseFiles = mutableMapOf<String, Long>()
        var limitReached = false

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                limitReached = scanNio(
                    rootDir, maxDepth, maxFiles, fileCounter, totalSize,
                    databasesSize, logsSize, imagesSize, videosSize, audioSize,
                    documentsSize, residualSize, databaseFiles, checkCancelled,
                )
            } else {
                limitReached = scanRecursive(
                    rootDir, 0, maxDepth, fileCounter, maxFiles, totalSize,
                    databasesSize, logsSize, imagesSize, videosSize, audioSize,
                    documentsSize, residualSize, databaseFiles, checkCancelled,
                )
            }
        } catch (_: Exception) {
        }

        val mediaSize = imagesSize.get() + videosSize.get() + audioSize.get() + documentsSize.get()
        return ScanResult(
            totalSize = totalSize.get(),
            databasesSize = databasesSize.get(),
            logsSize = logsSize.get(),
            mediaSize = mediaSize,
            imagesSize = imagesSize.get(),
            videosSize = videosSize.get(),
            audioSize = audioSize.get(),
            documentsSize = documentsSize.get(),
            residualSize = residualSize.get(),
            databaseBreakdown = databaseFiles.toMap(),
            filesScanned = fileCounter.get(),
            limitReached = limitReached,
        )
    }

    private fun getExtension(name: String): String {
        val lastDot = name.lastIndexOf('.')
        return if (lastDot == -1) "" else name.substring(lastDot + 1).lowercase()
    }

    private fun categorizeFile(
        fileName: String,
        fileSize: Long,
        totalSize: AtomicLong,
        databasesSize: AtomicLong,
        logsSize: AtomicLong,
        imagesSize: AtomicLong,
        videosSize: AtomicLong,
        audioSize: AtomicLong,
        documentsSize: AtomicLong,
        residualSize: AtomicLong,
        databaseFiles: MutableMap<String, Long>,
    ) {
        totalSize.addAndGet(fileSize)
        if (fileSize > MAX_FILE_SIZE_TO_CATEGORIZE) {
            residualSize.addAndGet(fileSize)
            return
        }
        when (getExtension(fileName)) {
            in DATABASE_EXTENSIONS -> {
                databasesSize.addAndGet(fileSize)
                synchronized(databaseFiles) { databaseFiles[fileName] = fileSize }
            }
            in LOG_EXTENSIONS -> logsSize.addAndGet(fileSize)
            in IMAGE_EXTENSIONS -> imagesSize.addAndGet(fileSize)
            in VIDEO_EXTENSIONS -> videosSize.addAndGet(fileSize)
            in AUDIO_EXTENSIONS -> audioSize.addAndGet(fileSize)
            in DOCUMENT_EXTENSIONS -> documentsSize.addAndGet(fileSize)
            else -> residualSize.addAndGet(fileSize)
        }
    }

    private fun scanNio(
        rootDir: File,
        maxDepth: Int,
        maxFiles: Int,
        fileCounter: AtomicInteger,
        totalSize: AtomicLong,
        databasesSize: AtomicLong,
        logsSize: AtomicLong,
        imagesSize: AtomicLong,
        videosSize: AtomicLong,
        audioSize: AtomicLong,
        documentsSize: AtomicLong,
        residualSize: AtomicLong,
        databaseFiles: MutableMap<String, Long>,
        checkCancelled: () -> Boolean,
    ): Boolean {
        var limitReached = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        try {
            Files.walkFileTree(rootDir.toPath(), emptySet(), maxDepth, object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                    if (checkCancelled() || fileCounter.get() >= maxFiles) {
                        limitReached = true
                        return FileVisitResult.TERMINATE
                    }
                    fileCounter.incrementAndGet()
                    return FileVisitResult.CONTINUE
                }

                override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                    if (checkCancelled() || fileCounter.incrementAndGet() >= maxFiles) {
                        limitReached = true
                        return FileVisitResult.TERMINATE
                    }
                    try {
                        val fileName = file.fileName?.toString() ?: return FileVisitResult.CONTINUE
                        categorizeFile(
                            fileName, attrs.size(), totalSize, databasesSize, logsSize,
                            imagesSize, videosSize, audioSize, documentsSize, residualSize, databaseFiles,
                        )
                    } catch (_: Exception) {
                    }
                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(file: Path, exc: IOException?): FileVisitResult =
                    FileVisitResult.CONTINUE
            })
        } catch (_: Exception) {
        }
        return limitReached
    }

    private fun scanRecursive(
        dir: File,
        depth: Int,
        maxDepth: Int,
        fileCounter: AtomicInteger,
        maxFiles: Int,
        totalSize: AtomicLong,
        databasesSize: AtomicLong,
        logsSize: AtomicLong,
        imagesSize: AtomicLong,
        videosSize: AtomicLong,
        audioSize: AtomicLong,
        documentsSize: AtomicLong,
        residualSize: AtomicLong,
        databaseFiles: MutableMap<String, Long>,
        checkCancelled: () -> Boolean,
    ): Boolean {
        if (depth > maxDepth || fileCounter.get() >= maxFiles || checkCancelled() || !dir.canRead()) {
            return depth > maxDepth || fileCounter.get() >= maxFiles || checkCancelled()
        }
        val files = try {
            dir.listFiles()
        } catch (_: Exception) {
            return false
        } ?: return false

        for (file in files) {
            if (fileCounter.incrementAndGet() > maxFiles || checkCancelled()) return true
            try {
                if (file.isDirectory) {
                    if (scanRecursive(
                            file, depth + 1, maxDepth, fileCounter, maxFiles, totalSize,
                            databasesSize, logsSize, imagesSize, videosSize, audioSize,
                            documentsSize, residualSize, databaseFiles, checkCancelled,
                        )
                    ) {
                        return true
                    }
                } else {
                    categorizeFile(
                        file.name, file.length(), totalSize, databasesSize, logsSize,
                        imagesSize, videosSize, audioSize, documentsSize, residualSize, databaseFiles,
                    )
                }
            } catch (_: Exception) {
            }
        }
        return false
    }

    fun quickSizeCalculation(
        rootDir: File,
        maxDepth: Int = MAX_TRAVERSAL_DEPTH,
        maxFiles: Int = MAX_FILES_TO_SCAN,
        checkCancelled: () -> Boolean = { Thread.currentThread().isInterrupted },
    ): Long {
        if (!rootDir.exists() || !rootDir.canRead()) return 0L
        val fileCounter = AtomicInteger(0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            var total = 0L
            try {
                Files.walkFileTree(rootDir.toPath(), emptySet(), maxDepth, object : SimpleFileVisitor<Path>() {
                    override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult =
                        if (checkCancelled() || fileCounter.incrementAndGet() >= maxFiles) {
                            FileVisitResult.TERMINATE
                        } else {
                            FileVisitResult.CONTINUE
                        }

                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (checkCancelled() || fileCounter.incrementAndGet() >= maxFiles) {
                            return FileVisitResult.TERMINATE
                        }
                        total += attrs.size()
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException?) = FileVisitResult.CONTINUE
                })
            } catch (_: Exception) {
            }
            return total
        }
        return quickSizeRecursive(rootDir, 0, maxDepth, fileCounter, maxFiles, checkCancelled)
    }

    private fun quickSizeRecursive(
        dir: File,
        depth: Int,
        maxDepth: Int,
        fileCounter: AtomicInteger,
        maxFiles: Int,
        checkCancelled: () -> Boolean,
    ): Long {
        if (depth > maxDepth || fileCounter.get() >= maxFiles || checkCancelled() || !dir.canRead()) return 0L
        val files = try {
            dir.listFiles()
        } catch (_: Exception) {
            return 0L
        } ?: return 0L

        var totalSize = 0L
        for (file in files) {
            if (fileCounter.incrementAndGet() > maxFiles || checkCancelled()) break
            try {
                totalSize += if (file.isDirectory) {
                    quickSizeRecursive(file, depth + 1, maxDepth, fileCounter, maxFiles, checkCancelled)
                } else {
                    file.length()
                }
            } catch (_: Exception) {
            }
        }
        return totalSize
    }
}
