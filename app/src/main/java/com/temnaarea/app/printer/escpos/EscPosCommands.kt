package com.temnaarea.app.printer.escpos

object EscPosCommands {
    val ESC: Byte = 0x1B
    val FS: Byte = 0x1C
    val GS: Byte = 0x1D
    val DLE: Byte = 0x10
    val NUL: Byte = 0x00
    val LF: Byte = 0x0A
    val CR: Byte = 0x0D

    // Initialize printer
    val INIT_PRINTER = byteArrayOf(ESC, 0x40)

    // Alignments
    val ALIGN_LEFT = byteArrayOf(ESC, 0x61, 0x00)
    val ALIGN_CENTER = byteArrayOf(ESC, 0x61, 0x01)
    val ALIGN_RIGHT = byteArrayOf(ESC, 0x61, 0x02)

    // Text formatting
    val BOLD_ON = byteArrayOf(ESC, 0x45, 0x01)
    val BOLD_OFF = byteArrayOf(ESC, 0x45, 0x00)

    val UNDERLINE_ON = byteArrayOf(ESC, 0x2D, 0x01)
    val UNDERLINE_OFF = byteArrayOf(ESC, 0x2D, 0x00)

    val INVERSE_ON = byteArrayOf(GS, 0x42, 0x01)
    val INVERSE_OFF = byteArrayOf(GS, 0x42, 0x00)

    // Text Sizing
    val TEXT_NORMAL = byteArrayOf(GS, 0x21, 0x00)
    val TEXT_DOUBLE_HEIGHT = byteArrayOf(GS, 0x21, 0x01)
    val TEXT_DOUBLE_WIDTH = byteArrayOf(GS, 0x21, 0x10)
    val TEXT_DOUBLE_BOTH = byteArrayOf(GS, 0x21, 0x11)
    val TEXT_LARGE_TITLE = byteArrayOf(GS, 0x21, 0x22) // Triple size

    // Line Spacing
    val LINE_SPACING_DEFAULT = byteArrayOf(ESC, 0x32)
    val LINE_SPACING_RESET = byteArrayOf(ESC, 0x33, 30)

    // Cut Paper
    val CUT_FULL = byteArrayOf(GS, 0x56, 0x00)
    val CUT_PARTIAL = byteArrayOf(GS, 0x56, 0x01)
    val FEED_AND_CUT = byteArrayOf(GS, 0x56, 0x42, 0x00)

    // Cash Drawer Kick (Pin 2 / Pin 5)
    val OPEN_DRAWER = byteArrayOf(ESC, 0x70, 0x00, 0x19, 0xFA.toByte())

    // Code pages for Brazilian Portuguese Accents:
    // 0: PC437, 2: PC850 (Multilingual), 3: PC860 (Portuguese), 16: WPC1252 (Latin-1)
    val CODEPAGE_PC860 = byteArrayOf(ESC, 0x74, 0x03)
    val CODEPAGE_PC850 = byteArrayOf(ESC, 0x74, 0x02)
    val CODEPAGE_CP1252 = byteArrayOf(ESC, 0x74, 0x10)
    val CODEPAGE_UTF8 = byteArrayOf(ESC, 0x74, 0xFF.toByte())
}
