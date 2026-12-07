package com.example.proyecto_integrador;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrarDiagnosticoActivity extends AppCompatActivity {

    private Spinner spinnerCitas;
    private EditText etProcedimiento, etMedicamentos, etMedNombre, etMedDosis, etMedFrecuencia, etMedDuracion;
    private Button btnGuardar;
    private DatabaseHelper dbHelper;
    private ArrayList<String> listaCitasStr;
    private String nombrePaciente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_diagnostico);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        dbHelper = new DatabaseHelper(this);
        nombrePaciente = getIntent().getStringExtra("nombre_paciente");
        if (nombrePaciente == null) {
            nombrePaciente = "Paciente General";
        }

        spinnerCitas = findViewById(R.id.spinnerCitasPaciente);
        etProcedimiento = findViewById(R.id.etProcedimientoClinico);
        etMedicamentos = findViewById(R.id.etMedicamentosClinico);
        etMedNombre = findViewById(R.id.etMedNombre);
        etMedDosis = findViewById(R.id.etMedDosis);
        etMedFrecuencia = findViewById(R.id.etMedFrecuencia);
        etMedDuracion = findViewById(R.id.etMedDuracion);
        btnGuardar = findViewById(R.id.btnGuardarDiagnosticoFinal);

        cargarCitasEnSpinner();

        btnGuardar.setOnClickListener(v -> guardarDiagnostico());
    }

    private void cargarCitasEnSpinner() {
        listaCitasStr = new ArrayList<>();
        Cursor cursor = dbHelper.obtenerCitas();

        if (cursor == null || cursor.getCount() == 0) {
            listaCitasStr.add("Sin citas previas registradas");
        } else {
            while (cursor.moveToNext()) {
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));
                String hora = cursor.getString(cursor.getColumnIndexOrThrow("hora"));
                String motivo = cursor.getString(cursor.getColumnIndexOrThrow("motivo"));
                listaCitasStr.add("Cita: " + fecha + " [" + hora + "] - " + motivo);
            }
        }
        if (cursor != null) {
            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, listaCitasStr);
        spinnerCitas.setAdapter(adapter);
    }

    private void guardarDiagnostico() {
        String procedimiento = etProcedimiento.getText().toString().trim();
        String notasExtra = etMedicamentos.getText().toString().trim();
        String medNombre = etMedNombre.getText().toString().trim();
        String medDosis = etMedDosis.getText().toString().trim();
        String medFrecStr = etMedFrecuencia.getText().toString().trim();
        String medDurStr = etMedDuracion.getText().toString().trim();

        String citaSeleccionada = spinnerCitas.getSelectedItem() != null ? spinnerCitas.getSelectedItem().toString() : "Sin cita";

        if (procedimiento.isEmpty()) {
            Toast.makeText(this, "El procedimiento realizado es obligatorio", Toast.LENGTH_SHORT).show();
            return;
        }

        String fechaActual = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

        int frecuenciaHoras = 8;
        int duracionDias = 5;
        if (!medFrecStr.isEmpty()) {
            try {
                frecuenciaHoras = Math.max(1, Integer.parseInt(medFrecStr));
            } catch (NumberFormatException ignored) {
            }
        }
        if (!medDurStr.isEmpty()) {
            try {
                duracionDias = Math.max(1, Integer.parseInt(medDurStr));
            } catch (NumberFormatException ignored) {
            }
        }

        StringBuilder medicamentosResumen = new StringBuilder();
        if (!medNombre.isEmpty()) {
            dbHelper.insertarReceta(nombrePaciente, medNombre, medDosis, frecuenciaHoras, duracionDias, fechaActual);
            medicamentosResumen.append(medNombre);
            if (!medDosis.isEmpty()) medicamentosResumen.append(" (").append(medDosis).append(")");
            medicamentosResumen.append(" - Cada ").append(frecuenciaHoras).append(" hrs por ").append(duracionDias).append(" días");
        }
        if (!notasExtra.isEmpty()) {
            if (medicamentosResumen.length() > 0) medicamentosResumen.append(" | ");
            medicamentosResumen.append(notasExtra);
        }

        String medicamentosFinal = medicamentosResumen.toString();

        // Guardar en SQLite local
        boolean guardadoTabla = dbHelper.insertarDiagnostico(nombrePaciente, citaSeleccionada, procedimiento, medicamentosFinal, fechaActual);
        String tratamientoCompleto = "📅 " + citaSeleccionada + "\n🦷 Proc: " + procedimiento +
                (medicamentosFinal.isEmpty() ? "" : "\n💊 Receta: " + medicamentosFinal);
        dbHelper.actualizarTratamientoPaciente(nombrePaciente, tratamientoCompleto);

        // Enviar también a la API REST central
        Map<String, Object> diagData = new HashMap<>();
        diagData.put("cita_info", citaSeleccionada);
        diagData.put("procedimiento", procedimiento);
        diagData.put("medicamentos", medicamentosFinal.isEmpty() ? "Ninguno" : medicamentosFinal);
        diagData.put("fecha", fechaActual);

        btnGuardar.setEnabled(false);
        RetrofitClient.getApiService().registrarDiagnostico(nombrePaciente, diagData).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                btnGuardar.setEnabled(true);
                Toast.makeText(RegistrarDiagnosticoActivity.this, "✅ ¡Diagnóstico y receta guardados!", Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                btnGuardar.setEnabled(true);
                if (guardadoTabla) {
                    Toast.makeText(RegistrarDiagnosticoActivity.this, "✅ ¡Diagnóstico guardado en base local!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(RegistrarDiagnosticoActivity.this, "Error al registrar el diagnóstico", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}