package com.example.proyecto_integrador;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class TicketCitaActivity extends AppCompatActivity {

    private String folio, paciente, doctor, fecha, hora, motivo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ticket_cita);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        folio = getIntent().getStringExtra("folio");
        paciente = getIntent().getStringExtra("paciente");
        doctor = getIntent().getStringExtra("doctor");
        fecha = getIntent().getStringExtra("fecha");
        hora = getIntent().getStringExtra("hora");
        motivo = getIntent().getStringExtra("motivo");

        if (folio == null || folio.isEmpty()) folio = "OC-" + System.currentTimeMillis() % 100000;
        if (paciente == null) paciente = "Paciente";
        if (doctor == null) doctor = "Especialista";
        if (fecha == null) fecha = "-";
        if (hora == null) hora = "-";
        if (motivo == null) motivo = "Consulta dental";

        ((TextView) findViewById(R.id.tvTicketFolio)).setText("Folio: " + folio);
        ((TextView) findViewById(R.id.tvTicketPaciente)).setText(paciente);
        ((TextView) findViewById(R.id.tvTicketDoctor)).setText(doctor);
        ((TextView) findViewById(R.id.tvTicketFecha)).setText(fecha);
        ((TextView) findViewById(R.id.tvTicketHora)).setText(hora);
        ((TextView) findViewById(R.id.tvTicketMotivo)).setText(motivo);

        Button btnDescargar = findViewById(R.id.btnDescargarTicketPdf);
        Button btnCompartir = findViewById(R.id.btnCompartirTicket);
        Button btnVolver = findViewById(R.id.btnVolverTicket);

        btnDescargar.setOnClickListener(v -> descargarComprobantePdf());
        btnCompartir.setOnClickListener(v -> compartirComprobantePdf());
        btnVolver.setOnClickListener(v -> finish());
    }

    private PdfDocument crearDocumentoPdf() {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(420, 560, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        canvas.drawColor(Color.parseColor("#F4F7FB"));

        Paint cardPaint = new Paint();
        cardPaint.setColor(Color.WHITE);
        canvas.drawRoundRect(24, 24, 396, 536, 20, 20, cardPaint);

        Paint titlePaint = new Paint();
        titlePaint.setColor(Color.parseColor("#0284C7"));
        titlePaint.setTextSize(20f);
        titlePaint.setFakeBoldText(true);
        canvas.drawText("ODONTOCLOUD - COMPROBANTE DE CITA", 44, 70, titlePaint);

        Paint subPaint = new Paint();
        subPaint.setColor(Color.parseColor("#475569"));
        subPaint.setTextSize(13f);
        subPaint.setFakeBoldText(true);
        canvas.drawText("Folio: " + folio, 44, 96, subPaint);

        Paint linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#E2E8F0"));
        linePaint.setStrokeWidth(2f);
        canvas.drawLine(44, 115, 376, 115, linePaint);

        Paint labelPaint = new Paint();
        labelPaint.setColor(Color.parseColor("#64748B"));
        labelPaint.setTextSize(11f);
        labelPaint.setFakeBoldText(true);

        Paint valuePaint = new Paint();
        valuePaint.setColor(Color.parseColor("#1E293B"));
        valuePaint.setTextSize(15f);
        valuePaint.setFakeBoldText(true);

        int y = 150;
        canvas.drawText("PACIENTE", 44, y, labelPaint);
        canvas.drawText(paciente, 44, y + 20, valuePaint);

        y += 60;
        canvas.drawText("ESPECIALISTA", 44, y, labelPaint);
        canvas.drawText(doctor, 44, y + 20, valuePaint);

        y += 60;
        canvas.drawText("FECHA", 44, y, labelPaint);
        canvas.drawText(fecha, 44, y + 20, valuePaint);
        canvas.drawText("HORA", 220, y, labelPaint);
        canvas.drawText(hora, 220, y + 20, valuePaint);

        y += 60;
        canvas.drawText("MOTIVO DE CONSULTA", 44, y, labelPaint);
        canvas.drawText(motivo, 44, y + 20, valuePaint);

        y += 65;
        canvas.drawLine(44, y, 376, y, linePaint);

        Paint statusPaint = new Paint();
        statusPaint.setColor(Color.parseColor("#0D9488"));
        statusPaint.setTextSize(13f);
        statusPaint.setFakeBoldText(true);
        canvas.drawText("Estado: Confirmada - Presenta este folio en recepción", 44, y + 32, statusPaint);

        document.finishPage(page);
        return document;
    }

    private void descargarComprobantePdf() {
        String fileName = "Comprobante_Cita_" + folio + ".pdf";
        PdfDocument document = crearDocumentoPdf();
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    document.writeTo(out);
                }
                Toast.makeText(this, "✅ Guardado en Descargas: " + fileName, Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "No se pudo crear el archivo en Descargas", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error al guardar PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            document.close();
        }
    }

    private void compartirComprobantePdf() {
        String fileName = "Comprobante_Cita_" + folio + ".pdf";
        PdfDocument document = crearDocumentoPdf();
        try {
            File dir = new File(getCacheDir(), "tickets");
            if (!dir.exists()) dir.mkdirs();
            File pdfFile = new File(dir, fileName);

            try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
                document.writeTo(fos);
            }

            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pdfFile
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Comprobante de Cita OdontoCloud (" + folio + ")");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Compartir comprobante de cita"));
        } catch (Exception e) {
            Toast.makeText(this, "Error al compartir comprobante: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            document.close();
        }
    }
}
