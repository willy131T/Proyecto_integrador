package com.example.proyecto_integrador;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistroActivity extends AppCompatActivity {

    private EditText etNombre, etUsuario, etPassword, etEdad, etAlergias;
    private Button btnSiguiente, btnVolverPaso1, btnRegistrar;
    private LinearLayout layoutPaso1, layoutPaso2;
    private TextView tvPasoIndicador;
    private ProgressBar progressRegistro;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);

        dbHelper = new DatabaseHelper(this);

        etNombre = findViewById(R.id.etRegNombre);
        etUsuario = findViewById(R.id.etRegUsuario);
        etPassword = findViewById(R.id.etRegPassword);
        etEdad = findViewById(R.id.etRegEdad);
        etAlergias = findViewById(R.id.etRegAlergias);

        layoutPaso1 = findViewById(R.id.layoutPaso1);
        layoutPaso2 = findViewById(R.id.layoutPaso2);
        tvPasoIndicador = findViewById(R.id.tvPasoIndicador);
        progressRegistro = findViewById(R.id.progressRegistro);

        btnSiguiente = findViewById(R.id.btnSiguientePaso);
        btnVolverPaso1 = findViewById(R.id.btnVolverPaso1);
        btnRegistrar = findViewById(R.id.btnRegistrarseFinal);

        btnSiguiente.setOnClickListener(v -> avanzarAlPaso2());
        btnVolverPaso1.setOnClickListener(v -> mostrarPaso(1));
        btnRegistrar.setOnClickListener(v -> registrarPaciente());
    }

    private void avanzarAlPaso2() {
        String nombre = etNombre.getText().toString().trim();
        String edadStr = etEdad.getText().toString().trim();

        if (nombre.isEmpty() || edadStr.isEmpty()) {
            Toast.makeText(this, "Ingresa tu nombre completo y edad para continuar", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int edad = Integer.parseInt(edadStr);
            if (edad <= 0 || edad > 120) {
                Toast.makeText(this, "Ingresa una edad válida", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa una edad válida", Toast.LENGTH_SHORT).show();
            return;
        }

        mostrarPaso(2);
    }

    private void mostrarPaso(int paso) {
        if (paso == 1) {
            layoutPaso1.setVisibility(View.VISIBLE);
            layoutPaso2.setVisibility(View.GONE);
            tvPasoIndicador.setText("Paso 1 de 2: Tus datos");
            progressRegistro.setProgress(1);
        } else {
            layoutPaso1.setVisibility(View.GONE);
            layoutPaso2.setVisibility(View.VISIBLE);
            tvPasoIndicador.setText("Paso 2 de 2: Usuario y contraseña");
            progressRegistro.setProgress(2);
        }
    }

    private void registrarPaciente() {
        final String nombre = etNombre.getText().toString().trim();
        final String usuario = etUsuario.getText().toString().trim();
        final String password = etPassword.getText().toString().trim();
        String edadStr = etEdad.getText().toString().trim();
        final String alergias = etAlergias.getText().toString().trim().isEmpty() ? "Ninguna" : etAlergias.getText().toString().trim();

        if (nombre.isEmpty() || usuario.isEmpty() || password.isEmpty() || edadStr.isEmpty()) {
            Toast.makeText(this, "Por favor completa los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        final int edad;
        try {
            edad = Integer.parseInt(edadStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa una edad válida", Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegistrar.setEnabled(false);

        // 1. Enviar registro a la API central
        Map<String, Object> data = new HashMap<>();
        data.put("nombre", nombre);
        data.put("usuario", usuario);
        data.put("password", password);
        data.put("edad", edad);
        data.put("alergias", alergias);

        RetrofitClient.getApiService().registrarPaciente(data).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                btnRegistrar.setEnabled(true);
                if (response.isSuccessful()) {
                    // Guardar copia local
                    dbHelper.insertarUsuarioCompleto(nombre, usuario, password, "paciente", edad, alergias, "Sin tratamiento");
                    Toast.makeText(RegistroActivity.this, "¡Registro sincronizado exitosamente!", Toast.LENGTH_LONG).show();
                    finish();
                } else if (response.code() == 400) {
                    Toast.makeText(RegistroActivity.this, "El nombre de usuario ya existe en el servidor.", Toast.LENGTH_SHORT).show();
                } else {
                    registrarLocal(nombre, usuario, password, edad, alergias);
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                btnRegistrar.setEnabled(true);
                registrarLocal(nombre, usuario, password, edad, alergias);
            }
        });
    }

    private void registrarLocal(String nombre, String usuario, String password, int edad, String alergias) {
        boolean insertado = dbHelper.insertarUsuarioCompleto(nombre, usuario, password, "paciente", edad, alergias, "Sin tratamiento");
        if (insertado) {
            Toast.makeText(this, "¡Registro guardado en modo local!", Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, "Error: El usuario ya existe localmente", Toast.LENGTH_SHORT).show();
        }
    }
}