package com.example.proyecto_integrador;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private View btnVerPacientes, btnInventario, btnRegistrarDoctor, cardAccionesRapidas;
    private Button btnCerrarSesion;
    private TextView tvKpiPacientes, tvKpiStockAlertas;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        btnVerPacientes = findViewById(R.id.btnVerPacientes);
        btnInventario = findViewById(R.id.btnInventario);
        btnRegistrarDoctor = findViewById(R.id.btnRegistrarDoctor);
        cardAccionesRapidas = findViewById(R.id.cardAccionesRapidas);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        tvKpiPacientes = findViewById(R.id.tvKpiPacientes);
        tvKpiStockAlertas = findViewById(R.id.tvKpiStockAlertas);

        actualizarKpis();

        btnVerPacientes.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, VerHistorialClinicoActivity.class)));

        btnInventario.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, InventarioActivity.class)));

        btnRegistrarDoctor.setOnClickListener(v -> mostrarDialogoRegistrarDoctor());

        cardAccionesRapidas.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, VerHistorialClinicoActivity.class)));

        btnCerrarSesion.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarKpis();
    }

    private void actualizarKpis() {
        // Primero muestra local al instante, luego sincroniza con la nube
        int totalPacLocal = 0;
        Cursor cPac = dbHelper.obtenerPacientes();
        if (cPac != null) {
            totalPacLocal = cPac.getCount();
            cPac.close();
        }
        tvKpiPacientes.setText(String.valueOf(totalPacLocal));

        int alertasLocal = 0;
        Cursor cInv = dbHelper.obtenerInventario();
        if (cInv != null) {
            while (cInv.moveToNext()) {
                if (cInv.getInt(2) <= 15) alertasLocal++;
            }
            cInv.close();
        }
        tvKpiStockAlertas.setText(alertasLocal + (alertasLocal == 1 ? " crítica" : " críticas"));

        // Sincronizar KPIs en tiempo real desde la API nube (Neon PostgreSQL)
        RetrofitClient.getApiService().obtenerPacientes().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("pacientes") instanceof List) {
                    int total = ((List<?>) response.body().get("pacientes")).size();
                    tvKpiPacientes.setText(String.valueOf(total));
                }
            }
            @Override public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
        });

        RetrofitClient.getApiService().obtenerInventario().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("inventario") instanceof List) {
                    int alertas = 0;
                    for (Object obj : (List<?>) response.body().get("inventario")) {
                        if (obj instanceof Map) {
                            Object cantObj = ((Map<?, ?>) obj).get("cantidad");
                            int cant = (cantObj instanceof Number) ? ((Number) cantObj).intValue() : 0;
                            if (cant <= 15) alertas++;
                        }
                    }
                    tvKpiStockAlertas.setText(alertas + (alertas == 1 ? " crítica" : " críticas"));
                }
            }
            @Override public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
        });
    }

    private void mostrarDialogoRegistrarDoctor() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_registrar_doctor, null);
        EditText inputNombre = view.findViewById(R.id.etDocNombre);
        EditText inputUsuario = view.findViewById(R.id.etDocUsuario);
        EditText inputPassword = view.findViewById(R.id.etDocPassword);
        Button btnCancelar = view.findViewById(R.id.btnCancelarDoc);
        Button btnGuardar = view.findViewById(R.id.btnGuardarDoc);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancelar.setOnClickListener(v -> dialog.dismiss());
        btnGuardar.setOnClickListener(v -> {
            String nombre = inputNombre.getText().toString().trim();
            String usuario = inputUsuario.getText().toString().trim();
            String password = inputPassword.getText().toString().trim();

            if (nombre.isEmpty() || usuario.isEmpty() || password.isEmpty()) {
                Toast.makeText(MainActivity.this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> doctorData = new HashMap<>();
            doctorData.put("nombre", nombre);
            doctorData.put("usuario", usuario);
            doctorData.put("password", password);

            RetrofitClient.getApiService().registrarDoctor(doctorData).enqueue(new Callback<Map<String, Object>>() {
                @Override
                public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                    if (response.isSuccessful()) {
                        dbHelper.insertarUsuario(nombre, usuario, password, "dentista", "Ninguna");
                        Toast.makeText(MainActivity.this, "Doctor registrado en la nube y local", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    } else if (response.code() == 400) {
                        Toast.makeText(MainActivity.this, "Error: El usuario ya existe en el sistema", Toast.LENGTH_SHORT).show();
                    } else {
                        boolean insertado = dbHelper.insertarUsuario(nombre, usuario, password, "dentista", "Ninguna");
                        Toast.makeText(MainActivity.this, insertado ? "Doctor guardado localmente (API: " + response.code() + ")" : "Error al registrar doctor", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                }

                @Override
                public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                    boolean insertado = dbHelper.insertarUsuario(nombre, usuario, password, "dentista", "Ninguna");
                    Toast.makeText(MainActivity.this, insertado ? "Sin conexión: doctor guardado localmente" : "Error: El usuario ya existe", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
        });

        dialog.show();
    }
}
