package com.temnaarea.app.printer.escpos

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

class EscPosBuilder(private val paperWidthMm: Int = 58) {

    private val outputStream = ByteArrayOutputStream()
    
    val maxCharsPerLine: Int = if (paperWidthMm >= 80) 48 else 32

    private var charset: Charset = Charset.forName("CP860")

    init {
        try {
            charset = Charset.forName("CP860")
        } catch (e: Exception) {
            try {
                charset = Charset.forName("CP850")
            } catch (e2: Exception) {
                charset = Charset.forName("ISO-8859-1")
            }
        }
        reset()
    }

    fun reset(): EscPosBuilder {
        outputStream.reset()
        outputStream.write(EscPosCommands.INIT_PRINTER)
        outputStream.write(EscPosCommands.CODEPAGE_PC860)
        return this
    }

    fun alignLeft(): EscPosBuilder {
        outputStream.write(EscPosCommands.ALIGN_LEFT)
        return this
    }

    fun alignCenter(): EscPosBuilder {
        outputStream.write(EscPosCommands.ALIGN_CENTER)
        return this
    }

    fun alignRight(): EscPosBuilder {
        outputStream.write(EscPosCommands.ALIGN_RIGHT)
        return this
    }

    fun bold(enabled: Boolean = true): EscPosBuilder {
        outputStream.write(if (enabled) EscPosCommands.BOLD_ON else EscPosCommands.BOLD_OFF)
        return this
    }

    fun textSizeNormal(): EscPosBuilder {
        outputStream.write(EscPosCommands.TEXT_NORMAL)
        return this
    }

    fun textSizeDoubleHeight(): EscPosBuilder {
        outputStream.write(EscPosCommands.TEXT_DOUBLE_HEIGHT)
        return this
    }

    fun textSizeDoubleWidth(): EscPosBuilder {
        outputStream.write(EscPosCommands.TEXT_DOUBLE_WIDTH)
        return this
    }

    fun textSizeLargeTitle(): EscPosBuilder {
        outputStream.write(EscPosCommands.TEXT_DOUBLE_BOTH)
        return this
    }

    fun text(text: String): EscPosBuilder {
        val encodedBytes = text.toByteArray(charset)
        outputStream.write(encodedBytes)
        return this
    }

    fun textLine(line: String = ""): EscPosBuilder {
        if (line.isNotEmpty()) {
            text(line)
        }
        outputStream.write(byteArrayOf(EscPosCommands.LF))
        return this
    }

    fun feed(lines: Int = 1): EscPosBuilder {
        for (i in 0 until lines) {
            outputStream.write(byteArrayOf(EscPosCommands.LF))
        }
        return this
    }

    fun hr(char: Char = '-'): EscPosBuilder {
        alignLeft()
        textSizeNormal()
        bold(false)
        val line = char.toString().repeat(maxCharsPerLine)
        textLine(line)
        return this
    }

    fun doubleHr(): EscPosBuilder {
        return hr('=')
    }

    fun twoColumns(left: String, right: String, fillChar: Char = ' '): EscPosBuilder {
        alignLeft()
        textSizeNormal()

        val leftLen = left.length
        val rightLen = right.length

        if (leftLen + rightLen + 1 > maxCharsPerLine) {
            val maxLeft = maxCharsPerLine - rightLen - 1
            if (maxLeft > 4) {
                val truncatedLeft = left.take(maxLeft)
                val spacesCount = maxCharsPerLine - (truncatedLeft.length + rightLen)
                val pad = fillChar.toString().repeat(spacesCount.coerceAtLeast(1))
                textLine("$truncatedLeft$pad$right")
            } else {
                textLine(left)
                alignRight()
                textLine(right)
                alignLeft()
            }
        } else {
            val spacesCount = maxCharsPerLine - (leftLen + rightLen)
            val pad = fillChar.toString().repeat(spacesCount.coerceAtLeast(1))
            textLine("$left$pad$right")
        }
        return this
    }

    fun wrappedText(content: String, indent: String = ""): EscPosBuilder {
        val usableWidth = maxCharsPerLine - indent.length
        if (usableWidth <= 0) {
            textLine(content)
            return this
        }

        val words = content.split(" ")
        var currentLine = StringBuilder(indent)

        for (word in words) {
            if (currentLine.length + word.length + 1 <= maxCharsPerLine) {
                if (currentLine.length > indent.length) {
                    currentLine.append(" ")
                }
                currentLine.append(word)
            } else {
                textLine(currentLine.toString())
                currentLine = StringBuilder(indent).append(word)
            }
        }

        if (currentLine.length > indent.length) {
            textLine(currentLine.toString())
        }
        return this
    }

    fun qrCode(data: String, moduleSize: Int = 4): EscPosBuilder {
        if (data.isBlank()) return this
        alignCenter()

        val dataBytes = data.toByteArray(Charsets.UTF_8)
        val dataLen = dataBytes.size + 3

        val pL = (dataLen % 256).toByte()
        val pH = (dataLen / 256).toByte()

        // 1. Select QR model (Model 2)
        outputStream.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x04, 0x00, 0x31, 0x41, 0x32, 0x00))

        // 2. Set module size
        val sizeByte = moduleSize.coerceIn(1, 16).toByte()
        outputStream.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x43, sizeByte))

        // 3. Set error correction level
        outputStream.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x45, 0x31))

        // 4. Store QR data
        outputStream.write(byteArrayOf(0x1D, 0x28, 0x6B, pL, pH, 0x31, 0x50, 0x30))
        outputStream.write(dataBytes)

        // 5. Print QR symbol
        outputStream.write(byteArrayOf(0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x51, 0x30))

        feed(1)
        alignLeft()
        return this
    }

    fun cut(full: Boolean = false): EscPosBuilder {
        feed(3)
        outputStream.write(if (full) EscPosCommands.CUT_FULL else EscPosCommands.CUT_PARTIAL)
        return this
    }

    fun openCashDrawer(): EscPosBuilder {
        outputStream.write(EscPosCommands.OPEN_DRAWER)
        return this
    }

    fun build(): ByteArray {
        return outputStream.toByteArray()
    }
}
