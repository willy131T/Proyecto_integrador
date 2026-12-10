package com.example.proyecto_integrador;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HistorialActivity extends AppCompatActivity {

    private TextView tvHistorial;
    private DatabaseHelper dbHelper;
    private String nombrePaciente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial);

        tvHistorial = findViewById(R.id.tvHistorial);
        dbHelper = new DatabaseHelper(this);

        // Recibimos el nombre del paciente desde DetallePacienteActivity
        nombrePaciente = getIntent().getStringExtra("nombre_paciente");
        if (nombrePaciente == null) nombrePaciente = "Desconocido";

        cargarHistorialClinico();
    }

    private void cargarHistorialClinico() {
        tvHistorial.setText("Cargando historial desde la nube...");
        RetrofitClient.getApiService().obtenerDiagnosticos(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("diagnosticos") instanceof List) {
                    List<?> lista = (List<?>) response.body().get("diagnosticos");
                    if (lista.isEmpty()) {
                        tvHistorial.setText("El paciente " + nombrePaciente + " aún no tiene diagnósticos o historial clínico registrado.");
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (Object obj : lista) {
                        if (obj instanceof Map) {
                            Map<?, ?> m = (Map<?, ?>) obj;
                            String fecha = m.get("fecha") != null ? String.valueOf(m.get("fecha")) : "";
                            String citaInfo = m.get("cita_info") != null ? String.valueOf(m.get("cita_info")) : "";
                            String procedimiento = m.get("procedimiento") != null ? String.valueOf(m.get("procedimiento")) : "";
                            String medicamentos = m.get("medicamentos") != null ? String.valueOf(m.get("medicamentos")) : "";

                            sb.append("🗓️ Fecha: ").append(fecha).append("\n");
                            sb.append("📌 ").append(citaInfo).append("\n");
                            sb.append("🦷 Procedimiento: ").append(procedimiento).append("\n");
                            if (!medicamentos.isEmpty() && !medicamentos.equalsIgnoreCase("Ninguno")) {
                                sb.append("💊 Receta: ").append(medicamentos).append("\n");
                            }
                            sb.append("----------------------------------\n\n");
                        }
                    }
                    tvHistorial.setText(sb.toString().trim());
                } else {
                    cargarHistorialLocal();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarHistorialLocal();
            }
        });
    }

    private void cargarHistorialLocal() {
        Cursor cursor = dbHelper.obtenerDiagnosticosParaPaciente(nombrePaciente);
        StringBuilder sb = new StringBuilder();

        if (cursor != null && cursor.getCount() > 0) {
            while (cursor.moveToNext()) {
                String citaInfo = cursor.getString(cursor.getColumnIndexOrThrow("cita_info"));
                String procedimiento = cursor.getString(cursor.getColumnIndexOrThrow("procedimiento"));
                String medicamentos = cursor.getString(cursor.getColumnIndexOrThrow("medicamentos"));
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));

                sb.append("🗓️ Fecha: ").append(fecha).append("\n");
                sb.append("📌 ").append(citaInfo).append("\n");
                sb.append("🦷 Procedimiento: ").append(procedimiento).append("\n");
                if (medicamentos != null && !medicamentos.isEmpty()) {
                    sb.append("💊 Receta: ").append(medicamentos).append("\n");
                }
                sb.append("----------------------------------\n\n");
            }
            cursor.close();
            tvHistorial.setText(sb.toString().trim());
        } else {
            tvHistorial.setText("El paciente " + nombrePaciente + " aún no tiene diagnósticos o historial clínico registrado.");
        }
    }
}