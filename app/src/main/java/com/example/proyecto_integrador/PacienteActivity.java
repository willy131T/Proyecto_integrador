package com.example.proyecto_integrador;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PacienteActivity extends AppCompatActivity {

    private TextView tvBienvenida, tvDatosPaciente, tvTratamiento, tvProximaCita, tvSaldoPaciente;
    private TextView tvSaldoResumenInicio, tvUltimaVisitaInicio, tvListaCitasPaciente;
    private TextView tvConsultorioInicio, tvRecetasPaciente, tvMenuPreciosPaciente;
    private LinearLayout seccionInicio, seccionCitas, seccionHistorial, seccionPagos;
    private BottomNavigationView bottomNav;
    private Button btnSimularPagoPaciente;
    private DatabaseHelper dbHelper;
    private String nombreUsuarioLogueado;
    private final List<Map<String, Object>> pagosPendientes = new ArrayList<>();
    private List<PreciosCatalogo.Item> catalogoPrecios = PreciosCatalogo.obtenerFallback();

    // Datos de la última cita para generar/ver comprobante
    private String ultimaFolio, ultimoDoctor, ultimaFecha, ultimaHora, ultimoMotivo;
    // Datos de la última receta para activar alarma de medicamento
    private String ultimaMedNombre, ultimaMedDosis;
    private int ultimaMedFrecuencia = 8;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_paciente);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        dbHelper = new DatabaseHelper(this);

        tvBienvenida = findViewById(R.id.tvBienvenidaPaciente);
        tvDatosPaciente = findViewById(R.id.tvDatosPacienteInfo);
        tvTratamiento = findViewById(R.id.tvTratamientoPacienteInfo);
        tvProximaCita = findViewById(R.id.tvProximaCitaPaciente);
        tvSaldoPaciente = findViewById(R.id.tvSaldoPacienteInfo);
        tvSaldoResumenInicio = findViewById(R.id.tvSaldoResumenInicio);
        tvUltimaVisitaInicio = findViewById(R.id.tvUltimaVisitaInicio);
        tvListaCitasPaciente = findViewById(R.id.tvListaCitasPaciente);
        tvConsultorioInicio = findViewById(R.id.tvConsultorioInicio);
        tvRecetasPaciente = findViewById(R.id.tvRecetasPaciente);
        tvMenuPreciosPaciente = findViewById(R.id.tvMenuPreciosPaciente);

        seccionInicio = findViewById(R.id.seccionInicio);
        seccionCitas = findViewById(R.id.seccionCitas);
        seccionHistorial = findViewById(R.id.seccionHistorial);
        seccionPagos = findViewById(R.id.seccionPagos);
        bottomNav = findViewById(R.id.bottomNavPaciente);

        Button btnAgendar = findViewById(R.id.btnAgendarCitaPaciente);
        Button btnVerPreciosInicio = findViewById(R.id.btnVerPreciosInicio);
        Button btnAgendarDesdeCitas = findViewById(R.id.btnAgendarDesdeCitas);
        Button btnVerComprobante = findViewById(R.id.btnVerComprobanteCita);
        Button btnComoLlegar = findViewById(R.id.btnComoLlegarInicio);
        Button btnActivarAlarmaMed = findViewById(R.id.btnActivarAlarmaMed);
        Button btnWhatsapp = findViewById(R.id.btnWhatsappClinica);
        Button btnCerrarSesion = findViewById(R.id.btnCerrarSesionPaciente);
        btnSimularPagoPaciente = findViewById(R.id.btnSimularPagoPaciente);
        if (btnSimularPagoPaciente != null) {
            btnSimularPagoPaciente.setOnClickListener(v -> mostrarDialogoPagoSimulado());
        }

        nombreUsuarioLogueado = getIntent().getStringExtra("nombre_usuario");
        if (nombreUsuarioLogueado == null) {
            nombreUsuarioLogueado = "william_p";
        }

        cargarDatosUsuario();
        recargarTodo();

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            mostrarSeccion(id);
            return true;
        });

        View.OnClickListener abrirAgendar = v -> {
            Intent intent = new Intent(PacienteActivity.this, AgendarCitaActivity.class);
            intent.putExtra("paciente_seleccionado", nombreUsuarioLogueado);
            startActivity(intent);
        };

        btnAgendar.setOnClickListener(abrirAgendar);
        btnAgendarDesdeCitas.setOnClickListener(abrirAgendar);
        if (btnVerPreciosInicio != null) {
            btnVerPreciosInicio.setOnClickListener(v -> mostrarDialogoMenuPrecios());
        }

        btnComoLlegar.setOnClickListener(v -> {
            String doc = ultimoDoctor != null ? ultimoDoctor : "Dr. Admin";
            ConsultorioUbicacion.abrirEnGoogleMaps(PacienteActivity.this, doc);
        });

        btnActivarAlarmaMed.setOnClickListener(v -> activarRecordatorioMedicamento());

        btnVerComprobante.setOnClickListener(v -> {
            if (ultimaFecha == null || ultimaHora == null) {
                Toast.makeText(this, "No tienes citas registradas para generar comprobante.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(PacienteActivity.this, TicketCitaActivity.class);
            intent.putExtra("folio", ultimaFolio);
            intent.putExtra("paciente", nombreUsuarioLogueado);
            intent.putExtra("doctor", ultimoDoctor);
            intent.putExtra("fecha", ultimaFecha);
            intent.putExtra("hora", ultimaHora);
            intent.putExtra("motivo", ultimoMotivo);
            startActivity(intent);
        });

        btnWhatsapp.setOnClickListener(v -> abrirWhatsAppClinica());

        btnCerrarSesion.setOnClickListener(v -> {
            Intent intent = new Intent(PacienteActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        recargarTodo();
    }

    private void recargarTodo() {
        cargarHistorialClinicoPaciente();
        cargarRecetasPaciente();
        cargarProximaCita();
        cargarTodasLasCitas();
        cargarEstadoCuentaPaciente();
        cargarMenuPreciosEstimados();
        actualizarUbicacionConsultorio();
    }

    private void cargarMenuPreciosEstimados() {
        pintarCatalogoEnTexto(catalogoPrecios);
        RetrofitClient.getApiService().obtenerPreciosEstimados().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    catalogoPrecios = PreciosCatalogo.parsearDesdeApi(response.body().get("procedimientos"));
                    pintarCatalogoEnTexto(catalogoPrecios);
                }
            }
            @Override public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
        });
    }

    private void pintarCatalogoEnTexto(List<PreciosCatalogo.Item> items) {
        if (tvMenuPreciosPaciente == null) return;
        StringBuilder sb = new StringBuilder();
        for (PreciosCatalogo.Item it : items) {
            sb.append("🦷 ").append(it.procedimiento)
                    .append("\n    💲 ").append(it.precio)
                    .append("  •  ⏱ ").append(it.duracion)
                    .append("\n    ").append(it.detalle)
                    .append("\n\n");
        }
        tvMenuPreciosPaciente.setText(sb.toString().trim());
    }

    private void mostrarDialogoMenuPrecios() {
        String[] opciones = new String[catalogoPrecios.size()];
        for (int i = 0; i < catalogoPrecios.size(); i++) {
            PreciosCatalogo.Item it = catalogoPrecios.get(i);
            opciones[i] = it.procedimiento + "\n💲 " + it.precio + " (" + it.duracion + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("💲 Precios Estimados (Toca uno para agendar)")
                .setItems(opciones, (dialog, which) -> {
                    PreciosCatalogo.Item elegido = catalogoPrecios.get(which);
                    Intent intent = new Intent(PacienteActivity.this, AgendarCitaActivity.class);
                    intent.putExtra("paciente_seleccionado", nombreUsuarioLogueado);
                    intent.putExtra("motivo_preseleccionado", elegido.procedimiento);
                    startActivity(intent);
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void mostrarSeccion(int navId) {
        seccionInicio.setVisibility(navId == R.id.nav_inicio ? View.VISIBLE : View.GONE);
        seccionCitas.setVisibility(navId == R.id.nav_citas ? View.VISIBLE : View.GONE);
        seccionHistorial.setVisibility(navId == R.id.nav_historial ? View.VISIBLE : View.GONE);
        seccionPagos.setVisibility(navId == R.id.nav_pagos ? View.VISIBLE : View.GONE);
    }

    private void cargarDatosUsuario() {
        Cursor cursor = dbHelper.obtenerUsuarioPorUsername(nombreUsuarioLogueado);
        if (cursor != null && cursor.moveToFirst()) {
            String nombreReal = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
            int edad = cursor.getInt(cursor.getColumnIndexOrThrow("edad"));
            String alergias = cursor.getString(cursor.getColumnIndexOrThrow("alergias"));

            tvBienvenida.setText("¡Hola, " + nombreReal + "!");
            tvDatosPaciente.setText("🎂 Edad: " + edad + " años\n⚠️ Alergias: " + (alergias != null ? alergias : "Ninguna"));

            nombreUsuarioLogueado = nombreReal;
            cursor.close();
        } else {
            if (cursor != null) cursor.close();
            tvBienvenida.setText("¡Hola, Paciente!");
            tvDatosPaciente.setText("No se encontraron datos médicos.");
        }
    }

    private void cargarHistorialClinicoPaciente() {
        RetrofitClient.getApiService().obtenerDiagnosticos(nombreUsuarioLogueado).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Map<String, Object>> lista = (List<Map<String, Object>>) response.body().get("diagnosticos");
                    if (lista != null && !lista.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < lista.size(); i++) {
                            Map<String, Object> d = lista.get(i);
                            String fecha = (String) d.get("fecha");
                            String citaInfo = (String) d.get("cita_info");
                            String procedimiento = (String) d.get("procedimiento");
                            String medicamentos = (String) d.get("medicamentos");

                            if (i == 0) {
                                tvUltimaVisitaInicio.setText("🗓️ " + fecha + "\n🦷 " + procedimiento);
                            }

                            sb.append("🗓️ Fecha: ").append(fecha).append("\n");
                            sb.append("📌 ").append(citaInfo).append("\n");
                            sb.append("🦷 Procedimiento: ").append(procedimiento).append("\n");
                            if (medicamentos != null && !medicamentos.isEmpty() && !medicamentos.equals("Ninguno")) {
                                sb.append("💊 Receta: ").append(medicamentos).append("\n");
                            }
                            sb.append("----------------------------------\n\n");
                        }
                        tvTratamiento.setText(sb.toString().trim());
                        return;
                    }
                }
                cargarHistorialLocal();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarHistorialLocal();
            }
        });
    }

    private void cargarHistorialLocal() {
        Cursor cursor = dbHelper.obtenerDiagnosticosParaPaciente(nombreUsuarioLogueado);
        StringBuilder sb = new StringBuilder();

        if (cursor != null && cursor.getCount() > 0) {
            boolean primero = true;
            while (cursor.moveToNext()) {
                String citaInfo = cursor.getString(cursor.getColumnIndexOrThrow("cita_info"));
                String procedimiento = cursor.getString(cursor.getColumnIndexOrThrow("procedimiento"));
                String medicamentos = cursor.getString(cursor.getColumnIndexOrThrow("medicamentos"));
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));

                if (primero) {
                    tvUltimaVisitaInicio.setText("🗓️ " + fecha + "\n🦷 " + procedimiento);
                    primero = false;
                }

                sb.append("🗓️ Fecha: ").append(fecha).append("\n");
                sb.append("📌 ").append(citaInfo).append("\n");
                sb.append("🦷 Procedimiento: ").append(procedimiento).append("\n");
                if (medicamentos != null && !medicamentos.isEmpty()) {
                    sb.append("💊 Receta: ").append(medicamentos).append("\n");
                }
                sb.append("----------------------------------\n\n");
            }
            cursor.close();
            tvTratamiento.setText(sb.toString().trim());
        } else {
            tvTratamiento.setText("No tienes tratamientos o diagnósticos registrados todavía.");
            tvUltimaVisitaInicio.setText("Sin visitas registradas todavía.");
        }
    }

    private void cargarProximaCita() {
        RetrofitClient.getApiService().obtenerProximaCita(nombreUsuarioLogueado).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Object> proxima = (Map<String, Object>) response.body().get("proxima_cita");
                    if (proxima != null) {
                        String fecha = (String) proxima.get("fecha");
                        String hora = (String) proxima.get("hora");
                        String motivo = (String) proxima.get("motivo");
                        String doctor = (String) proxima.get("doctor");
                        Object idObj = proxima.get("id_cita");

                        ultimaFolio = idObj != null ? "OC-" + String.valueOf(idObj).replace(".0", "") : "OC-CITA";
                        ultimoDoctor = doctor;
                        ultimaFecha = fecha;
                        ultimaHora = hora;
                        ultimoMotivo = motivo;

                        tvProximaCita.setText("📅 Fecha: " + fecha + "\n⏰ Hora: " + hora + "\n👨‍⚕️ Doctor: " + doctor + "\n🦷 Motivo: " + motivo);
                        tvProximaCita.setOnClickListener(v -> bottomNav.setSelectedItemId(R.id.nav_citas));
                        return;
                    }
                }
                cargarProximaCitaLocal();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarProximaCitaLocal();
            }
        });
    }

    private void cargarProximaCitaLocal() {
        Cursor cursor = dbHelper.obtenerCitasPorPaciente(nombreUsuarioLogueado);

        if (cursor != null && cursor.getCount() > 0) {
            if (cursor.moveToLast()) {
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));
                String hora = cursor.getString(cursor.getColumnIndexOrThrow("hora"));
                String motivo = cursor.getString(cursor.getColumnIndexOrThrow("motivo"));
                String doctor = cursor.getString(cursor.getColumnIndexOrThrow("doctor"));

                ultimaFolio = "OC-LOCAL";
                ultimoDoctor = doctor;
                ultimaFecha = fecha;
                ultimaHora = hora;
                ultimoMotivo = motivo;

                tvProximaCita.setText("📅 Fecha: " + fecha + "\n⏰ Hora: " + hora + "\n👨‍⚕️ Doctor: " + doctor + "\n🦷 Motivo: " + motivo);
            }
        } else {
            tvProximaCita.setText("No tienes citas agendadas actualmente.");
        }

        tvProximaCita.setOnClickListener(v -> bottomNav.setSelectedItemId(R.id.nav_citas));
        if (cursor != null) cursor.close();
    }

    private void cargarTodasLasCitas() {
        RetrofitClient.getApiService().obtenerCitasPaciente(nombreUsuarioLogueado).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Map<String, Object>> citas = (List<Map<String, Object>>) response.body().get("citas");
                    if (citas != null && !citas.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (Map<String, Object> c : citas) {
                            sb.append("📅 ").append(c.get("fecha")).append(" · ⏰ ").append(c.get("hora")).append("\n");
                            sb.append("👨‍⚕️ ").append(c.get("doctor")).append("\n");
                            sb.append("🦷 Motivo: ").append(c.get("motivo")).append("\n");
                            sb.append("📌 Estado: ").append(c.get("estado")).append("\n");
                            sb.append("----------------------------------\n\n");
                        }
                        tvListaCitasPaciente.setText(sb.toString().trim());
                        return;
                    }
                }
                cargarTodasLasCitasLocal();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarTodasLasCitasLocal();
            }
        });
    }

    private void cargarTodasLasCitasLocal() {
        Cursor cursor = dbHelper.obtenerCitasPorPaciente(nombreUsuarioLogueado);
        StringBuilder sb = new StringBuilder();

        if (cursor != null && cursor.getCount() > 0) {
            while (cursor.moveToNext()) {
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));
                String hora = cursor.getString(cursor.getColumnIndexOrThrow("hora"));
                String motivo = cursor.getString(cursor.getColumnIndexOrThrow("motivo"));
                String doctor = cursor.getString(cursor.getColumnIndexOrThrow("doctor"));

                sb.append("📅 ").append(fecha).append(" · ⏰ ").append(hora).append("\n");
                sb.append("👨‍⚕️ ").append(doctor).append("\n");
                sb.append("🦷 Motivo: ").append(motivo).append("\n");
                sb.append("----------------------------------\n\n");
            }
            cursor.close();
            tvListaCitasPaciente.setText(sb.toString().trim());
        } else {
            tvListaCitasPaciente.setText("No tienes citas registradas actualmente.");
        }
    }

    private void cargarEstadoCuentaPaciente() {
        RetrofitClient.getApiService().obtenerPagosPaciente(nombreUsuarioLogueado).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Object pagadoObj = response.body().get("total_pagado");
                    Object pendObj = response.body().get("saldo_pendiente");
                    double pagado = pagadoObj instanceof Number ? ((Number) pagadoObj).doubleValue() : 0.0;
                    double pendiente = pendObj instanceof Number ? ((Number) pendObj).doubleValue() : 0.0;

                    tvSaldoResumenInicio.setText(String.format(Locale.getDefault(),
                            "⏳ Saldo Pendiente: $%.2f MXN\n✅ Total Pagado: $%.2f MXN", pendiente, pagado));

                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format(Locale.getDefault(), "✅ Total Pagado: $%.2f MXN\n", pagado));
                    sb.append(String.format(Locale.getDefault(), "⏳ Saldo Pendiente: $%.2f MXN\n", pendiente));

                    List<Map<String, Object>> lista = (List<Map<String, Object>>) response.body().get("pagos");
                    pagosPendientes.clear();
                    if (lista != null && !lista.isEmpty()) {
                        sb.append("\nMovimientos realizados:\n");
                        for (Map<String, Object> p : lista) {
                            sb.append("• ").append(p.get("concepto"))
                                    .append(" ($").append(p.get("monto")).append(" - ")
                                    .append(p.get("estado")).append(")\n");
                            if ("Pendiente".equalsIgnoreCase(String.valueOf(p.get("estado")))) {
                                pagosPendientes.add(p);
                            }
                        }
                    } else {
                        sb.append("\nNo hay movimientos registrados.");
                    }
                    tvSaldoPaciente.setText(sb.toString().trim());
                    if (btnSimularPagoPaciente != null) {
                        if (!pagosPendientes.isEmpty()) {
                            btnSimularPagoPaciente.setVisibility(View.VISIBLE);
                            btnSimularPagoPaciente.setText(String.format(Locale.getDefault(),
                                    "💳 Pagar $%.2f MXN (Simulado)", pendiente));
                        } else {
                            btnSimularPagoPaciente.setVisibility(View.GONE);
                        }
                    }
                    return;
                }
                tvSaldoResumenInicio.setText("Sin conexión con el servidor.");
                tvSaldoPaciente.setText("Sin conexión con el servidor. Consulta tu saldo en recepción.");
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                pagosPendientes.clear();
                if (btnSimularPagoPaciente != null) {
                    btnSimularPagoPaciente.setVisibility(View.GONE);
                }
                tvSaldoResumenInicio.setText("Modo sin conexión.");
                tvSaldoPaciente.setText("Modo sin conexión: consulta tu estado de cuenta al conectarte a internet.");
            }
        });
    }

    private void mostrarDialogoPagoSimulado() {
        if (pagosPendientes.isEmpty()) {
            Toast.makeText(this, "No tienes pagos pendientes.", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, Object> pago = pagosPendientes.get(0);
        int idPago = pago.get("id") instanceof Number ? ((Number) pago.get("id")).intValue() : 0;
        String concepto = String.valueOf(pago.get("concepto"));
        double monto = pago.get("monto") instanceof Number ? ((Number) pago.get("monto")).doubleValue() : 0.0;

        final String[] metodos = {"Tarjeta (•••• 8841 Demo)", "Transferencia SPEI (Simulada)"};
        final String[] metodosApi = {"Tarjeta", "Transferencia"};
        final int[] seleccionado = {0};

        new AlertDialog.Builder(this)
                .setTitle("💳 Pago Simulado OdontoCloud")
                .setSingleChoiceItems(metodos, 0, (dialog, which) -> seleccionado[0] = which)
                .setPositiveButton(String.format(Locale.getDefault(), "Pagar $%.2f MXN", monto), (dialog, which) -> {
                    String metApi = metodosApi[seleccionado[0]];
                    RetrofitClient.getApiService().simularPagoPaciente(idPago, metApi).enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(PacienteActivity.this,
                                        "✅ Pago simulado aprobado (" + concepto + " · " + metApi + ")",
                                        Toast.LENGTH_LONG).show();
                                cargarEstadoCuentaPaciente();
                            } else {
                                Toast.makeText(PacienteActivity.this,
                                        "No se pudo procesar la simulación (" + response.code() + ")",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                            Toast.makeText(PacienteActivity.this,
                                    "Sin conexión con el servidor para simular pago.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarUbicacionConsultorio() {
        if (tvConsultorioInicio != null) {
            String doc = ultimoDoctor != null ? ultimoDoctor : "Dr. Admin";
            tvConsultorioInicio.setText(ConsultorioUbicacion.formatearResumenUbicacion(this, doc));
        }
    }

    private void cargarRecetasPaciente() {
        Cursor cursor = dbHelper.obtenerRecetasPorPaciente(nombreUsuarioLogueado);
        StringBuilder sb = new StringBuilder();
        if (cursor != null && cursor.getCount() > 0) {
            boolean primero = true;
            while (cursor.moveToNext()) {
                String med = cursor.getString(cursor.getColumnIndexOrThrow("medicamento"));
                String dosis = cursor.getString(cursor.getColumnIndexOrThrow("dosis"));
                int freq = cursor.getInt(cursor.getColumnIndexOrThrow("frecuencia_horas"));
                int dias = cursor.getInt(cursor.getColumnIndexOrThrow("duracion_dias"));
                String fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha"));

                if (primero) {
                    ultimaMedNombre = med;
                    ultimaMedDosis = dosis;
                    ultimaMedFrecuencia = freq;
                    primero = false;
                }

                sb.append("💊 ").append(med);
                if (dosis != null && !dosis.isEmpty()) sb.append(" (").append(dosis).append(")");
                sb.append("\n⏰ Toma cada ").append(freq).append(" hrs · ").append(dias).append(" días");
                sb.append("\n🗓️ Recetado: ").append(fecha).append("\n");
                sb.append("----------------------------------\n\n");
            }
            cursor.close();
            tvRecetasPaciente.setText(sb.toString().trim());
        } else {
            if (cursor != null) cursor.close();
            tvRecetasPaciente.setText("No tienes recetas médicas registradas todavía.");
        }
    }

    private void activarRecordatorioMedicamento() {
        String med = (ultimaMedNombre != null && !ultimaMedNombre.isEmpty()) ? ultimaMedNombre : "Medicamento recetado";
        String dosis = ultimaMedDosis != null ? ultimaMedDosis : "";
        int freq = ultimaMedFrecuencia > 0 ? ultimaMedFrecuencia : 8;

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "La app requiere permiso para programar alarmas exactas.", Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(this, RecordatorioReceiver.class);
        intent.putExtra("tipo", "medicamento");
        intent.putExtra("medicamento", med);
        intent.putExtra("dosis", dosis);
        intent.putExtra("frecuencia_horas", freq);
        intent.putExtra("notif_id", 2001);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                2001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long primeraTomaMs = System.currentTimeMillis() + 10000L; // Primera notificación de confirmación en 10s, luego cada 'freq' horas
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, primeraTomaMs, pendingIntent);
        Toast.makeText(this, "⏰ Recordatorio activado para " + med + " (cada " + freq + " hrs)", Toast.LENGTH_LONG).show();
    }

    private void abrirWhatsAppClinica() {
        String mensaje = "Hola, soy " + nombreUsuarioLogueado + ". Me comunico desde OdontoCloud para consultar sobre mi cita/saldo.";
        String url = "https://wa.me/525610978274?text=" + Uri.encode(mensaje);
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No se encontró una aplicación para abrir WhatsApp.", Toast.LENGTH_SHORT).show();
        }
    }
}