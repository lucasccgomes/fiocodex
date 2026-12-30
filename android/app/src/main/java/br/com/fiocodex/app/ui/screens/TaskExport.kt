package br.com.fiocodex.app.ui.screens

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import br.com.fiocodex.app.ui.theme.FioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

@Composable
internal fun SaveTaskPdf(text: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { writeReport(text, it) }
                }.isSuccess
            }
            Toast.makeText(context, if (saved) "PDF salvo" else "Não foi possível salvar o PDF", Toast.LENGTH_SHORT).show()
        }
    }
    TextButton(onClick = { picker.launch("FioCodex-resumo.pdf") }) { Text("PDF", color=FioTheme.palette.primary) }
}

private fun writeReport(text: String, output: OutputStream) {
    val ink = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13f; color = Color.rgb(33, 42, 62) }
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textSize = 18f
        color = Color.rgb(45, 80, 200)
    }
    val body = StaticLayout.Builder.obtain(text, 0, text.length, ink, 505).setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(6f, 1f).build()
    val pdf = PdfDocument()
    try {
        var first = 0
        var page = 1
        while (first < body.lineCount) {
            val start = body.getLineTop(first)
            var end = first + 1
            while (end < body.lineCount && body.getLineBottom(end) - start <= 690) end++
            val sheet = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, page).create())
            with(sheet.canvas) {
                drawText("FioCodex  /  Relatório de execução", 45f, 57f, title)
                drawText("Brasília   ·   $page", 45f, 810f, ink)
                translate(45f, 88f)
                clipRect(0, 0, 505, body.getLineBottom(end-1)-start)
                translate(0f, -start.toFloat())
                body.draw(this)
            }
            pdf.finishPage(sheet)
            first = end
            page++
        }
        pdf.writeTo(output)
    } finally {
        pdf.close()
    }
}
