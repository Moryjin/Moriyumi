package com.moryjin.vaelith.desktop.win32

import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Window

/**
 * Windows Desktop Window Manager (DWM) integration for VÆLITH Desktop.
 * Applies immersive dark mode, Windows 11 rounded corners, and Mica system backdrop
 * with graceful fallback on Windows 10 and non-Windows platforms.
 */
object DwmWindowEffects {

    private const val DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1: Int = 19
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE: Int = 20
    private const val DWMWA_WINDOW_CORNER_PREFERENCE: Int = 33
    private const val DWMWA_SYSTEMBACKDROP_TYPE: Int = 38

    private const val DWMWCP_ROUND: Int = 2
    private const val DWMSBT_MAINWINDOW: Int = 2

    private interface DwmApi : StdCallLibrary {
        fun DwmSetWindowAttribute(
            hwnd: WinDef.HWND,
            dwAttribute: Int,
            pvAttribute: Pointer,
            cbAttribute: Int,
        ): Int
    }

    private val dwmApi: DwmApi? by lazy {
        if (!Platform.isWindows()) {
            null
        } else {
            runCatching { Native.load("dwmapi", DwmApi::class.java) }.getOrNull()
        }
    }

    fun applyWindowsBackdrop(window: Window, isDark: Boolean) {
        if (!Platform.isWindows() || !window.isDisplayable) return
        val api = dwmApi ?: return

        runCatching {
            val pointer = Native.getComponentPointer(window) ?: return
            val hwnd = WinDef.HWND(pointer)

            val darkFlag = IntByReference(if (isDark) 1 else 0)
            val darkHr = api.DwmSetWindowAttribute(
                hwnd = hwnd,
                dwAttribute = DWMWA_USE_IMMERSIVE_DARK_MODE,
                pvAttribute = darkFlag.pointer,
                cbAttribute = Int.SIZE_BYTES,
            )
            if (darkHr != 0) {
                api.DwmSetWindowAttribute(
                    hwnd = hwnd,
                    dwAttribute = DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1,
                    pvAttribute = darkFlag.pointer,
                    cbAttribute = Int.SIZE_BYTES,
                )
            }

            // Windows 11 rounded window corners (gracefully ignored on Windows 10)
            val cornerPref = IntByReference(DWMWCP_ROUND)
            api.DwmSetWindowAttribute(
                hwnd = hwnd,
                dwAttribute = DWMWA_WINDOW_CORNER_PREFERENCE,
                pvAttribute = cornerPref.pointer,
                cbAttribute = Int.SIZE_BYTES,
            )

            // Windows 11 22H2+ Mica backdrop (gracefully ignored on Windows 10 / 21H2)
            val backdropType = IntByReference(DWMSBT_MAINWINDOW)
            api.DwmSetWindowAttribute(
                hwnd = hwnd,
                dwAttribute = DWMWA_SYSTEMBACKDROP_TYPE,
                pvAttribute = backdropType.pointer,
                cbAttribute = Int.SIZE_BYTES,
            )
        }
    }
}
