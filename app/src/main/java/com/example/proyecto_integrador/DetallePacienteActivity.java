package com.example.proyecto_integrador;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetallePacienteActivity extends AppCompatActivity {

    private TextView tvIniciales, tvNombre, tvEdadBadge, tvAlergias, tvTratamiento, tvUltimaActualizacion;
    private LinearLayout pillAlergias;
    private ImageView ivAlergiasIcon;
    private View btnVerCitas, btnNuevoDiagnostico, btnAgendarCita;
    private ImageButton btnBack, btnBuscar, btnEditar;

    private String nombrePaciente = "Paciente";
    private int edadActual = 0;
    private String alergiasActual = "ninguna";
    private String tratamientoActual = "Sin tratamiento";
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_paciente);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        dbHelper = new DatabaseHelper(this);

        btnBack = findViewById(R.id.btnBackDetalle);
        btnBuscar = findViewById(R.id.btnBuscarDetalle);
        btnEditar = findViewById(R.id.btnEditarDetalle);
        tvIniciales = findViewById(R.id.tvInicialesDetalle);
        tvNombre = findViewById(R.id.tvNombreDetalle);
        tvEdadBadge = findViewById(R.id.tvEdadBadgeDetalle);
        pillAlergias = findViewById(R.id.pillAlergiasDetalle);
        ivAlergiasIcon = findViewById(R.id.ivAlergiasIconDetalle);
        tvAlergias = findViewById(R.id.tvAlergiasDetalle);
        tvTratamiento = findViewById(R.id.tvTratamientoDetalle);
        tvUltimaActualizacion = findViewById(R.id.tvUltimaActualizacion);

        btnVerCitas = findViewById(R.id.btnVerCitasPacienteSeleccionado);
        btnNuevoDiagnostico = findViewById(R.id.btnNuevoDiagnostico);
        btnAgendarCita = findViewById(R.id.btnAgendarCitaParaEl);

        String extraNombre = getIntent().getStringExtra("nombre_paciente");
        if (extraNombre != null && !extraNombre.trim().isEmpty()) {
            nombrePaciente = extraNombre.trim();
        }
        String extraInfo = getIntent().getStringExtra("info_paciente");

        edadActual = getIntent().getIntExtra("edad_paciente", -1);
        String extraAlergias = getIntent().getStringExtra("alergias_paciente");
        String extraTratamiento = getIntent().getStringExtra("tratamiento_paciente");

        if (edadActual < 0 || extraAlergias == null || extraTratamiento == null) {
            parsearInfoInicial(extraInfo);
        } else {
            alergiasActual = extraAlergias;
            tratamientoActual = extraTratamiento;
        }

        renderizarPaciente(Math.max(0, edadActual), alergiasActual, tratamientoActual);

        btnBack.setOnClickListener(v -> finish());
        btnBuscar.setOnClickListener(v -> mostrarDialogoBusquedaExpediente());
        btnEditar.setOnClickListener(v -> mostrarDialogoEdicionRapida());

        btnVerCitas.setOnClickListener(v -> {
            Intent intent = new Intent(DetallePacienteActivity.this, HistorialActivity.class);
            intent.putExtra("nombre_paciente", nombrePaciente);
            startActivity(intent);
        });

        btnNuevoDiagnostico.setOnClickListener(v -> {
            Intent intent = new Intent(DetallePacienteActivity.this, RegistrarDiagnosticoActivity.class);
            intent.putExtra("nombre_paciente", nombrePaciente);
            startActivity(intent);
        });

        btnAgendarCita.setOnClickListener(v -> {
            Intent intent = new Intent(DetallePacienteActivity.this, AgendarCitaActivity.class);
            intent.putExtra("paciente_seleccionado", nombrePaciente);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDatosPacienteEnDetalle();
        cargarUltimaActualizacion();
    }

    private void parsearInfoInicial(String info) {
        if (info == null || info.trim().isEmpty()) {
            edadActual = 0;
            return;
        }
        String[] lineas = info.split("\\n");
        for (String linea : lineas) {
            String clean = linea.trim();
            if (clean.contains("Edad:")) {
                String digits = clean.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    try {
                        edadActual = Integer.parseInt(digits);
                    } catch (NumberFormatException ignored) {
                        edadActual = 0;
                    }
                }
            } else if (clean.contains("Alergias:")) {
                int idx = clean.indexOf("Alergias:");
                alergiasActual = clean.substring(idx + "Alergias:".length()).trim();
            } else if (clean.contains("Tratamiento:")) {
                int idx = clean.indexOf("Tratamiento:");
                tratamientoActual = clean.substring(idx + "Tratamiento:".length()).trim();
            }
        }
        if (edadActual < 0) edadActual = 0;
    }

    private String obtenerIniciales(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) return "PA";
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
        }
        String solo = partes[0];
        return solo.length() >= 2 ? solo.substring(0, 2).toUpperCase() : solo.toUpperCase();
    }

    private void renderizarPaciente(int edad, String alergias, String tratamiento) {
        edadActual = edad;
        alergiasActual = (alergias == null || alergias.trim().isEmpty()) ? "ninguna" : alergias.trim();
        String tratLimpio = (tratamiento == null || tratamiento.trim().isEmpty()
                || tratamiento.trim().equalsIgnoreCase("Sin tratamiento registrado")
                || tratamiento.trim().equalsIgnoreCase("Pendiente"))
                ? "Sin tratamiento"
                : tratamiento.trim();
        tratamientoActual = tratLimpio;

        tvIniciales.setText(obtenerIniciales(nombrePaciente));
        tvNombre.setText(nombrePaciente);
        tvEdadBadge.setText(edad > 0 ? (edad + " años") : "Sin edad");

        boolean tieneAlergia = !alergiasActual.equalsIgnoreCase("ninguna")
                && !alergiasActual.equalsIgnoreCase("no")
                && !alergiasActual.equalsIgnoreCase("sin alergias");

        if (tieneAlergia) {
            pillAlergias.setBackgroundResource(R.drawable.bg_pill_red);
            ivAlergiasIcon.setImageResource(R.drawable.ic_warning);
            tvAlergias.setTextColor(Color.parseColor("#B91C1C"));
            tvAlergias.setText("Alergias: " + alergiasActual);
        } else {
            pillAlergias.setBackgroundResource(R.drawable.bg_pill_green);
            ivAlergiasIcon.setImageResource(R.drawable.ic_check_circle);
            tvAlergias.setTextColor(Color.parseColor("#15803D"));
            tvAlergias.setText("Alergias: " + (alergiasActual.equalsIgnoreCase("ninguna") ? "ninguna" : alergiasActual));
        }

        if (tratLimpio.startsWith("Tratamiento:")) {
            tvTratamiento.setText(tratLimpio);
        } else {
            tvTratamiento.setText("Tratamiento: " + tratLimpio);
        }
    }

    private void cargarDatosPacienteEnDetalle() {
        RetrofitClient.getApiService().obtenerDetallePaciente(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("paciente") instanceof Map) {
                    Map<?, ?> p = (Map<?, ?>) response.body().get("paciente");
                    int edad = (p.get("edad") instanceof Number) ? ((Number) p.get("edad")).intValue() : 0;
                    String alergias = p.get("alergias") != null ? String.valueOf(p.get("alergias")) : "ninguna";
                    String tratamiento = p.get("tratamiento") != null ? String.valueOf(p.get("tratamiento")) : "Sin tratamiento";
                    renderizarPaciente(edad, alergias, tratamiento);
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
            try {
                while (cursor.moveToNext()) {
                    String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                    if (nombre != null && nombre.equalsIgnoreCase(nombrePaciente)) {
                        int edad = cursor.getInt(cursor.getColumnIndexOrThrow("edad"));
                        String alergias = cursor.getString(cursor.getColumnIndexOrThrow("alergias"));
                        String tratamiento = cursor.getString(cursor.getColumnIndexOrThrow("tratamiento"));
                        renderizarPaciente(edad, alergias, tratamiento);
                        break;
                    }
                }
            } finally {
                cursor.close();
            }
        }
    }

    private void cargarUltimaActualizacion() {
        RetrofitClient.getApiService().obtenerDiagnosticos(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("diagnosticos") instanceof List) {
                    List<?> lista = (List<?>) response.body().get("diagnosticos");
                    if (!lista.isEmpty() && lista.get(0) instanceof Map) {
                        Object fechaObj = ((Map<?, ?>) lista.get(0)).get("fecha");
                        if (fechaObj != null && !String.valueOf(fechaObj).trim().isEmpty()) {
                            String fecha = String.valueOf(fechaObj).trim();
                            String hoy = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
                            tvUltimaActualizacion.setText("Última actualización: " + (fecha.equals(hoy) ? "Hoy" : fecha));
                            return;
                        }
                    }
                }
                tvUltimaActualizacion.setText("Última actualización: Hoy");
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                tvUltimaActualizacion.setText("Última actualización: Hoy (local)");
            }
        });
    }

    private void mostrarDialogoBusquedaExpediente() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 28, 48, 12);

        final EditText etFiltro = new EditText(this);
        etFiltro.setHint("Buscar en diagnósticos o citas (ej. resina)...");
        etFiltro.setSingleLine(true);

        final TextView tvResultados = new TextView(this);
        tvResultados.setPadding(0, 24, 0, 8);
        tvResultados.setTextSize(13f);
        tvResultados.setTextColor(Color.parseColor("#334155"));
        tvResultados.setText("Consultando expediente de " + nombrePaciente + "...");

        layout.addView(etFiltro);
        layout.addView(tvResultados);

        final List<String> registros = new ArrayList<>();

        Runnable filtrar = () -> {
            String q = etFiltro.getText().toString().trim().toLowerCase();
            if (registros.isEmpty()) {
                tvResultados.setText("No hay diagnósticos ni citas registradas todavía para " + nombrePaciente + ".");
                return;
            }
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (String item : registros) {
                if (q.isEmpty() || item.toLowerCase().contains(q)) {
                    sb.append(item).append("\n\n");
                    count++;
                }
            }
            tvResultados.setText(count > 0 ? sb.toString().trim() : "Sin coincidencias para \"" + q + "\".");
        };

        etFiltro.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filtrar.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        new AlertDialog.Builder(this)
                .setTitle("Buscar en expediente")
                .setView(layout)
                .setPositiveButton("Cerrar", null)
                .setNeutralButton("Cambiar paciente", (d, w) -> finish())
                .show();

        RetrofitClient.getApiService().obtenerDiagnosticos(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("diagnosticos") instanceof List) {
                    for (Object obj : (List<?>) response.body().get("diagnosticos")) {
                        if (obj instanceof Map) {
                            Map<?, ?> m = (Map<?, ?>) obj;
                            String fecha = m.get("fecha") != null ? String.valueOf(m.get("fecha")) : "";
                            String proc = m.get("procedimiento") != null ? String.valueOf(m.get("procedimiento")) : "";
                            String med = m.get("medicamentos") != null ? String.valueOf(m.get("medicamentos")) : "";
                            registros.add("🦷 [" + fecha + "] " + proc + (med.isEmpty() || med.equalsIgnoreCase("Ninguno") ? "" : "\n   💊 " + med));
                        }
                    }
                }
                RetrofitClient.getApiService().obtenerCitasPaciente(nombrePaciente).enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call2, Response<Map<String, Object>> res2) {
                        if (res2.isSuccessful() && res2.body() != null && res2.body().get("citas") instanceof List) {
                            for (Object obj : (List<?>) res2.body().get("citas")) {
                                if (obj instanceof Map) {
                                    Map<?, ?> m = (Map<?, ?>) obj;
                                    String fecha = m.get("fecha") != null ? String.valueOf(m.get("fecha")) : "";
                                    String hora = m.get("hora") != null ? String.valueOf(m.get("hora")) : "";
                                    String motivo = m.get("motivo") != null ? String.valueOf(m.get("motivo")) : "";
                                    String estado = m.get("estado") != null ? String.valueOf(m.get("estado")) : "";
                                    registros.add("📅 [" + fecha + " " + hora + "] " + motivo + " (" + estado + ")");
                                }
                            }
                        }
                        filtrar.run();
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call2, Throwable t2) {
                        filtrar.run();
                    }
                });
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Cursor c = dbHelper.obtenerDiagnosticosPorPaciente(nombrePaciente);
                if (c != null) {
                    try {
                        while (c.moveToNext()) {
                            String fecha = c.getString(c.getColumnIndexOrThrow("fecha"));
                            String proc = c.getString(c.getColumnIndexOrThrow("procedimiento"));
                            registros.add("🦷 [" + fecha + "] " + proc);
                        }
                    } finally {
                        c.close();
                    }
                }
                filtrar.run();
            }
        });
    }

    private void mostrarDialogoEdicionRapida() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Actualización rápida de tratamiento para " + nombrePaciente + ":");
        tvInfo.setTextSize(13f);
        tvInfo.setTextColor(Color.parseColor("#475569"));
        tvInfo.setPadding(0, 0, 0, 16);

        final EditText etTratamientoRapido = new EditText(this);
        etTratamientoRapido.setHint("Ej. Control de ortodoncia / Limpieza completada");
        if (!tratamientoActual.equalsIgnoreCase("Sin tratamiento")) {
            etTratamientoRapido.setText(tratamientoActual);
        }

        layout.addView(tvInfo);
        layout.addView(etTratamientoRapido);

        new AlertDialog.Builder(this)
                .setTitle("Actualizar Tratamiento")
                .setView(layout)
                .setPositiveButton("Guardar en Nube", (dialog, which) -> {
                    String nuevoProc = etTratamientoRapido.getText().toString().trim();
                    if (nuevoProc.isEmpty()) {
                        Toast.makeText(this, "Escribe el tratamiento o nota clínica", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String fechaHoy = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
                    dbHelper.insertarDiagnostico(nombrePaciente, "Actualización desde expediente", nuevoProc, "Ninguno", fechaHoy);
                    dbHelper.actualizarTratamientoPaciente(nombrePaciente, nuevoProc);

                    Map<String, Object> body = new HashMap<>();
                    body.put("cita_info", "Actualización desde expediente (" + fechaHoy + ")");
                    body.put("procedimiento", nuevoProc);
                    body.put("medicamentos", "Ninguno");
                    body.put("fecha", fechaHoy);

                    RetrofitClient.getApiService().registrarDiagnostico(nombrePaciente, body).enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                            Toast.makeText(DetallePacienteActivity.this,
                                    response.isSuccessful() ? "✅ Tratamiento actualizado en la nube" : "✅ Guardado localmente",
                                    Toast.LENGTH_SHORT).show();
                            cargarDatosPacienteEnDetalle();
                            cargarUltimaActualizacion();
                        }

                        @Override
                        public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                            Toast.makeText(DetallePacienteActivity.this, "✅ Guardado localmente (sin conexión)", Toast.LENGTH_SHORT).show();
                            renderizarPaciente(edadActual, alergiasActual, nuevoProc);
                        }
                    });
                })
                .setNeutralButton("Formulario completo", (dialog, which) -> {
                    Intent intent = new Intent(DetallePacienteActivity.this, RegistrarDiagnosticoActivity.class);
                    intent.putExtra("nombre_paciente", nombrePaciente);
                    startActivity(intent);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
