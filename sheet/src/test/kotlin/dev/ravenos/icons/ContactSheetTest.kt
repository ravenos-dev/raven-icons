package dev.ravenos.icons

import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rasterises the *generated drawable XML* (not the source SVG) with java.awt and writes a contact sheet. */
class ContactSheetTest {
    private val dir = File("../icons/src/main/res/drawable")

    private class P(val path: Path2D.Double, val stroke: Boolean, val width: Float, val round: Boolean)

    private fun parse(f: File): List<P> {
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }.newDocumentBuilder().parse(f)
        val nodes = doc.getElementsByTagName("path")
        return (0 until nodes.length).map { i ->
            val e = nodes.item(i) as org.w3c.dom.Element
            val p = Path2D.Double(Path2D.WIND_NON_ZERO)
            val t = Regex("[MLCZ]|-?[0-9.]+").findAll(e.getAttribute("android:pathData")).map { it.value }.toList()
            var k = 0
            fun n() = t[k++].toDouble()
            while (k < t.size) when (t[k++]) {
                "M" -> p.moveTo(n(), n()); "L" -> p.lineTo(n(), n())
                "C" -> p.curveTo(n(), n(), n(), n(), n(), n()); "Z" -> p.closePath()
            }
            val stroke = e.hasAttribute("android:strokeColor")
            P(p, stroke, e.getAttribute("android:strokeWidth").ifEmpty { "0" }.toFloat(),
                e.getAttribute("android:strokeLineCap") == "round" && e.getAttribute("android:strokeLineJoin") == "round")
        }
    }

    private fun draw(g: java.awt.Graphics2D, ps: List<P>, ox: Int, oy: Int, s: Double) {
        val old = g.transform
        g.translate(ox, oy); g.scale(s, s)
        g.color = Color.BLACK
        for (p in ps) {
            if (p.stroke) { g.stroke = BasicStroke(p.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(p.path) }
            else g.fill(p.path)
        }
        g.transform = old
    }

    @Test
    fun contactSheetAndStrokeSanity() {
        val picks = listOf(
            "house", "settings", "bell", "camera", "phone", "mail", "wifi", "battery-full", "bluetooth", "lock",
            "search", "user", "calendar", "clock", "map-pin", "folder", "download", "share-2", "trash-2", "heart",
        )
        val lucide = picks.map { "ic_lucide_" + it.replace('-', '_') }
        val material = listOf("home", "settings", "notifications", "photo_camera", "phone", "mail", "wifi", "battery_full",
            "bluetooth", "lock", "search", "person", "event", "schedule", "place", "folder", "download", "share", "delete", "favorite")
            .map { "ic_material_$it" }
        val names = (lucide + material).filter { File(dir, "$it.xml").exists() }
        assertTrue("expected >= 36 icons, got ${names.size}", names.size >= 36)

        val cell = 96; val cols = 8; val rows = (names.size + cols - 1) / cols
        val img = BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.color = Color.WHITE; g.fillRect(0, 0, img.width, img.height)
        names.forEachIndexed { i, n -> draw(g, parse(File(dir, "$n.xml")), (i % cols) * cell + 12, (i / cols) * cell + 12, 3.0) }
        g.dispose()
        val out = File("build/reports/contact-sheet.png"); out.parentFile.mkdirs(); ImageIO.write(img, "png", out)

        // Stroked icons must stay outlines: ink coverage of the 24x24 box well under a filled blob.
        var checked = 0
        dir.listFiles { f -> f.name.startsWith("ic_lucide_") }!!.sortedBy { it.name }.forEach { f ->
            val ps = parse(f)
            assertTrue("${f.name}: lucide must be stroked, round caps/joins, width 2", ps.all { it.stroke && it.width == 2f && it.round })
            val im = BufferedImage(48, 48, BufferedImage.TYPE_INT_RGB)
            val gg = im.createGraphics(); gg.color = Color.WHITE; gg.fillRect(0, 0, 48, 48)
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            draw(gg, ps, 0, 0, 2.0); gg.dispose()
            var ink = 0
            for (y in 0 until 48) for (x in 0 until 48) if ((im.getRGB(x, y) and 0xFF) < 128) ink++
            assertTrue("${f.name}: ink ${ink * 100 / 2304}% looks like a filled blob", ink < 2304 * 0.6)
            checked++
        }
        println("stroke sanity checked $checked lucide icons; sheet: ${out.absolutePath}")
    }
}
