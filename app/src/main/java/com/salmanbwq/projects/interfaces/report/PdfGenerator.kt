package com.salmanbwq.projects.interfaces.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f
    private const val LINE_HEIGHT = 20f


    private val COLOR_PRIMARY = Color.rgb(25, 118, 210)
    private val COLOR_ERROR = Color.rgb(211, 47, 47)
    private val COLOR_SURFACE = Color.rgb(245, 245, 245)
    private val COLOR_TEXT = Color.rgb(33, 33, 33)
    private val COLOR_SUBTEXT = Color.rgb(117, 117, 117)
    private val COLOR_DIVIDER = Color.rgb(224, 224, 224)


    private fun sectionPaint() = Paint().apply {
        color = COLOR_PRIMARY
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }

    private fun bodyPaint() = Paint().apply {
        color = COLOR_TEXT
        textSize = 11f
        typeface = Typeface.DEFAULT
        isAntiAlias = true
    }

    private fun subPaint() = Paint().apply {
        color = COLOR_SUBTEXT
        textSize = 10f
        typeface = Typeface.DEFAULT
        isAntiAlias = true
    }

    private fun boldPaint() = Paint().apply {
        color = COLOR_TEXT
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }

    private fun errorPaint() = Paint().apply {
        color = COLOR_ERROR
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }

    private fun dividerPaint() = Paint().apply {
        color = COLOR_DIVIDER
        strokeWidth = 1f
        isAntiAlias = true
    }

    private fun bgPaint(color: Int) = Paint().apply {
        this.color = color
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    fun generate(
        context: Context,
        vehicle: Vehicle,
        dtcHistory: List<DtcRecord>,
        sessions: List<DrivingSession>,
        period: ReportPeriod
    ): String {
        val document = PdfDocument()
        val pages = mutableListOf<PdfDocument.Page>()
        var pageNum = 1
        var y = 0f
        var canvas: Canvas

        fun newPage(): Canvas {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create()
            val page = document.startPage(pageInfo)
            pages.add(page)
            y = MARGIN
            return page.canvas
        }

        fun checkPageBreak(needed: Float, currentCanvas: Canvas): Canvas {
            return if (y + needed > PAGE_HEIGHT - MARGIN) {
                document.finishPage(pages.last())
                newPage()
            } else currentCanvas
        }

        canvas = newPage()


        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 80f, bgPaint(COLOR_PRIMARY))
        canvas.drawText("Informe de Diagnóstico OBD2", MARGIN, 38f, Paint().apply {
            color = Color.WHITE; textSize = 20f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias =
            true
        })
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText(
            "Generado: $dateStr  ·  Periodo: ${period.label}",
            MARGIN,
            60f,
            Paint().apply {
                color = Color.WHITE; textSize = 10f; isAntiAlias = true
            })
        y = 100f


        canvas = checkPageBreak(100f, canvas)
        canvas.drawText("VEHÍCULO", MARGIN, y, sectionPaint())
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint())
        y += LINE_HEIGHT

        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 70f, bgPaint(COLOR_SURFACE))
        y += 12f
        canvas.drawText("Marca / Modelo:", MARGIN + 12f, y, subPaint())
        canvas.drawText("${vehicle.brand} ${vehicle.model} (${vehicle.year})", 200f, y, boldPaint())
        y += LINE_HEIGHT
        canvas.drawText("Combustible:", MARGIN + 12f, y, subPaint())
        canvas.drawText(vehicle.fuel, 200f, y, bodyPaint())
        y += LINE_HEIGHT
        canvas.drawText("VIN:", MARGIN + 12f, y, subPaint())
        canvas.drawText(vehicle.vin, 200f, y, bodyPaint())
        y += LINE_HEIGHT + 12f + 20f

        canvas = checkPageBreak(60f, canvas)
        canvas.drawText("HISTORIAL DE FALLOS (DTCs)", MARGIN, y, sectionPaint())
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint())
        y += LINE_HEIGHT

        if (dtcHistory.isEmpty()) {
            canvas.drawText("Sin fallos registrados", MARGIN, y, subPaint())
            y += LINE_HEIGHT + 20f
        } else {
            dtcHistory.take(10).forEach { record ->
                canvas = checkPageBreak(LINE_HEIGHT * (record.codes.size + 2) + 10f, canvas)
                canvas.drawText("Escaneado: ${record.scanDate}", MARGIN, y, subPaint())
                y += LINE_HEIGHT
                record.codes.forEach { code ->
                    canvas.drawText("  •  $code", MARGIN + 12f, y, errorPaint())
                    y += LINE_HEIGHT
                }
                y += 8f
            }
            if (dtcHistory.size > 10) {
                canvas.drawText(
                    "... y ${dtcHistory.size - 10} registros más",
                    MARGIN,
                    y,
                    subPaint()
                )
                y += LINE_HEIGHT
            }
            y += 12f
        }

        canvas = checkPageBreak(60f, canvas)
        canvas.drawText(
            "RESUMEN DE CONDUCCIÓN — ${period.label.uppercase()}",
            MARGIN,
            y,
            sectionPaint()
        )
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint())
        y += LINE_HEIGHT

        if (sessions.isEmpty()) {
            canvas.drawText("Sin sesiones registradas en este periodo", MARGIN, y, subPaint())
            y += LINE_HEIGHT + 20f
        } else {
            val totalKm = sessions.sumOf { it.distanceKm.toDouble() }
            val avgSpeed = sessions.map { it.avgSpeed }.average()
            val fuelConsumed = sessions.sumOf { it.fuelConsumed.toDouble() }
            val maxSpeed = sessions.maxOf { it.maxSpeed }
            val totalTime = sessions.sumOf { it.durationSeconds }
            val hours = totalTime / 3600
            val minutes = (totalTime % 3600) / 60

            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 130f, bgPaint(COLOR_SURFACE))
            y += 12f

            fun statRow(label: String, value: String) {
                canvas.drawText(label, MARGIN + 12f, y, subPaint())
                canvas.drawText(value, 250f, y, boldPaint())
                y += LINE_HEIGHT
            }

            statRow("Sesiones grabadas:", "${sessions.size}")
            statRow("Distancia total:", "%.1f km".format(totalKm))
            statRow("Tiempo total:", "${hours}h ${minutes}min")
            statRow("Velocidad media:", "%.0f km/h".format(avgSpeed))
            statRow("Velocidad máxima:", "$maxSpeed km/h")
            statRow("Combustible consumido:", "%.1f%%".format(fuelConsumed))
            y += 20f


            canvas = checkPageBreak(40f, canvas)
            canvas.drawText("DETALLE DE SESIONES", MARGIN, y, sectionPaint())
            y += 6f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint())
            y += LINE_HEIGHT


            canvas.drawRect(MARGIN, y - 14f, PAGE_WIDTH - MARGIN, y + 4f, bgPaint(COLOR_PRIMARY))
            val headerPaint = Paint().apply {
                color = Color.WHITE; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias =
                true
            }
            canvas.drawText("Fecha", MARGIN + 8f, y, headerPaint)
            canvas.drawText("Km", 230f, y, headerPaint)
            canvas.drawText("Vel. media", 290f, y, headerPaint)
            canvas.drawText("Combustible", 390f, y, headerPaint)
            y += LINE_HEIGHT

            sessions.forEachIndexed { index, session ->
                canvas = checkPageBreak(LINE_HEIGHT + 4f, canvas)
                if (index % 2 == 0) {
                    canvas.drawRect(
                        MARGIN,
                        y - 14f,
                        PAGE_WIDTH - MARGIN,
                        y + 4f,
                        bgPaint(COLOR_SURFACE)
                    )
                }
                val sessionDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(Date(session.startTime))
                canvas.drawText(sessionDate, MARGIN + 8f, y, bodyPaint())
                canvas.drawText("%.1f km".format(session.distanceKm), 230f, y, bodyPaint())
                canvas.drawText("%.0f km/h".format(session.avgSpeed), 290f, y, bodyPaint())
                canvas.drawText("%.1f%%".format(session.fuelConsumed), 390f, y, bodyPaint())
                y += LINE_HEIGHT + 4f
            }
        }

        canvas = checkPageBreak(30f, canvas)
        y = PAGE_HEIGHT - MARGIN
        canvas.drawLine(MARGIN, y - 20f, PAGE_WIDTH - MARGIN, y - 20f, dividerPaint())
        canvas.drawText(
            "Generado por OBD2 Scanner  ·  ${vehicle.brand} ${vehicle.model}  ·  VIN: ${vehicle.vin}",
            MARGIN, y, subPaint()
        )

        document.finishPage(pages.last())

        val fileName = "informe_${vehicle.vin}_${System.currentTimeMillis()}.pdf"
        val file = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
            fileName
        )
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()

        return file.absolutePath
    }
}