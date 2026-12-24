package com.levieby.orbital.presentation

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.*
import com.levieby.orbital.domain.*

/** Android rasterizer. The editor displays this very bitmap and exports it losslessly. */
internal class CardArtwork(private val content: CardContent) {
    private val frame = CardGeometry(content.entries.size)
    private val peachInk = 0xffffbe96.toInt()
    private val paper = 0xfffff1da.toInt()
    private val purple = 0xffc4afff.toInt()
    private val mint = 0xff87edd1.toInt()
    private val ink = 0xff281c40.toInt()
    private val colors = intArrayOf(mint, peachInk, purple, paper, 0xffff82ab.toInt())
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private lateinit var page: Canvas

    private fun paint(color: Int, width: Float = 0f): Paint =
        brush.apply {
            shader = null
            this.color = color
            style = if (width > 0f) Paint.Style.STROKE else Paint.Style.FILL
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
        }

    private fun dot(x: Float, y: Float, r: Float, c: Int) = page.drawCircle(x, y, r, paint(c))

    private fun spark(x: Float, y: Float, r: Float, c: Int) {
        val star =
            Path().apply {
                moveTo(x, y - r)
                quadTo(x + r * .12f, y - r * .12f, x + r * .86f, y)
                quadTo(x + r * .12f, y + r * .12f, x, y + r)
                quadTo(x - r * .12f, y + r * .12f, x - r * .86f, y)
                quadTo(x - r * .12f, y - r * .12f, x, y - r)
            }
        page.drawPath(star, paint(c))
    }

    /** Center multi-script text with measured wrapping, never ellipsize the shared message. */
    private fun text(
        value: String,
        x: Float,
        y: Float,
        width: Int,
        height: Int,
        size: Int,
        color: Int,
        font: String = "sans-serif-black",
        bold: Boolean = true,
    ) {
        if (value.isBlank()) return
        val p =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                typeface = Typeface.create(font, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
        for (s in size downTo 24 step 2) {
            p.textSize = s.toFloat()
            val layout =
                StaticLayout.Builder.obtain(value, 0, value.length, p, width)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setIncludePad(true)
                    .build()
            if (
                layout.height > height ||
                    (0 until layout.lineCount).any { layout.getLineWidth(it) > width + 1f }
            )
                continue
            page.withTranslation(x - width / 2f, y - layout.height / 2f) { layout.draw(this) }
            return
        }
        throw IllegalArgumentException("Shorten the name or message to fit the card.")
    }

    fun draw(): Bitmap {
        require(frame.height <= CardGeometry.MAX_HEIGHT) {
            "Select fewer celebrations to fit the card."
        }
        val bitmap = createBitmap(frame.width, frame.height)
        page = Canvas(bitmap)
        val h = frame.height.toFloat()
        page.drawPaint(
            paint(ink).apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        450f,
                        h,
                        intArrayOf(0xff17132e.toInt(), 0xff392762.toInt(), 0xff211934.toInt()),
                        null,
                        Shader.TileMode.CLAMP,
                    )
            }
        )
        val stars = PortraitStars(content.entries.map { it.planet })
        repeat(125) {
            val x = stars.next(1080)
            val y = stars.next(frame.height)
            if (x < 70 || x > 1010 || y < 660)
                dot(x.toFloat(), y.toFloat(), 1f + stars.next(301) / 100f, 0x55ffeed7)
        }
        page.drawRoundRect(30f, 30f, 1050f, h - 30, 65f, 65f, paint(0x50cbb0ff, 3f))
        if (content.joint) together() else single(content.entries.single())
        val top = frame.messageTop.toFloat()
        page.drawLine(225f, top, 478f, top, paint(0x66d9c6ff, 2f))
        page.drawLine(602f, top, 855f, top, paint(0x66d9c6ff, 2f))
        spark(540f, top, 23f, peachInk)
        if (content.message.isNotEmpty())
            text(content.message, 540f, top + 104, 898, 154, 50, paper, "sans-serif-medium", false)
        val brandY = h - 81
        text("O R B I T A L", 540f, brandY, 400, 60, 29, purple)
        dot(392f, brandY, 5f, mint)
        dot(688f, brandY, 5f, mint)
        return bitmap
    }

    private fun single(item: CardMilestone) {
        val color = item.planet.color.toInt()
        page.drawCircle(
            540f,
            406f,
            482f,
            paint(color).apply {
                shader =
                    RadialGradient(
                        540f,
                        406f,
                        482f,
                        (color and 0xffffff) or 0x73000000,
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
            },
        )
        page.withRotation(-18f, 540f, 382f) {
            page.drawOval(62f, 206f, 1018f, 558f, paint(0x60dfcaff, 4f))
            dot(89f, 440f, 17f, mint)
            dot(978f, 311f, 12f, peachInk)
        }
        val sparks = PortraitStars(item.planet)
        repeat(2) { side ->
            page.withSave {
                if (side == 1) page.scale(-1f, 1f, 540f, 340f)
                page.translate(sparks.next(75) - 37f, sparks.next(61) - 30f)
                spark(180f, 215f, 40f, if (side == 0) mint else peachInk)
                spark(280f + sparks.next(61) - 30f, 116f, 17f, paper)
                spark(142f, 417f + sparks.next(61) - 30f, 21f, purple)
                spark(250f + sparks.next(61) - 30f, 625f, 22f, paper)
                page.drawLine(190f, 524f, 208f, 499f, paint(colors[side + 1], 13f))
                page.drawLine(284f, 263f, 264f, 246f, paint(colors[side + 3], 12f))
                dot(126f, 301f, 10f, peachInk)
            }
        }
        planet(item.planet, 540f, 352f, if (item.planet == Planet.URANUS) 174f else 210f)
        text(item.name, 540f, 747f, 880, 142, 94, paper)
        text("Happy " + ordinal(item.number), 540f, 882f, 870, 116, 82, purple, "serif")
        text(item.planet.title + " " + item.occasion + "!", 540f, 987f, 932, 127, 92, peachInk)
    }

    private fun together() {
        spark(132f, 140f, 32f, mint)
        spark(948f, 140f, 32f, peachInk)
        text("A cosmic", 540f, 121f, 760, 110, 76, purple, "serif")
        text("coincidence!", 540f, 219f, 900, 128, 108, paper)
        content.entries.forEachIndexed { index, item ->
            val y = frame.rowTop(index) + 163f
            val even = index % 2 == 0
            page.drawRoundRect(69f, y - 159f, 1011f, y + 159f, 54f, 54f, paint(0x17cec0ff))
            planet(
                item.planet,
                if (even) 264f else 816f,
                y,
                when {
                    item.planet.family == Family.COMET -> 84f
                    item.planet == Planet.URANUS || item.planet == Planet.SATURN -> 86f
                    else -> 97f
                },
            )
            val x = if (even) 703f else 377f
            text(item.name, x, y - 52f, 538, 142, 75, paper)
            text(
                item.label,
                x,
                y + 77f,
                535,
                112,
                48,
                if (even) peachInk else mint,
                "sans-serif-medium",
            )
            val sparks = PortraitStars(item.planet)
            val inset = 110f + sparks.next(32)
            spark(if (even) inset else 1080f - inset, y - 124f + sparks.next(43), 15f, purple)
        }
    }

    private fun planet(p: Planet, x: Float, y: Float, r: Float) {
        page.save()
        page.translate(x, y)
        page.scale(r / 100f, r / 100f)
        val c = p.color.toInt()
        val ring = p == Planet.SATURN || p == Planet.URANUS
        val orbit = RectF(-162f, -31f, 162f, 47f)
        if (p.family == Family.COMET) {
            page.withTranslation(0f, 32f) {
                page.drawLine(36f, -15f, 168f, -102f, paint((c and 0xffffff) or 0x66000000, 43f))
                page.drawLine(30f, -12f, 155f, -122f, paint(paper, 9f))
                page.drawLine(47f, 4f, 167f, -65f, paint(c, 12f))
                spark(129f, -125f, 12f, mint)
            }
        }
        // Pivot above the globe so the entire hat and rings fit the portrait, even for Venus.
        page.rotate(-(p.obliquity ?: 0.0).toFloat())
        page.translate(0f, 32f)
        if (ring) page.drawOval(orbit, paint(purple, 13f))
        dot(0f, 6f, 101f, 0x4422183a)
        dot(0f, 0f, 100f, c)
        page.save()
        page.clipPath(Path().apply { addCircle(0f, 0f, 100f, Path.Direction.CW) })
        when (p) {
            Planet.PLUTO -> {
                val heart =
                    Path().apply {
                        moveTo(23f, -27f)
                        cubicTo(-55f, -70f, 8f, -100f, 23f, -70f)
                        cubicTo(40f, -103f, 96f, -65f, 23f, -27f)
                    }
                page.drawPath(heart, paint(paper))
                page.drawOval(-110f, 55f, 15f, 83f, paint(0x66a55348))
            }
            Planet.CERES,
            Planet.ERIS -> {
                dot(-51f, -46f, 26f, 0x401a1735)
                dot(-49f, -45f, 12f, paper)
                dot(51f, 53f, 17f, 0x401a1735)
                dot(48f, 51f, 6f, paper)
                if (p == Planet.ERIS) page.drawOval(-90f, 65f, 80f, 105f, paint(paper))
            }
            Planet.HAUMEA,
            Planet.MAKEMAKE -> {
                page.drawLine(-102f, -18f, 95f, -66f, paint(0x99fff1da.toInt(), 24f))
                page.drawLine(-101f, 89f, 104f, 48f, paint(0x40281c40, 16f))
                if (p == Planet.MAKEMAKE) dot(-42f, -47f, 24f, 0x70823838)
            }
            Planet.HALLEY,
            Planet.ENCKE,
            Planet.CHURYUMOV,
            Planet.TEMPEL,
            Planet.SWIFT_TUTTLE -> {
                dot(-53f, -40f, 20f, 0x4039225a)
                dot(-25f, -55f, 9f, 0x5039225a)
                dot(50f, 54f, 18f, 0x4039225a)
                spark(-49f, 50f, 12f, paper)
            }
            Planet.EARTH -> {
                page.drawColor(0xff65b8ed.toInt())
                val land = 0xff7ed6a6.toInt()
                page.drawRoundRect(-105f, -81f, -19f, -18f, 25f, 25f, paint(land))
                dot(-66f, -17f, 27f, land)
                page.drawOval(36f, -55f, 119f, 10f, paint(land))
                page.drawOval(-70f, 39f, 4f, 120f, paint(land))
            }
            Planet.MARS -> {
                page.drawOval(-120f, 51f, 51f, 80f, paint(0x32a12425))
                dot(-60f, -41f, 20f, 0x40ad3232)
                dot(-30f, -55f, 8f, 0x50ad3232)
                dot(67f, 48f, 15f, 0x40ad3232)
                page.drawOval(-59f, -115f, 77f, -74f, paint(paper))
            }
            Planet.MERCURY ->
                for ((dx, dy, size) in
                    listOf(
                        Triple(-63f, -27f, 18f),
                        Triple(53f, 58f, 21f),
                        Triple(-27f, 74f, 9f),
                        Triple(63f, -45f, 11f),
                    )) {
                    dot(dx, dy, size, 0x480f0e26)
                    dot(dx + 2, dy + 4, size - 3, 0x50fff0ce)
                }
            Planet.JUPITER,
            Planet.SATURN -> {
                for (i in -4..4) page.drawRect(
                    -100f,
                    22f * i,
                    100f,
                    22f * i + 11,
                    paint(if (i % 2 == 0) 0x4afff8d5 else 0x308b4232),
                )
                if (p == Planet.JUPITER) page.drawOval(8f, 48f, 79f, 79f, paint(0xffc96e50.toInt()))
            }
            Planet.VENUS ->
                for (i in -2..2) {
                    val start = i * 35f
                    val cloud =
                        Path().apply {
                            moveTo(-111f, start)
                            cubicTo(-40f, start + 50, 38f, start - 50, 109f, start + 10)
                        }
                    page.drawPath(cloud, paint(0x73fff2c0, 14f))
                }
            Planet.URANUS -> {
                page.drawOval(-97f, -13f, 116f, 55f, paint(0x459bfff9))
                page.drawOval(-105f, 62f, 85f, 73f, paint(0x448c7ccd))
            }
            Planet.NEPTUNE -> {
                page.drawColor(0xff7589ee.toInt())
                for (i in -2..2) page.drawOval(
                    -170f,
                    i * 32f,
                    135f,
                    i * 32f + 15f,
                    paint(0x63554abe),
                )
                page.drawOval(-77f, -55f, -5f, -30f, paint(0xff5458b1.toInt()))
            }
        }
        page.drawCircle(
            0f,
            0f,
            100f,
            paint(c).apply {
                shader =
                    RadialGradient(
                        -30f,
                        -45f,
                        144f,
                        intArrayOf(0x42ffffff, 0x00ffffff, 0x382c1241),
                        floatArrayOf(0f, .67f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            },
        )
        page.restore()
        if (ring) {
            page.drawArc(orbit, 0f, 180f, false, paint(paper, 13f))
        }
        listOf(-1f, 1f).forEach { side ->
            dot(side * 51f, 16f, 10f, 0x99ff6b87.toInt())
            dot(side * 31f, -3f, 9f, ink)
            dot(side * 31f - 2f, -6f, 2.6f, paper)
        }
        page.drawArc(-15f, -2f, 15f, 23f, 10f, 160f, false, paint(ink, 6f))
        page.save()
        page.translate(14f, -80f)
        page.rotate(13f)
        val hat =
            Path().apply {
                moveTo(-48f, 0f)
                lineTo(0f, -85f)
                lineTo(48f, 0f)
                quadTo(0f, 13f, -48f, 0f)
            }
        page.drawPath(hat, paint(0xfffa7b9a.toInt()))
        page.save()
        page.clipPath(hat)
        page.drawLine(-49f, -69f, 50f, -26f, paint(purple, 15f))
        page.drawLine(-40f, -37f, 47f, -2f, paint(paper, 11f))
        page.restore()
        dot(0f, -85f, 11f, 0xffffdd7b.toInt())
        page.drawLine(-47f, 1f, 47f, 1f, paint(paper, 7f))
        page.restore()
        page.restore()
    }
}
