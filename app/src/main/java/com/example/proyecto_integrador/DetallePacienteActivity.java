package com.example.proyecto_integrador;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetallePacienteActivity extends AppCompatActivity {

    private TextView tvNombre, tvInfo;
    private Button btnVerCitas, btnNuevoDiagnostico, btnAgendarCita;
    private String nombrePaciente, infoPaciente;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_paciente);

        dbHelper = new DatabaseHelper(this);

        tvNombre = findViewById(R.id.tvNombreDetalle);
        tvInfo = findViewById(R.id.tvInfoDetalle);
        btnVerCitas = findViewById(R.id.btnVerCitasPacienteSeleccionado);
        btnNuevoDiagnostico = findViewById(R.id.btnNuevoDiagnostico);
        btnAgendarCita = findViewById(R.id.btnAgendarCitaParaEl);

        // Recibimos los datos enviados desde la lista de pacientes
        nombrePaciente = getIntent().getStringExtra("nombre_paciente");
        infoPaciente = getIntent().getStringExtra("info_paciente");

        tvNombre.setText(nombrePaciente);
        tvInfo.setText(infoPaciente);

        // 1. Botón: Ver citas e historial de este paciente
        btnVerCitas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DetallePacienteActivity.this, HistorialActivity.class);
                intent.putExtra("nombre_paciente", nombrePaciente); // ⬅️ AGREGA ESTA LÍNEA
                startActivity(intent);
            }
        });

        // 2. Botón: Abrir pantalla completa para registrar diagnóstico y tratamiento
        btnNuevoDiagnostico.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DetallePacienteActivity.this, RegistrarDiagnosticoActivity.class);
                intent.putExtra("nombre_paciente", nombrePaciente);
                startActivity(intent);
            }
        });

        // 3. Botón: Agendar cita para este paciente
        btnAgendarCita.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DetallePacienteActivity.this, AgendarCitaActivity.class);
                intent.putExtra("paciente_seleccionado", nombrePaciente);
                startActivity(intent);
            }
        });
    }

    // ⬇️ AQUÍ ESTÁ EL ONRESUME UBICADO CORRECTAMENTE ABAJO DE ONCREATE
    @Override
    protected void onResume() {
        super.onResume();
        // Recarga automáticamente los datos y el tratamiento actualizado al volver de registrar el diagnóstico
        cargarDatosPacienteEnDetalle();
    }

    private void cargarDatosPacienteEnDetalle() {
        RetrofitClient.getApiService().obtenerDetallePaciente(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("paciente") instanceof Map) {
                    Map<?, ?> p = (Map<?, ?>) response.body().get("paciente");
                    int edad = (p.get("edad") instanceof Number) ? ((Number) p.get("edad")).intValue() : 0;
                    String alergias = p.get("alergias") != null && !String.valueOf(p.get("alergias")).isEmpty()
                            ? String.valueOf(p.get("alergias")) : "Ninguna";
                    String tratamiento = p.get("tratamiento") != null && !String.valueOf(p.get("tratamiento")).isEmpty()
                            ? String.valueOf(p.get("tratamiento")) : "Sin tratamiento registrado";

                    infoPaciente = "🎂 Edad: " + edad + " años\n" +
                            "⚠️ Alergias: " + alergias + "\n" +
                            "🦷 Tratamiento: " + tratamiento;
                    tvInfo.setText(infoPaciente);
                } else {
                    cargarDatosPacienteLocal();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarDatosPacienteLocal();
            }
        });
    }

    private void cargarDatosPacienteLocal() {
        Cursor cursor = dbHelper.obtenerPacientes();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                if (nombre.equalsIgnoreCase(nombrePaciente)) {
                    int edad = cursor.getInt(cursor.getColumnIndexOrThrow("edad"));
                    String alergias = cursor.getString(cursor.getColumnIndexOrThrow("alergias"));
                    String tratamiento = cursor.getString(cursor.getColumnIndexOrThrow("tratamiento"));

                    if (alergias == null || alergias.isEmpty()) alergias = "Ninguna";
                    if (tratamiento == null || tratamiento.isEmpty()) tratamiento = "Sin tratamiento registrado";

                    infoPaciente = "🎂 Edad: " + edad + " años\n" +
                            "⚠️ Alergias: " + alergias + "\n" +
                            "🦷 Tratamiento: " + tratamiento;

                    tvInfo.setText(infoPaciente);
                    break;
                }
            }
            cursor.close();
        }
    }
}