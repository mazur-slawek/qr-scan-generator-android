package software.mazur.qrezzy.composeapp.platform

import kotlin.math.abs
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection

internal data class QrBitMatrix(val width: Int, val height: Int, val modules: BooleanArray) {
    fun isDark(x: Int, y: Int): Boolean = modules[y * width + x]
}

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (UTF-8 Byte Mode, versions 1–40, EC levels L/M/Q/H).
 * Avoids CoreImage GPU/CIContext unavailability in headless iOS simulator and CI environments.
 */
@Suppress("MagicNumber", "TooManyFunctions", "CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")
internal object IosQrMatrixEncoder {
    private const val MIN_VERSION = 1
    private const val MAX_VERSION = 40
    private const val ECI_MODE_BITS = 0b0111
    private const val ECI_UTF8_ASSIGNMENT = 26
    private const val ECI_HEADER_BITS = 12
    private const val BYTE_MODE_BITS = 0b0100
    private const val PAD_BYTE_EVEN = 0xEC
    private const val PAD_BYTE_ODD = 0x11
    private const val PENALTY_N1 = 3
    private const val PENALTY_N2 = 3
    private const val PENALTY_N3 = 40
    private const val PENALTY_N4 = 10

    // Standard ISO/IEC 18004 tables indexed by [eccOrdinal (L=0, M=1, Q=2, H=3)][version (1..40)]
    private val ECC_CODEWORDS_PER_BLOCK = arrayOf(
        intArrayOf(
            -1, 7, 10, 15, 20, 26, 18, 20, 24, 30, 18, 20, 24, 26, 30, 22, 24, 28, 30, 28, 28,
            28, 28, 30, 30, 26, 28, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30
        ),
        intArrayOf(
            -1, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26, 30, 22, 22, 24, 24, 28, 28, 26, 26, 26,
            26, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28, 28
        ),
        intArrayOf(
            -1, 13, 22, 18, 26, 18, 24, 18, 22, 20, 24, 28, 26, 24, 20, 30, 24, 28, 28, 26, 30,
            28, 30, 30, 30, 30, 28, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30
        ),
        intArrayOf(
            -1, 17, 28, 22, 16, 22, 28, 26, 26, 24, 28, 24, 28, 22, 24, 24, 30, 28, 28, 26, 28,
            30, 24, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30
        )
    )

    private val NUM_ERROR_CORRECTION_BLOCKS = arrayOf(
        intArrayOf(
            -1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 4, 4, 4, 4, 4, 6, 6, 6, 6, 7, 8,
            8, 9, 9, 10, 12, 12, 12, 13, 14, 15, 16, 17, 18, 19, 19, 20, 21, 22, 24, 25
        ),
        intArrayOf(
            -1, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5, 5, 8, 9, 9, 10, 10, 11, 13, 14, 16,
            17, 17, 18, 20, 21, 23, 25, 26, 28, 29, 31, 33, 35, 37, 38, 40, 43, 45, 47, 49
        ),
        intArrayOf(
            -1, 1, 1, 2, 2, 4, 4, 6, 6, 8, 8, 8, 10, 12, 16, 12, 17, 16, 18, 21, 20,
            23, 23, 25, 27, 29, 34, 34, 35, 38, 40, 43, 45, 48, 51, 53, 56, 59, 62, 65, 68
        ),
        intArrayOf(
            -1, 1, 1, 2, 4, 4, 4, 5, 6, 8, 8, 11, 11, 16, 16, 18, 16, 19, 21, 25, 25,
            25, 34, 30, 32, 35, 37, 40, 42, 45, 48, 51, 54, 57, 60, 63, 66, 70, 74, 77, 81
        )
    )

    fun encode(content: String, errorCorrection: QrErrorCorrection): QrBitMatrix? {
        val utf8Bytes = content.encodeToByteArray()
        val eccIndex = errorCorrection.tableIndex()
        val version = findMinVersion(byteLength = utf8Bytes.size, eccIndex = eccIndex) ?: return null
        val dataCodewords = buildDataCodewords(utf8Bytes = utf8Bytes, version = version, eccIndex = eccIndex)
        val allCodewords = addEccAndInterleave(data = dataCodewords, version = version, eccIndex = eccIndex)

        val size = version * 4 + 17
        val modules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        drawFunctionPatterns(size = size, version = version, ecc = errorCorrection, modules = modules, isFunction = isFunction)
        drawCodewords(size = size, data = allCodewords, modules = modules, isFunction = isFunction)

        var bestMask = 0
        var minPenalty = Int.MAX_VALUE
        for (mask in 0 until 8) {
            applyMask(size = size, mask = mask, modules = modules, isFunction = isFunction)
            drawFormatBits(size = size, ecc = errorCorrection, mask = mask, modules = modules, isFunction = isFunction)
            val penalty = computePenaltyScore(size = size, modules = modules)
            if (penalty < minPenalty) {
                minPenalty = penalty
                bestMask = mask
            }
            applyMask(size = size, mask = mask, modules = modules, isFunction = isFunction)
        }

        applyMask(size = size, mask = bestMask, modules = modules, isFunction = isFunction)
        drawFormatBits(size = size, ecc = errorCorrection, mask = bestMask, modules = modules, isFunction = isFunction)
        return QrBitMatrix(width = size, height = size, modules = modules)
    }

    internal fun encodeDataCodewords(content: String, errorCorrection: QrErrorCorrection): ByteArray? {
        val utf8Bytes = content.encodeToByteArray()
        val eccIndex = errorCorrection.tableIndex()
        val version = findMinVersion(byteLength = utf8Bytes.size, eccIndex = eccIndex) ?: return null
        return buildDataCodewords(utf8Bytes = utf8Bytes, version = version, eccIndex = eccIndex)
    }

    private fun buildDataCodewords(utf8Bytes: ByteArray, version: Int, eccIndex: Int): ByteArray {
        val dataCapacityBytes = getNumDataCodewords(version = version, eccIndex = eccIndex)
        val bits = BitBuffer()
        bits.appendBits(ECI_MODE_BITS, 4)
        bits.appendBits(ECI_UTF8_ASSIGNMENT, 8)
        bits.appendBits(BYTE_MODE_BITS, 4)
        bits.appendBits(utf8Bytes.size, if (version <= 9) 8 else 16)
        for (byte in utf8Bytes) {
            bits.appendBits(byte.toInt() and 0xFF, 8)
        }

        val dataCapacityBits = dataCapacityBytes * 8
        bits.appendBits(0, minOf(4, dataCapacityBits - bits.bitLength))
        bits.appendBits(0, (8 - bits.bitLength % 8) % 8)
        var padIndex = 0
        while (bits.bitLength < dataCapacityBits) {
            bits.appendBits(if (padIndex % 2 == 0) PAD_BYTE_EVEN else PAD_BYTE_ODD, 8)
            padIndex++
        }

        return bits.toByteArray()
    }

    private fun findMinVersion(byteLength: Int, eccIndex: Int): Int? {
        for (version in MIN_VERSION..MAX_VERSION) {
            val countBits = if (version <= 9) 8 else 16
            val requiredBits = ECI_HEADER_BITS + 4 + countBits + byteLength * 8
            val capacityBits = getNumDataCodewords(version = version, eccIndex = eccIndex) * 8
            if (requiredBits <= capacityBits) return version
        }
        return null
    }

    private fun getNumRawDataModules(version: Int): Int {
        var result = (16 * version + 128) * version + 64
        if (version >= 2) {
            val numAlign = version / 7 + 2
            result -= (25 * numAlign - 10) * numAlign - 55
            if (version >= 7) {
                result -= 36
            }
        }
        return result
    }

    private fun getNumDataCodewords(version: Int, eccIndex: Int): Int = getNumRawDataModules(version) / 8 -
        ECC_CODEWORDS_PER_BLOCK[eccIndex][version] * NUM_ERROR_CORRECTION_BLOCKS[eccIndex][version]

    private fun addEccAndInterleave(data: ByteArray, version: Int, eccIndex: Int): ByteArray {
        val numBlocks = NUM_ERROR_CORRECTION_BLOCKS[eccIndex][version]
        val blockEccLen = ECC_CODEWORDS_PER_BLOCK[eccIndex][version]
        val rawCodewords = getNumRawDataModules(version) / 8
        val numShortBlocks = numBlocks - rawCodewords % numBlocks
        val shortBlockLen = rawCodewords / numBlocks

        val blocks = ArrayList<ByteArray>(numBlocks)
        val rsDivisor = reedSolomonComputeDivisor(blockEccLen)
        var offset = 0
        for (blockIndex in 0 until numBlocks) {
            val dataLen = shortBlockLen - blockEccLen + if (blockIndex < numShortBlocks) 0 else 1
            val dataSlice = data.copyOfRange(offset, offset + dataLen)
            offset += dataLen
            val ecc = reedSolomonComputeRemainder(data = dataSlice, divisor = rsDivisor)
            val block = if (blockIndex < numShortBlocks) {
                ByteArray(shortBlockLen + 1).also {
                    dataSlice.copyInto(it, destinationOffset = 0)
                    ecc.copyInto(it, destinationOffset = shortBlockLen - blockEccLen + 1)
                }
            } else {
                ByteArray(dataSlice.size + ecc.size).also {
                    dataSlice.copyInto(it, destinationOffset = 0)
                    ecc.copyInto(it, destinationOffset = dataSlice.size)
                }
            }
            blocks += block
        }

        val result = ByteArray(rawCodewords)
        var writePos = 0
        val maxBlockLen = shortBlockLen + 1
        for (i in 0 until maxBlockLen) {
            for (blockIndex in 0 until numBlocks) {
                if (i == shortBlockLen - blockEccLen && blockIndex < numShortBlocks) continue
                result[writePos++] = blocks[blockIndex][i]
            }
        }
        return result
    }

    private fun reedSolomonComputeDivisor(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = reedSolomonMultiply(result[j].toInt() and 0xFF, root).toByte()
                if (j + 1 < degree) {
                    result[j] = ((result[j].toInt() and 0xFF) xor (result[j + 1].toInt() and 0xFF)).toByte()
                }
            }
            root = reedSolomonMultiply(root, 0x02)
        }
        return result
    }

    private fun reedSolomonComputeRemainder(data: ByteArray, divisor: ByteArray): ByteArray {
        val result = ByteArray(divisor.size)
        for (b in data) {
            val factor = (b.toInt() xor result[0].toInt()) and 0xFF
            result.copyInto(result, destinationOffset = 0, startIndex = 1, endIndex = result.size)
            result[result.lastIndex] = 0
            for (i in divisor.indices) {
                val product = reedSolomonMultiply(divisor[i].toInt() and 0xFF, factor)
                result[i] = ((result[i].toInt() and 0xFF) xor product).toByte()
            }
        }
        return result
    }

    private fun reedSolomonMultiply(x: Int, y: Int): Int {
        var z = 0
        for (bit in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr bit) and 1) * x)
        }
        return z
    }

    private fun drawFunctionPatterns(size: Int, version: Int, ecc: QrErrorCorrection, modules: BooleanArray, isFunction: BooleanArray) {
        for (i in 0 until size) {
            setFunctionModule(size, 6, i, i % 2 == 0, modules, isFunction)
            setFunctionModule(size, i, 6, i % 2 == 0, modules, isFunction)
        }

        drawFinderPattern(size, 3, 3, modules, isFunction)
        drawFinderPattern(size, size - 4, 3, modules, isFunction)
        drawFinderPattern(size, 3, size - 4, modules, isFunction)

        val alignPositions = getAlignmentPatternPositions(version = version, size = size)
        val numAlign = alignPositions.size
        for (i in 0 until numAlign) {
            for (j in 0 until numAlign) {
                val isCorner = (i == 0 && j == 0) ||
                    (i == 0 && j == numAlign - 1) ||
                    (i == numAlign - 1 && j == 0)
                if (!isCorner) {
                    drawAlignmentPattern(size, alignPositions[i], alignPositions[j], modules, isFunction)
                }
            }
        }

        drawFormatBits(size = size, ecc = ecc, mask = 0, modules = modules, isFunction = isFunction)
        drawVersionBits(size = size, version = version, modules = modules, isFunction = isFunction)
    }

    private fun drawFinderPattern(size: Int, centerX: Int, centerY: Int, modules: BooleanArray, isFunction: BooleanArray) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val x = centerX + dx
                val y = centerY + dy
                if (x in 0 until size && y in 0 until size) {
                    val dist = maxOf(abs(dx), abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunctionModule(size, x, y, dark, modules, isFunction)
                }
            }
        }
    }

    private fun drawAlignmentPattern(size: Int, centerX: Int, centerY: Int, modules: BooleanArray, isFunction: BooleanArray) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(abs(dx), abs(dy))
                setFunctionModule(size, centerX + dx, centerY + dy, dist != 1, modules, isFunction)
            }
        }
    }

    private fun getAlignmentPatternPositions(version: Int, size: Int): IntArray {
        if (version == 1) return IntArray(0)
        val numAlign = version / 7 + 2
        val step = if (version == 32) {
            26
        } else {
            ((version * 4 + numAlign * 2 + 1) / (numAlign * 2 - 2)) * 2
        }
        val result = IntArray(numAlign)
        result[0] = 6
        var pos = size - 7
        for (i in numAlign - 1 downTo 1) {
            result[i] = pos
            pos -= step
        }
        return result
    }

    private fun drawFormatBits(size: Int, ecc: QrErrorCorrection, mask: Int, modules: BooleanArray, isFunction: BooleanArray) {
        val data = (ecc.formatBits() shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        for (i in 0..5) {
            setFunctionModule(size, 8, i, getBit(bits, i), modules, isFunction)
        }
        setFunctionModule(size, 8, 7, getBit(bits, 6), modules, isFunction)
        setFunctionModule(size, 8, 8, getBit(bits, 7), modules, isFunction)
        setFunctionModule(size, 7, 8, getBit(bits, 8), modules, isFunction)
        for (i in 9 until 15) {
            setFunctionModule(size, 14 - i, 8, getBit(bits, i), modules, isFunction)
        }

        for (i in 0 until 8) {
            setFunctionModule(size, size - 1 - i, 8, getBit(bits, i), modules, isFunction)
        }
        for (i in 8 until 15) {
            setFunctionModule(size, 8, size - 15 + i, getBit(bits, i), modules, isFunction)
        }
        setFunctionModule(size, 8, size - 8, true, modules, isFunction)
    }

    private fun drawVersionBits(size: Int, version: Int, modules: BooleanArray, isFunction: BooleanArray) {
        if (version < 7) return
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = getBit(bits, i)
            val a = size - 11 + i % 3
            val b = i / 3
            setFunctionModule(size, a, b, dark, modules, isFunction)
            setFunctionModule(size, b, a, dark, modules, isFunction)
        }
    }

    private fun drawCodewords(size: Int, data: ByteArray, modules: BooleanArray, isFunction: BooleanArray) {
        var bitIndex = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0 until 2) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    val idx = y * size + x
                    if (!isFunction[idx] && bitIndex < data.size * 8) {
                        val byteVal = data[bitIndex ushr 3].toInt() and 0xFF
                        modules[idx] = getBit(byteVal, 7 - (bitIndex and 7))
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(size: Int, mask: Int, modules: BooleanArray, isFunction: BooleanArray) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (isFunction[idx]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                    else -> false
                }
                if (invert) {
                    modules[idx] = !modules[idx]
                }
            }
        }
    }

    private fun computePenaltyScore(size: Int, modules: BooleanArray): Int {
        var penalty = 0

        // N1 + N3 on rows
        for (y in 0 until size) {
            var runColor = false
            var runLen = 0
            val runHistory = IntArray(7)
            for (x in 0 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) {
                        penalty += PENALTY_N1
                    } else if (runLen > 5) {
                        penalty++
                    }
                } else {
                    finderPenaltyAddHistory(runLen, runHistory)
                    if (!runColor) {
                        penalty += finderPenaltyCountPatterns(runHistory) * PENALTY_N3
                    }
                    runColor = color
                    runLen = 1
                }
            }
            penalty += finderPenaltyTerminateAndCount(runColor, runLen, runHistory, size) * PENALTY_N3
        }

        // N1 + N3 on columns
        for (x in 0 until size) {
            var runColor = false
            var runLen = 0
            val runHistory = IntArray(7)
            for (y in 0 until size) {
                val color = modules[y * size + x]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) {
                        penalty += PENALTY_N1
                    } else if (runLen > 5) {
                        penalty++
                    }
                } else {
                    finderPenaltyAddHistory(runLen, runHistory)
                    if (!runColor) {
                        penalty += finderPenaltyCountPatterns(runHistory) * PENALTY_N3
                    }
                    runColor = color
                    runLen = 1
                }
            }
            penalty += finderPenaltyTerminateAndCount(runColor, runLen, runHistory, size) * PENALTY_N3
        }

        // N2: 2x2 blocks of same color
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += PENALTY_N2
                }
            }
        }

        // N4: balance of dark and light modules
        val dark = modules.count { it }
        val total = size * size
        val k = (abs(dark * 20 - total * 10) + total - 1) / total - 1
        penalty += maxOf(k, 0) * PENALTY_N4
        return penalty
    }

    private fun finderPenaltyTerminateAndCount(currentRunColor: Boolean, currentRunLength: Int, runHistory: IntArray, size: Int): Int {
        var runLen = currentRunLength
        if (currentRunColor) {
            finderPenaltyAddHistory(runLen, runHistory)
            runLen = 0
        }
        runLen += size
        finderPenaltyAddHistory(runLen, runHistory)
        return finderPenaltyCountPatterns(runHistory)
    }

    private fun finderPenaltyCountPatterns(runHistory: IntArray): Int {
        val n = runHistory[1]
        if (n <= 0) return 0
        val core = runHistory[2] == n && runHistory[3] == 3 * n && runHistory[4] == n && runHistory[5] == n
        val firstMatch = if (core && runHistory[0] >= 4 * n && runHistory[6] >= n) 1 else 0
        val secondMatch = if (core && runHistory[6] >= 4 * n && runHistory[0] >= n) 1 else 0
        return firstMatch + secondMatch
    }

    private fun finderPenaltyAddHistory(currentRunLength: Int, runHistory: IntArray) {
        for (i in runHistory.lastIndex downTo 1) {
            runHistory[i] = runHistory[i - 1]
        }
        runHistory[0] = currentRunLength
    }

    private fun setFunctionModule(size: Int, x: Int, y: Int, isDark: Boolean, modules: BooleanArray, isFunction: BooleanArray) {
        val idx = y * size + x
        modules[idx] = isDark
        isFunction[idx] = true
    }

    private fun getBit(value: Int, bitIndex: Int): Boolean = ((value ushr bitIndex) and 1) != 0

    private fun QrErrorCorrection.tableIndex(): Int = when (this) {
        QrErrorCorrection.LOW -> 0
        QrErrorCorrection.MEDIUM -> 1
        QrErrorCorrection.QUARTILE -> 2
        QrErrorCorrection.HIGH -> 3
    }

    private fun QrErrorCorrection.formatBits(): Int = when (this) {
        QrErrorCorrection.LOW -> 1
        QrErrorCorrection.MEDIUM -> 0
        QrErrorCorrection.QUARTILE -> 3
        QrErrorCorrection.HIGH -> 2
    }

    private class BitBuffer {
        private var bytes = ByteArray(64)
        var bitLength: Int = 0
            private set

        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                val byteIndex = bitLength ushr 3
                if (byteIndex >= bytes.size) {
                    bytes = bytes.copyOf(bytes.size * 2)
                }
                if (((value ushr i) and 1) != 0) {
                    bytes[byteIndex] = (bytes[byteIndex].toInt() or (1 shl (7 - (bitLength and 7)))).toByte()
                }
                bitLength++
            }
        }

        fun toByteArray(): ByteArray = bytes.copyOf((bitLength + 7) ushr 3)
    }
}
