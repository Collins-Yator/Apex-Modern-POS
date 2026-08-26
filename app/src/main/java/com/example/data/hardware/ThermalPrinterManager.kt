package com.example.data.hardware

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import com.example.data.local.entity.BusinessProfileEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

object EscPosCommands {
    val INIT = byteArrayOf(0x1B, 0x40) // ESC @
    val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00) // ESC a 0
    val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01) // ESC a 1
    val ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02) // ESC a 2
    val BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01) // ESC E 1
    val BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00) // ESC E 0
    val DOUBLE_HEIGHT_ON = byteArrayOf(0x1B, 0x21, 0x10)
    val DOUBLE_WIDTH_ON = byteArrayOf(0x1B, 0x21, 0x20)
    val DOUBLE_SIZE_ON = byteArrayOf(0x1B, 0x21, 0x30)
    val NORMAL_SIZE = byteArrayOf(0x1B, 0x21, 0x00)
    val FEED_LINE = byteArrayOf(0x0A)
    val FEED_3_LINES = byteArrayOf(0x1B, 0x64, 0x03)
    val CUT_PAPER = byteArrayOf(0x1D, 0x56, 0x41, 0x10) // GS V A 16 (Full cut)
    val KICK_DRAWER = byteArrayOf(0x1B, 0x70, 0x00, 0x19, 0xFA.toByte()) // ESC p 0 25 250
}

class ThermalPrinterManager(private val context: Context) {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun getPairedBluetoothDevices(): List<BluetoothDevice> {
        return try {
            val adapter = BluetoothAdapter.getDefaultAdapter()
            adapter?.bondedDevices?.toList() ?: emptyList()
        } catch (e: SecurityException) {
            emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Formats receipt bytes for ESC/POS thermal printer (58mm = 32 cols, 80mm = 48 cols)
     */
    fun buildEscPosReceipt(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        profile: BusinessProfileEntity
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val cols = if (profile.paperSizeMm == 58) 32 else 48
        val divider = "-".repeat(cols)
        val doubleDivider = "=".repeat(cols)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(sale.timestamp))

        out.write(EscPosCommands.INIT)

        // Header
        out.write(EscPosCommands.ALIGN_CENTER)
        out.write(EscPosCommands.BOLD_ON)
        out.write(EscPosCommands.DOUBLE_SIZE_ON)
        out.write("${profile.businessName}\n".toByteArray(Charsets.UTF_8))
        out.write(EscPosCommands.NORMAL_SIZE)
        out.write(EscPosCommands.BOLD_OFF)

        if (profile.address.isNotBlank()) {
            out.write("${profile.address}\n".toByteArray(Charsets.UTF_8))
        }
        if (profile.phone.isNotBlank()) {
            out.write("Tel: ${profile.phone}\n".toByteArray(Charsets.UTF_8))
        }
        if (profile.taxId.isNotBlank()) {
            out.write("Tax ID: ${profile.taxId}\n".toByteArray(Charsets.UTF_8))
        }

        out.write("$doubleDivider\n".toByteArray(Charsets.UTF_8))
        out.write(EscPosCommands.ALIGN_LEFT)
        out.write("Receipt #: ${sale.receiptNumber}\n".toByteArray(Charsets.UTF_8))
        out.write("Date     : $dateStr\n".toByteArray(Charsets.UTF_8))
        out.write("Cashier  : ${sale.cashierName}\n".toByteArray(Charsets.UTF_8))
        if (!sale.customerName.isNullOrBlank()) {
            out.write("Customer : ${sale.customerName}\n".toByteArray(Charsets.UTF_8))
        }
        out.write("$divider\n".toByteArray(Charsets.UTF_8))

        // Column Headers
        val headerQty = "QTY"
        val headerItem = "ITEM"
        val headerTotal = "TOTAL"
        val itemColWidth = cols - 5 - 9 // 5 for qty, 9 for total
        val colHeader = String.format("%-4s %-${itemColWidth}s %8s", headerQty, headerItem, headerTotal)
        out.write(EscPosCommands.BOLD_ON)
        out.write("$colHeader\n".toByteArray(Charsets.UTF_8))
        out.write(EscPosCommands.BOLD_OFF)
        out.write("$divider\n".toByteArray(Charsets.UTF_8))

        // Line Items
        for (item in items) {
            val name = if (item.productName.length > itemColWidth) {
                item.productName.substring(0, itemColWidth)
            } else {
                item.productName
            }
            val priceStr = String.format(Locale.US, "%.2f", item.lineTotal)
            val line = String.format(Locale.US, "%-4d %-${itemColWidth}s %8s", item.quantity, name, priceStr)
            out.write("$line\n".toByteArray(Charsets.UTF_8))

            if (item.discountPercent > 0) {
                out.write("   (Discount: ${item.discountPercent.toInt()}%)\n".toByteArray(Charsets.UTF_8))
            }
            if (item.variantInfo.isNotBlank()) {
                out.write("   [${item.variantInfo}]\n".toByteArray(Charsets.UTF_8))
            }
        }

        out.write("$divider\n".toByteArray(Charsets.UTF_8))

        // Totals
        val sym = profile.currencySymbol
        out.write(formatRightRow("Subtotal", String.format(Locale.US, "%s%.2f", sym, sale.subtotal), cols).toByteArray(Charsets.UTF_8))

        if (sale.discountAmount > 0) {
            out.write(formatRightRow("Discount", String.format(Locale.US, "-%s%.2f", sym, sale.discountAmount), cols).toByteArray(Charsets.UTF_8))
        }
        if (sale.taxAmount > 0) {
            out.write(formatRightRow("Tax", String.format(Locale.US, "%s%.2f", sym, sale.taxAmount), cols).toByteArray(Charsets.UTF_8))
        }
        if (sale.tipAmount > 0) {
            out.write(formatRightRow("Tip", String.format(Locale.US, "%s%.2f", sym, sale.tipAmount), cols).toByteArray(Charsets.UTF_8))
        }

        out.write("$doubleDivider\n".toByteArray(Charsets.UTF_8))
        out.write(EscPosCommands.BOLD_ON)
        out.write(EscPosCommands.DOUBLE_HEIGHT_ON)
        out.write(formatRightRow("TOTAL", String.format(Locale.US, "%s%.2f", sym, sale.totalAmount), cols).toByteArray(Charsets.UTF_8))
        out.write(EscPosCommands.NORMAL_SIZE)
        out.write(EscPosCommands.BOLD_OFF)
        out.write("$doubleDivider\n".toByteArray(Charsets.UTF_8))

        // Payment Info
        out.write(formatRightRow("Payment Method", sale.paymentMethod.name, cols).toByteArray(Charsets.UTF_8))
        if (sale.amountTendered > 0) {
            out.write(formatRightRow("Tendered", String.format(Locale.US, "%s%.2f", sym, sale.amountTendered), cols).toByteArray(Charsets.UTF_8))
            out.write(formatRightRow("Change Due", String.format(Locale.US, "%s%.2f", sym, sale.changeDue), cols).toByteArray(Charsets.UTF_8))
        }

        out.write("\n".toByteArray(Charsets.UTF_8))

        // Footer
        out.write(EscPosCommands.ALIGN_CENTER)
        if (profile.receiptHeader.isNotBlank()) {
            out.write("${profile.receiptHeader}\n".toByteArray(Charsets.UTF_8))
        }
        if (profile.receiptFooter.isNotBlank()) {
            out.write("${profile.receiptFooter}\n".toByteArray(Charsets.UTF_8))
        }

        out.write(EscPosCommands.FEED_3_LINES)

        if (profile.cashDrawerKick) {
            out.write(EscPosCommands.KICK_DRAWER)
        }
        if (profile.autoCutPaper) {
            out.write(EscPosCommands.CUT_PAPER)
        }

        return out.toByteArray()
    }

    private fun formatRightRow(label: String, value: String, cols: Int): String {
        val spaces = cols - label.length - value.length
        val gap = if (spaces > 0) " ".repeat(spaces) else " "
        return "$label$gap$value\n"
    }

    /**
     * Sends ESC/POS byte payload over Bluetooth Socket
     */
    suspend fun printViaBluetooth(device: BluetoothDevice, data: ByteArray): Result<String> {
        return withContext(Dispatchers.IO) {
            var socket: BluetoothSocket? = null
            var outStream: OutputStream? = null
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()
                outStream = socket.outputStream
                outStream.write(data)
                outStream.flush()
                Result.success("Print command sent to ${device.name ?: "printer"}")
            } catch (e: SecurityException) {
                Result.failure(Exception("Bluetooth permission denied: ${e.message}"))
            } catch (e: Exception) {
                Result.failure(Exception("Printer connection failed: ${e.message}"))
            } finally {
                try { outStream?.close() } catch (_: Exception) {}
                try { socket?.close() } catch (_: Exception) {}
            }
        }
    }

    /**
     * Kicks the cash drawer connected via RJ11 to the printer
     */
    suspend fun openCashDrawer(device: BluetoothDevice): Result<String> {
        return printViaBluetooth(device, EscPosCommands.KICK_DRAWER)
    }

    /**
     * Generates printable plain text receipt for sharing via WhatsApp, SMS, or Email
     */
    fun generatePlainTextReceipt(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        profile: BusinessProfileEntity
    ): String {
        val sym = profile.currencySymbol
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(sale.timestamp))

        val sb = StringBuilder()
        sb.appendLine("🧾 *${profile.businessName}*")
        if (profile.address.isNotBlank()) sb.appendLine(profile.address)
        if (profile.phone.isNotBlank()) sb.appendLine("Tel: ${profile.phone}")
        sb.appendLine("--------------------------------")
        sb.appendLine("Receipt: #${sale.receiptNumber}")
        sb.appendLine("Date: $dateStr")
        sb.appendLine("Cashier: ${sale.cashierName}")
        if (!sale.customerName.isNullOrBlank()) sb.appendLine("Customer: ${sale.customerName}")
        sb.appendLine("--------------------------------")
        for (item in items) {
            sb.appendLine("${item.quantity}x ${item.productName} = $sym${String.format(Locale.US, "%.2f", item.lineTotal)}")
            if (item.discountPercent > 0) sb.appendLine("   (Disc: ${item.discountPercent.toInt()}%)")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Subtotal: $sym${String.format(Locale.US, "%.2f", sale.subtotal)}")
        if (sale.discountAmount > 0) sb.appendLine("Discount: -$sym${String.format(Locale.US, "%.2f", sale.discountAmount)}")
        if (sale.taxAmount > 0) sb.appendLine("Tax: $sym${String.format(Locale.US, "%.2f", sale.taxAmount)}")
        if (sale.tipAmount > 0) sb.appendLine("Tip: $sym${String.format(Locale.US, "%.2f", sale.tipAmount)}")
        sb.appendLine("*TOTAL: $sym${String.format(Locale.US, "%.2f", sale.totalAmount)}*")
        sb.appendLine("Payment: ${sale.paymentMethod.name}")
        if (sale.amountTendered > 0) {
            sb.appendLine("Tendered: $sym${String.format(Locale.US, "%.2f", sale.amountTendered)}")
            sb.appendLine("Change: $sym${String.format(Locale.US, "%.2f", sale.changeDue)}")
        }
        sb.appendLine("--------------------------------")
        if (profile.receiptFooter.isNotBlank()) sb.appendLine(profile.receiptFooter)

        return sb.toString()
    }

    /**
     * Opens Android System Print dialog with a PDF rendering of the receipt
     */
    fun printUsingSystemPrintService(
        activityContext: Context,
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        profile: BusinessProfileEntity
    ) {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(activityContext, "Printing service unavailable", Toast.LENGTH_SHORT).show()
            return
        }

        val printAdapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("Receipt_${sale.receiptNumber}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(300, 600, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                val paint = Paint().apply {
                    color = Color.BLACK
                    textSize = 10f
                    isAntiAlias = true
                }
                val boldPaint = Paint().apply {
                    color = Color.BLACK
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }
                val titlePaint = Paint().apply {
                    color = Color.BLACK
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }

                var y = 30f
                canvas.drawText(profile.businessName, 150f, y, titlePaint)
                y += 18f

                paint.textAlign = Paint.Align.CENTER
                if (profile.address.isNotBlank()) {
                    canvas.drawText(profile.address, 150f, y, paint)
                    y += 14f
                }
                if (profile.phone.isNotBlank()) {
                    canvas.drawText("Tel: ${profile.phone}", 150f, y, paint)
                    y += 14f
                }
                y += 8f
                canvas.drawLine(10f, y, 290f, y, paint)
                y += 16f

                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("Receipt #: ${sale.receiptNumber}", 15f, y, paint)
                y += 14f
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                canvas.drawText("Date: ${dateFormat.format(Date(sale.timestamp))}", 15f, y, paint)
                y += 14f
                canvas.drawText("Cashier: ${sale.cashierName}", 15f, y, paint)
                y += 14f
                if (!sale.customerName.isNullOrBlank()) {
                    canvas.drawText("Customer: ${sale.customerName}", 15f, y, paint)
                    y += 14f
                }
                canvas.drawLine(10f, y, 290f, y, paint)
                y += 16f

                // Items
                canvas.drawText("QTY", 15f, y, boldPaint)
                canvas.drawText("ITEM", 55f, y, boldPaint)
                canvas.drawText("TOTAL", 240f, y, boldPaint)
                y += 14f

                val sym = profile.currencySymbol
                for (item in items) {
                    canvas.drawText("${item.quantity}x", 15f, y, paint)
                    val name = if (item.productName.length > 20) item.productName.take(18) + ".." else item.productName
                    canvas.drawText(name, 55f, y, paint)
                    canvas.drawText("$sym${String.format(Locale.US, "%.2f", item.lineTotal)}", 240f, y, paint)
                    y += 14f
                }

                canvas.drawLine(10f, y, 290f, y, paint)
                y += 16f

                canvas.drawText("Subtotal:", 140f, y, paint)
                canvas.drawText("$sym${String.format(Locale.US, "%.2f", sale.subtotal)}", 240f, y, paint)
                y += 14f

                if (sale.discountAmount > 0) {
                    canvas.drawText("Discount:", 140f, y, paint)
                    canvas.drawText("-$sym${String.format(Locale.US, "%.2f", sale.discountAmount)}", 240f, y, paint)
                    y += 14f
                }
                if (sale.taxAmount > 0) {
                    canvas.drawText("Tax:", 140f, y, paint)
                    canvas.drawText("$sym${String.format(Locale.US, "%.2f", sale.taxAmount)}", 240f, y, paint)
                    y += 14f
                }

                canvas.drawText("TOTAL:", 140f, y, boldPaint)
                canvas.drawText("$sym${String.format(Locale.US, "%.2f", sale.totalAmount)}", 240f, y, boldPaint)
                y += 20f

                paint.textAlign = Paint.Align.CENTER
                if (profile.receiptFooter.isNotBlank()) {
                    canvas.drawText(profile.receiptFooter.take(35), 150f, y, paint)
                }

                pdfDocument.finishPage(page)

                try {
                    val out = FileOutputStream(destination?.fileDescriptor)
                    pdfDocument.writeTo(out)
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                } finally {
                    pdfDocument.close()
                }
            }
        }

        printManager.print("POS_Receipt_${sale.receiptNumber}", printAdapter, PrintAttributes.Builder().build())
    }

    /**
     * Launches standard Android share intent (WhatsApp, SMS, Email, etc.)
     */
    fun shareReceipt(context: Context, receiptText: String, subject: String = "Sales Receipt") {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, receiptText)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share Receipt Via")
        context.startActivity(shareIntent)
    }
}
