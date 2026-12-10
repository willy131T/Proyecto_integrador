package com.example.proyecto_integrador;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VerHistorialClinicoActivity extends AppCompatActivity {

    private static class PacienteItem {
        String nombre, alergias, tratamiento;
        int edad;
        PacienteItem(String nombre, int edad, String alergias, String tratamiento) {
            this.nombre = nombre;
            this.edad = edad;
            this.alergias = alergias;
            this.tratamiento = tratamiento;
        }
    }

    private ListView lvPacientes;
    private EditText etBuscar;
    private TextView chipTodos, chipAlergias, chipTratamiento;
    private DatabaseHelper dbHelper;
    private final ArrayList<PacienteItem> todosLosPacientes = new ArrayList<>();
    private final ArrayList<PacienteItem> filtrados = new ArrayList<>();
    private PacienteCardAdapter adapter;
    private String filtroActivo = "todos";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ver_historial_clinico);

        dbHelper = new DatabaseHelper(this);
        lvPacientes = findViewById(R.id.lvPacientes);
        etBuscar = findViewById(R.id.etBuscarPaciente);
        chipTodos = findViewById(R.id.chipTodos);
        chipAlergias = findViewById(R.id.chipAlergias);
        chipTratamiento = findViewById(R.id.chipTratamiento);

        findViewById(R.id.btnBackPacientes).setOnClickListener(v -> finish());

        adapter = new PacienteCardAdapter();
        lvPacientes.setAdapter(adapter);

        chipTodos.setOnClickListener(v -> seleccionarFiltro("todos"));
        chipAlergias.setOnClickListener(v -> seleccionarFiltro("alergias"));
        chipTratamiento.setOnClickListener(v -> seleccionarFiltro("tratamiento"));

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { aplicarFiltros(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        lvPacientes.setOnItemClickListener((parent, view, position, id) -> {
            PacienteItem p = filtrados.get(position);
            String info = "👤 Nombre: " + p.nombre +
                    "\n🎂 Edad: " + p.edad + " años" +
                    "\n⚠️ Alergias: " + p.alergias +
                    "\n🦷 Tratamiento: " + p.tratamiento;
            Intent intent = new Intent(VerHistorialClinicoActivity.this, DetallePacienteActivity.class);
            intent.putExtra("nombre_paciente", p.nombre);
            intent.putExtra("edad_paciente", p.edad);
            intent.putExtra("alergias_paciente", p.alergias);
            intent.putExtra("tratamiento_paciente", p.tratamiento);
            intent.putExtra("info_paciente", info);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarPacientes();
    }

    private void seleccionarFiltro(String filtro) {
        filtroActivo = filtro;
        actualizarEstiloChip(chipTodos, filtro.equals("todos"));
        actualizarEstiloChip(chipAlergias, filtro.equals("alergias"));
        actualizarEstiloChip(chipTratamiento, filtro.equals("tratamiento"));
        aplicarFiltros();
    }

    private void actualizarEstiloChip(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_pill_blue : R.drawable.bg_pill_gray);
        chip.setTextColor(Color.parseColor(activo ? "#1D4ED8" : "#334155"));
    }

    private void cargarPacientes() {
        RetrofitClient.getApiService().obtenerPacientes().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().get("pacientes") instanceof List) {
                    todosLosPacientes.clear();
                    for (Object obj : (List<?>) response.body().get("pacientes")) {
                        if (obj instanceof Map) {
                            Map<?, ?> m = (Map<?, ?>) obj;
                            String nombre = m.get("nombre") != null ? String.valueOf(m.get("nombre")) : "Sin nombre";
                            int edad = (m.get("edad") instanceof Number) ? ((Number) m.get("edad")).intValue() : 0;
                            String alergias = m.get("alergias") != null && !String.valueOf(m.get("alergias")).isEmpty()
                                    ? String.valueOf(m.get("alergias")) : "Ninguna";
                            String tratamiento = m.get("tratamiento") != null && !String.valueOf(m.get("tratamiento")).isEmpty()
                                    ? String.valueOf(m.get("tratamiento")) : "Pendiente";
                            todosLosPacientes.add(new PacienteItem(nombre, edad, alergias, tratamiento));
                        }
                    }
                    aplicarFiltros();
                } else {
                    cargarPacientesLocal();
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                cargarPacientesLocal();
            }
        });
    }

    private void cargarPacientesLocal() {
        todosLosPacientes.clear();
        Cursor cursor = dbHelper.obtenerPacientes();
        if (cursor == null || cursor.getCount() == 0) {
            if (cursor != null) cursor.close();
            Toast.makeText(this, "No hay expedientes clínicos registrados", Toast.LENGTH_SHORT).show();
            aplicarFiltros();
            return;
        }
        while (cursor.moveToNext()) {
            String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
            int edad = cursor.getInt(cursor.getColumnIndexOrThrow("edad"));
            String alergias = cursor.getString(cursor.getColumnIndexOrThrow("alergias"));
            String tratamiento = cursor.getString(cursor.getColumnIndexOrThrow("tratamiento"));
            if (alergias == null || alergias.isEmpty()) alergias = "Ninguna";
            if (tratamiento == null || tratamiento.isEmpty()) tratamiento = "Pendiente";
            todosLosPacientes.add(new PacienteItem(nombre, edad, alergias, tratamiento));
        }
        cursor.close();
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String q = etBuscar.getText().toString().trim().toLowerCase();
        filtrados.clear();
        for (PacienteItem p : todosLosPacientes) {
            boolean matchFiltro = filtroActivo.equals("todos")
                    || (filtroActivo.equals("alergias") && !p.alergias.equalsIgnoreCase("Ninguna"))
                    || (filtroActivo.equals("tratamiento") && !p.tratamiento.equalsIgnoreCase("Sin tratamiento") && !p.tratamiento.equalsIgnoreCase("Pendiente"));
            boolean matchQuery = q.isEmpty()
                    || p.nombre.toLowerCase().contains(q)
                    || p.alergias.toLowerCase().contains(q)
                    || p.tratamiento.toLowerCase().contains(q);
            if (matchFiltro && matchQuery) filtrados.add(p);
        }
        adapter.notifyDataSetChanged();
    }

    private String obtenerIniciales(String nombre) {
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
        }
        return nombre.length() >= 1 ? nombre.substring(0, 1).toUpperCase() : "P";
    }

    private class PacienteCardAdapter extends BaseAdapter {
        @Override public int getCount() { return filtrados.size(); }
        @Override public Object getItem(int pos) { return filtrados.get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(VerHistorialClinicoActivity.this)
                        .inflate(R.layout.item_paciente_card, parent, false);
            }
            PacienteItem p = filtrados.get(position);
            ((TextView) convertView.findViewById(R.id.tvIniciales)).setText(obtenerIniciales(p.nombre));
            ((TextView) convertView.findViewById(R.id.tvNombrePacienteCard)).setText(p.nombre);
            ((TextView) convertView.findViewById(R.id.tvEdadBadge)).setText(p.edad + " años");

            TextView tvAlergias = convertView.findViewById(R.id.tvAlergiasBadge);
            boolean tieneAlergia = !p.alergias.equalsIgnoreCase("Ninguna");
            tvAlergias.setText((tieneAlergia ? "⚠️ Alergias: " : "✓ Alergias: ") + p.alergias);
            tvAlergias.setBackgroundResource(tieneAlergia ? R.drawable.bg_pill_red : R.drawable.bg_pill_green);
            tvAlergias.setTextColor(Color.parseColor(tieneAlergia ? "#B91C1C" : "#15803D"));

            ((TextView) convertView.findViewById(R.id.tvTratamientoBox)).setText("🦷 " + p.tratamiento);
            return convertView;
        }
    }
}
