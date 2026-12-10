package com.example.proyecto_integrador;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import java.util.Calendar;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AgendarCitaActivity extends AppCompatActivity {

    // 1. Declaración de variables para los elementos de la interfaz
    private EditText etFecha, etHora, etMotivoOtro;
    private Spinner spinnerMotivo, spinnerDoctor;
    private TextView tvInfoConsultorio, tvCostoEstimado;
    private Button btnConfirmar, btnVerMapa;
    private DatabaseHelper dbHelper;
    private String nombrePacienteFinal; // Variable global corregida para evitar errores de alcance

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agendar_cita);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);

        // Recibimos el nombre del paciente enviado por el Intent de manera segura
        String pacienteActual = getIntent().getStringExtra("paciente_seleccionado");
        nombrePacienteFinal = (pacienteActual != null && !pacienteActual.isEmpty()) ? pacienteActual : "Paciente General";

        // Inicializamos la base de datos
        dbHelper = new DatabaseHelper(this);

        // 2. Enlazamos las variables con los IDs del diseño XML
        spinnerDoctor = findViewById(R.id.spinnerDoctor);
        tvInfoConsultorio = findViewById(R.id.tvInfoConsultorio);
        btnVerMapa = findViewById(R.id.btnVerMapaConsultorio);
        etFecha = findViewById(R.id.etFechaCita);
        etHora = findViewById(R.id.etHoraCita);
        spinnerMotivo = findViewById(R.id.spinnerMotivo);
        tvCostoEstimado = findViewById(R.id.tvCostoEstimadoAgendar);
        etMotivoOtro = findViewById(R.id.etMotivoOtro);
        btnConfirmar = findViewById(R.id.btnConfirmarCita);

        // ==========================================
        // CONFIGURACIÓN DE ELEMENTOS VISUALES
        // ==========================================

        // A) Llenar el Spinner de Doctores (respaldo inicial + carga en vivo desde API)
        java.util.List<String> listaDoctores = new java.util.ArrayList<>(java.util.Arrays.asList("Dr. Admin", "Dra. López", "Dr. Martínez"));
        ArrayAdapter<String> adapterDocs = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, listaDoctores);
        spinnerDoctor.setAdapter(adapterDocs);

        spinnerDoctor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < listaDoctores.size()) {
                    actualizarInfoConsultorio(listaDoctores.get(position));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        actualizarInfoConsultorio(listaDoctores.get(0));

        RetrofitClient.getApiService().obtenerDoctores().enqueue(new retrofit2.Callback<java.util.Map<String, Object>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.Map<String, Object>> call, retrofit2.Response<java.util.Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("doctores") instanceof java.util.List) {
                    java.util.List<?> docsApi = (java.util.List<?>) response.body().get("doctores");
                    if (!docsApi.isEmpty()) {
                        listaDoctores.clear();
                        for (Object d : docsApi) {
                            if (d != null) listaDoctores.add(d.toString());
                        }
                        adapterDocs.notifyDataSetChanged();
                        actualizarInfoConsultorio(listaDoctores.get(0));
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.Map<String, Object>> call, Throwable t) {}
        });

        btnVerMapa.setOnClickListener(v -> {
            String doc = spinnerDoctor.getSelectedItem() != null ? spinnerDoctor.getSelectedItem().toString() : "Dr. Admin";
            ConsultorioUbicacion.abrirEnGoogleMaps(AgendarCitaActivity.this, doc);
        });

        // B) Selector de fecha automático (Despliega el Calendario, bloqueando fechas pasadas)
        etFecha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar calendar = Calendar.getInstance();
                int anio = calendar.get(Calendar.YEAR);
                int mes = calendar.get(Calendar.MONTH);
                int dia = calendar.get(Calendar.DAY_OF_MONTH);

                DatePickerDialog datePickerDialog = new DatePickerDialog(AgendarCitaActivity.this,
                        new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                                String fechaFormateada = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, (month + 1), year);
                                etFecha.setText(fechaFormateada);
                            }
                        }, anio, mes, dia);
                datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
                datePickerDialog.show();
            }
        });

        // C) Selector de hora automático (Despliega el Reloj)
        etHora.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar mcurrentTime = Calendar.getInstance();
                int hour = mcurrentTime.get(Calendar.HOUR_OF_DAY);
                int minute = mcurrentTime.get(Calendar.MINUTE);

                TimePickerDialog mTimePicker = new TimePickerDialog(AgendarCitaActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker timePicker, int selectedHour, int selectedMinute) {
                        etHora.setText(String.format("%02d:%02d", selectedHour, selectedMinute));
                    }
                }, hour, minute, true);
                mTimePicker.show();
            }
        });

        // D) Configurar Spinner de motivos + costo estimado en vivo
        final java.util.List<PreciosCatalogo.Item> catalogo = PreciosCatalogo.obtenerFallback();
        final java.util.Map<String, PreciosCatalogo.Item> mapaPrecios = PreciosCatalogo.mapaPorNombre(catalogo);
        final java.util.List<String> motivosList = new java.util.ArrayList<>(mapaPrecios.keySet());
        motivosList.add("Otro...");
        final String[] motivos = motivosList.toArray(new String[0]);

        ArrayAdapter<String> adapterMotivos = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, motivos);
        spinnerMotivo.setAdapter(adapterMotivos);

        String preMotivo = getIntent().getStringExtra("motivo_preseleccionado");
        if (preMotivo != null) {
            int idx = motivosList.indexOf(preMotivo);
            if (idx >= 0) spinnerMotivo.setSelection(idx);
        }

        spinnerMotivo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String sel = motivos[position];
                if (sel.equals("Otro...")) {
                    etMotivoOtro.setVisibility(View.VISIBLE);
                    if (tvCostoEstimado != null) {
                        tvCostoEstimado.setText("💲 Costo estimado: Sujeto a valoración clínica");
                    }
                } else {
                    etMotivoOtro.setVisibility(View.GONE);
                    etMotivoOtro.setText("");
                    PreciosCatalogo.Item info = mapaPrecios.get(sel);
                    if (tvCostoEstimado != null && info != null) {
                        tvCostoEstimado.setText("💲 Costo estimado: " + info.precio + " (" + info.duracion + ")");
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // ==========================================
        // ACCIÓN DEL BOTÓN GUARDAR
        // ==========================================
        btnConfirmar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                guardarCita();
            }
        });
    }

    // Método independiente que agrupa la lógica de validación y guardado en la BD
    private void guardarCita() {
        final String doctorSeleccionado = spinnerDoctor.getSelectedItem().toString();
        final String fecha = etFecha.getText().toString().trim();
        final String hora = etHora.getText().toString().trim();
        String motivoSeleccionado = spinnerMotivo.getSelectedItem().toString();
        final String motivoFinal = motivoSeleccionado.equals("Otro...") ? etMotivoOtro.getText().toString().trim() : motivoSeleccionado;

        if (fecha.isEmpty() || hora.isEmpty() || motivoFinal.isEmpty()) {
            Toast.makeText(this, "Por favor completa la fecha, hora y motivo", Toast.LENGTH_SHORT).show();
            return;
        }

        if (esFechaPasada(fecha)) {
            Toast.makeText(this, "No puedes agendar una cita en una fecha pasada", Toast.LENGTH_SHORT).show();
            return;
        }

        btnConfirmar.setEnabled(false);

        // 1. Enviar cita a la API REST central (FastAPI + PostgreSQL)
        Map<String, Object> citaData = new HashMap<>();
        citaData.put("nombre_paciente", nombrePacienteFinal);
        citaData.put("doctor", doctorSeleccionado);
        citaData.put("fecha", fecha);
        citaData.put("hora", hora);
        citaData.put("motivo", motivoFinal);

        RetrofitClient.getApiService().agendarCita(citaData).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                btnConfirmar.setEnabled(true);
                if (response.isSuccessful()) {
                    // Guardar también copia en base local
                    dbHelper.insertarCita(nombrePacienteFinal, doctorSeleccionado, fecha, hora, motivoFinal);
                    Toast.makeText(AgendarCitaActivity.this, "✅ ¡Cita sincronizada y agendada con éxito!", Toast.LENGTH_LONG).show();
                    programarRecordatorio(fecha, hora, doctorSeleccionado);
                    String folio = generarFolio(response.body());
                    abrirTicketCita(folio, doctorSeleccionado, fecha, hora, motivoFinal);
                } else if (response.code() == 409) {
                    Toast.makeText(AgendarCitaActivity.this, "❌ El " + doctorSeleccionado + " ya tiene una cita agendada en esa fecha y hora. Por favor, elige otra.", Toast.LENGTH_LONG).show();
                } else {
                    guardarCitaLocal(doctorSeleccionado, fecha, hora, motivoFinal);
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                btnConfirmar.setEnabled(true);
                // Si la API no responde, guardar en la base local
                guardarCitaLocal(doctorSeleccionado, fecha, hora, motivoFinal);
            }
        });
    }

    private void guardarCitaLocal(String doctorSeleccionado, String fecha, String hora, String motivoFinal) {
        if (dbHelper.verificarDisponibilidadHorario(fecha, hora, doctorSeleccionado)) {
            Toast.makeText(this, "❌ El " + doctorSeleccionado + " ya tiene una cita agendada en esa fecha y hora. Por favor, elige otra.", Toast.LENGTH_LONG).show();
            return;
        }

        boolean guardado = dbHelper.insertarCita(nombrePacienteFinal, doctorSeleccionado, fecha, hora, motivoFinal);
        if (guardado) {
            Toast.makeText(this, "✅ ¡Cita guardada en base local!", Toast.LENGTH_LONG).show();
            programarRecordatorio(fecha, hora, doctorSeleccionado);
            abrirTicketCita(generarFolio(null), doctorSeleccionado, fecha, hora, motivoFinal);
        } else {
            Toast.makeText(this, "Error al agendar la cita", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean esFechaPasada(String fecha) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            sdf.setLenient(false);
            Date fechaSeleccionada = sdf.parse(fecha);

            Calendar hoy = Calendar.getInstance();
            hoy.set(Calendar.HOUR_OF_DAY, 0);
            hoy.set(Calendar.MINUTE, 0);
            hoy.set(Calendar.SECOND, 0);
            hoy.set(Calendar.MILLISECOND, 0);

            return fechaSeleccionada != null && fechaSeleccionada.before(hoy.getTime());
        } catch (Exception e) {
            return false;
        }
    }

    private String generarFolio(Map<String, Object> body) {
        if (body != null && body.get("id_cita") != null) {
            return "OC-" + String.valueOf(body.get("id_cita")).replace(".0", "");
        }
        String fechaTag = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        long sufijo = System.currentTimeMillis() % 10000;
        return String.format(Locale.getDefault(), "OC-%s-%04d", fechaTag, sufijo);
    }

    private void abrirTicketCita(String folio, String doctor, String fecha, String hora, String motivo) {
        Intent intent = new Intent(AgendarCitaActivity.this, TicketCitaActivity.class);
        intent.putExtra("folio", folio);
        intent.putExtra("paciente", nombrePacienteFinal);
        intent.putExtra("doctor", doctor);
        intent.putExtra("fecha", fecha);
        intent.putExtra("hora", hora);
        intent.putExtra("motivo", motivo);
        startActivity(intent);
        finish();
    }

    private void actualizarInfoConsultorio(String doctor) {
        if (tvInfoConsultorio != null) {
            tvInfoConsultorio.setText(ConsultorioUbicacion.formatearResumenUbicacion(this, doctor));
        }
    }

    private void programarRecordatorio(String fecha, String hora, String doctor) {
        try {
            String fechaHoraCita = fecha + " " + hora;
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            Date date = sdf.parse(fechaHoraCita);

            if (date != null) {
                long tiempoCitaMs = date.getTime();
                long ahoraMs = System.currentTimeMillis();
                AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

                if (alarmManager == null) return;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    Toast.makeText(this, "La app requiere permiso para programar alarmas exactas.", Toast.LENGTH_LONG).show();
                    return;
                }

                int baseCode = (int) (Math.abs(tiempoCitaMs / 1000L) % 100000);
                boolean alMenosUno = false;

                // Alarma 2 horas antes
                long dosHorasAntes = tiempoCitaMs - (2L * 60L * 60L * 1000L);
                if (dosHorasAntes > ahoraMs) {
                    agendarAlarmaCita(alarmManager, dosHorasAntes, baseCode + 1, fecha, hora, doctor, "En 2 horas");
                    alMenosUno = true;
                }

                // Alarma 1 hora antes
                long unaHoraAntes = tiempoCitaMs - (1L * 60L * 60L * 1000L);
                if (unaHoraAntes > ahoraMs) {
                    agendarAlarmaCita(alarmManager, unaHoraAntes, baseCode + 2, fecha, hora, doctor, "En 1 hora");
                    alMenosUno = true;
                }

                // Si la cita es en menos de 1 hora, programar aviso inmediato de respaldo
                if (!alMenosUno && tiempoCitaMs > ahoraMs) {
                    agendarAlarmaCita(alarmManager, ahoraMs + 10000L, baseCode + 3, fecha, hora, doctor, "Próxima cita");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Aviso: No se pudo programar la notificación automática.", Toast.LENGTH_SHORT).show();
        }
    }

    private void agendarAlarmaCita(AlarmManager alarmManager, long triggerAtMs, int requestCode,
                                   String fecha, String hora, String doctor, String anticipacion) {
        Intent intent = new Intent(this, RecordatorioReceiver.class);
        intent.putExtra("tipo", "cita");
        intent.putExtra("fecha", fecha);
        intent.putExtra("hora", hora);
        intent.putExtra("doctor", doctor);
        intent.putExtra("anticipacion", anticipacion);
        intent.putExtra("notif_id", requestCode);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent);
    }
}