package com.temnaarea.app.printer.escpos

object EscPosCommands {
    const val ESC: Byte = 0x1B
    const val FS: Byte = 0x1C
    const val GS: Byte = 0x1D
    const val DLE: Byte = 0x10
    const val NUL: Byte = 0x00
    const val LF: Byte = 0x0A
    const val CR: Byte = 0x0D

    // Initialize printer
    val INIT_PRINTER = byteArrayOf(0x1B, 0x40)

    // Alignments
    val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    val ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)

    // Text formatting
    val BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    val BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)

    val UNDERLINE_ON = byteArrayOf(0x1B, 0x2D, 0x01)
    val UNDERLINE_OFF = byteArrayOf(0x1B, 0x2D, 0x00)

    val INVERSE_ON = byteArrayOf(0x1D, 0x42, 0x01)
    val INVERSE_OFF = byteArrayOf(0x1D, 0x42, 0x00)

    // Text Sizing
    val TEXT_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)
    val TEXT_DOUBLE_HEIGHT = byteArrayOf(0x1D, 0x21, 0x01)
    val TEXT_DOUBLE_WIDTH = byteArrayOf(0x1D, 0x21, 0x10)
    val TEXT_DOUBLE_BOTH = byteArrayOf(0x1D, 0x21, 0x11)
    val TEXT_LARGE_TITLE = byteArrayOf(0x1D, 0x21, 0x22)

    // Line Spacing
    val LINE_SPACING_DEFAULT = byteArrayOf(0x1B, 0x32)
    val LINE_SPACING_RESET = byteArrayOf(0x1B, 0x33, 30)

    // Cut Paper
    val CUT_FULL = byteArrayOf(0x1D, 0x56, 0x00)
    val CUT_PARTIAL = byteArrayOf(0x1D, 0x56, 0x01)
    val FEED_AND_CUT = byteArrayOf(0x1D, 0x56, 0x42, 0x00)

    // Cash Drawer Kick (Pin 2 / Pin 5)
    val OPEN_DRAWER = byteArrayOf(0x1B, 0x70, 0x00, 0x19, 0xFA.toByte())

    // Code pages
    val CODEPAGE_PC860 = byteArrayOf(0x1B, 0x74, 0x03)
    val CODEPAGE_PC850 = byteArrayOf(0x1B, 0x74, 0x02)
    val CODEPAGE_CP1252 = byteArrayOf(0x1B, 0x74, 0x10)
    val CODEPAGE_UTF8 = byteArrayOf(0x1B, 0x74, 0xFF.toByte())
}
