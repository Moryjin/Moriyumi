package com.moryjin.vaelith.desktop.win32

import java.awt.BasicStroke
import java.awt.Color
import java.awt.EventQueue
import java.awt.GradientPaint
import java.awt.GraphicsEnvironment
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.geom.Path2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage

/**
 * Windows System Tray icon, RTL Arabic context menu, and native balloon/toast notification bridge.
 *
 * Degrades gracefully without throwing in headless environments or platforms where
 * [SystemTray.isSupported] is `false`.
 */
class WindowsTrayAndToast(
    private val onShowWindow: () -> Unit,
    private val onQuickNote: () -> Unit,
    private val onLockNow: () -> Unit,
    private val onExitApp: () -> Unit,
) : AutoCloseable {

    private val lock = Any()
    private var trayIcon: TrayIcon? = null
    private var closed: Boolean = false

    fun install(): Boolean = synchronized(lock) {
        if (closed) return false
        if (trayIcon != null) return true
        if (GraphicsEnvironment.isHeadless()) return false
        val supported = runCatching { SystemTray.isSupported() }.getOrDefault(false)
        if (!supported) return false

        return runCatching {
            val tray = SystemTray.getSystemTray()
            val popup = PopupMenu().apply {
                add(MenuItem("فتح فاليث").apply {
                    addActionListener { dispatchSafe(onShowWindow) }
                })
                add(MenuItem("ملاحظة سريعة").apply {
                    addActionListener { dispatchSafe(onQuickNote) }
                })
                add(MenuItem("قفل الخزنة").apply {
                    addActionListener { dispatchSafe(onLockNow) }
                })
                addSeparator()
                add(MenuItem("إغلاق نهائي").apply {
                    addActionListener { dispatchSafe(onExitApp) }
                })
            }

            val icon = TrayIcon(renderVaelithEmblem(), "VÆLITH — فاليث", popup).apply {
                isImageAutoSize = true
                // On Windows AWT, TrayIcon ActionListener triggers on double-click
                addActionListener { dispatchSafe(onShowWindow) }
            }

            tray.add(icon)
            trayIcon = icon
            true
        }.getOrDefault(false)
    }

    fun showNotification(title: String, message: String) {
        val icon = synchronized(lock) { trayIcon } ?: return
        val safeTitle = title.ifBlank { "VÆLITH" }
        val safeMessage = message.ifBlank { "تذكير فاليث" }
        val action = Runnable {
            runCatching {
                icon.displayMessage(safeTitle, safeMessage, TrayIcon.MessageType.INFO)
            }
        }
        if (EventQueue.isDispatchThread()) {
            action.run()
        } else {
            runCatching { EventQueue.invokeLater(action) }
        }
    }

    override fun close() {
        val iconToRemove = synchronized(lock) {
            closed = true
            val current = trayIcon
            trayIcon = null
            current
        } ?: return

        runCatching {
            if (!GraphicsEnvironment.isHeadless() && SystemTray.isSupported()) {
                SystemTray.getSystemTray().remove(iconToRemove)
            }
        }
    }

    private fun dispatchSafe(callback: () -> Unit) {
        runCatching { callback() }
    }

    internal companion object {
        fun renderVaelithEmblem(size: Int = 64): BufferedImage {
            val clamped = size.coerceIn(16, 128)
            val image = BufferedImage(clamped, clamped, BufferedImage.TYPE_INT_ARGB)
            val g = image.createGraphics()
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

                val pad = clamped * 0.06f
                val boxSize = clamped - pad * 2f
                val arc = clamped * 0.28f

                // Deep obsidian-glass rounded emblem backdrop
                val bgRect = RoundRectangle2D.Float(pad, pad, boxSize, boxSize, arc, arc)
                g.paint = GradientPaint(
                    pad,
                    pad,
                    Color(0x16, 0x13, 0x29),
                    clamped - pad,
                    clamped - pad,
                    Color(0x0B, 0x16, 0x26),
                )
                g.fill(bgRect)

                // Luminous violet-to-cyan rim
                g.paint = GradientPaint(
                    pad,
                    pad,
                    Color(0xA7, 0x8B, 0xFA),
                    clamped - pad,
                    clamped - pad,
                    Color(0x38, 0xBD, 0xF8),
                )
                g.stroke = BasicStroke((clamped * 0.06f).coerceAtLeast(1.2f))
                g.draw(bgRect)

                // Crisp geometric "V" VÆLITH glyph
                val vPath = Path2D.Float().apply {
                    moveTo(clamped * 0.26f, clamped * 0.28f)
                    lineTo(clamped * 0.50f, clamped * 0.74f)
                    lineTo(clamped * 0.74f, clamped * 0.28f)
                }
                g.paint = GradientPaint(
                    clamped * 0.26f,
                    clamped * 0.28f,
                    Color(0xF8, 0xFA, 0xFC),
                    clamped * 0.74f,
                    clamped * 0.74f,
                    Color(0x7D, 0xD3, 0xFC),
                )
                g.stroke = BasicStroke(
                    (clamped * 0.11f).coerceAtLeast(2.0f),
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND,
                )
                g.draw(vPath)
            } finally {
                g.dispose()
            }
            return image
        }
    }
}
