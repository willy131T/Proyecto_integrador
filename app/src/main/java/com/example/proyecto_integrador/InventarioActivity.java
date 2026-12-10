package com.example.proyecto_integrador;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;

public class InventarioActivity extends AppCompatActivity {

    private static class MaterialItem {
        int id, cantidad;
        String nombre, categoria;
        MaterialItem(int id, String nombre, int cantidad, String categoria) {
            this.id = id;
            this.nombre = nombre;
            this.cantidad = cantidad;
            this.categoria = categoria;
        }
    }

    private EditText etNombre, etCantidad, etCategoria, etBuscar;
    private Button btnGuardar;
    private TextView tvContador;
    private ListView lvInventario;
    private DatabaseHelper dbHelper;

    private final ArrayList<MaterialItem> todos = new ArrayList<>();
    private final ArrayList<MaterialItem> filtrados = new ArrayList<>();
    private InventarioCardAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventario);

        dbHelper = new DatabaseHelper(this);

        etNombre = findViewById(R.id.etNombreMaterial);
        etCantidad = findViewById(R.id.etCantidadMaterial);
        etCategoria = findViewById(R.id.etCategoriaMaterial);
        etBuscar = findViewById(R.id.etBuscarInventario);
        btnGuardar = findViewById(R.id.btnGuardarMaterial);
        tvContador = findViewById(R.id.tvContadorMateriales);
        lvInventario = findViewById(R.id.lvInventario);

        findViewById(R.id.btnBackInventario).setOnClickListener(v -> finish());

        adapter = new InventarioCardAdapter();
        lvInventario.setAdapter(adapter);

        cargarInventario();

        btnGuardar.setOnClickListener(v -> guardarMaterial());

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { aplicarFiltro(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        lvInventario.setOnItemClickListener((parent, view, position, id) -> {
            MaterialItem m = filtrados.get(position);
            mostrarMenuOpciones(m.id, m.nombre, m.cantidad, m.categoria);
        });
    }

    private void guardarMaterial() {
        String nombre = etNombre.getText().toString().trim();
        String cantidadStr = etCantidad.getText().toString().trim();
        String categoria = etCategoria.getText().toString().trim();

        if (nombre.isEmpty() || cantidadStr.isEmpty() || categoria.isEmpty()) {
            Toast.makeText(this, "Por favor llena todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        int cantidad = Integer.parseInt(cantidadStr);
        boolean insertado = dbHelper.insertarMaterial(nombre, cantidad, categoria);
        if (insertado) {
            Toast.makeText(this, "Material registrado con éxito", Toast.LENGTH_SHORT).show();
            etNombre.setText("");
            etCantidad.setText("");
            etCategoria.setText("");
            cargarInventario();
        } else {
            Toast.makeText(this, "Error al registrar el material", Toast.LENGTH_SHORT).show();
        }
    }

    private void cargarInventario() {
        todos.clear();
        Cursor cursor = dbHelper.obtenerInventario();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                todos.add(new MaterialItem(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getInt(2),
                        cursor.getString(3)
                ));
            }
            cursor.close();
        }
        aplicarFiltro();
    }

    private void aplicarFiltro() {
        String q = etBuscar.getText().toString().trim().toLowerCase();
        filtrados.clear();
        for (MaterialItem m : todos) {
            if (q.isEmpty() || m.nombre.toLowerCase().contains(q) || m.categoria.toLowerCase().contains(q)) {
                filtrados.add(m);
            }
        }
        tvContador.setText(filtrados.size() + " materiales registrados");
        adapter.notifyDataSetChanged();
    }

    private void mostrarMenuOpciones(int idMaterial, String nombreActual, int cantidadActual, String categoriaActual) {
        String[] opciones = {"✏️ Editar Material", "🗑️ Eliminar Material"};
        new AlertDialog.Builder(this)
                .setTitle("Opciones: " + nombreActual)
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) mostrarDialogoEditar(idMaterial, nombreActual, cantidadActual, categoriaActual);
                    else eliminarMaterialConfirmacion(idMaterial, nombreActual);
                })
                .show();
    }

    private void mostrarDialogoEditar(int idMaterial, String nombreActual, int cantidadActual, String categoriaActual) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        EditText inputNombre = new EditText(this);
        inputNombre.setText(nombreActual);
        layout.addView(inputNombre);

        EditText inputCantidad = new EditText(this);
        inputCantidad.setText(String.valueOf(cantidadActual));
        inputCantidad.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(inputCantidad);

        EditText inputCategoria = new EditText(this);
        inputCategoria.setText(categoriaActual);
        layout.addView(inputCategoria);

        new AlertDialog.Builder(this)
                .setTitle("Editar: " + nombreActual)
                .setView(layout)
                .setPositiveButton("Actualizar", (dialog, which) -> {
                    String nuevoNombre = inputNombre.getText().toString().trim();
                    String nuevaCantStr = inputCantidad.getText().toString().trim();
                    String nuevaCat = inputCategoria.getText().toString().trim();
                    if (!nuevoNombre.isEmpty() && !nuevaCantStr.isEmpty()) {
                        if (dbHelper.actualizarMaterial(idMaterial, nuevoNombre, Integer.parseInt(nuevaCantStr), nuevaCat)) {
                            Toast.makeText(InventarioActivity.this, "Material actualizado", Toast.LENGTH_SHORT).show();
                            cargarInventario();
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void eliminarMaterialConfirmacion(int idMaterial, String nombreActual) {
        new AlertDialog.Builder(this)
                .setTitle("¿Eliminar " + nombreActual + "?")
                .setMessage("Esta acción no se puede deshacer.")
                .setPositiveButton("Sí, eliminar", (dialog, which) -> {
                    if (dbHelper.eliminarMaterial(idMaterial)) {
                        Toast.makeText(InventarioActivity.this, "Material eliminado", Toast.LENGTH_SHORT).show();
                        cargarInventario();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private String iconoCategoria(String cat) {
        String c = cat.toLowerCase();
        if (c.contains("med")) return "💊";
        if (c.contains("desech")) return "🧤";
        if (c.contains("inst")) return "🩺";
        return "🧪";
    }

    private class InventarioCardAdapter extends BaseAdapter {
        @Override public int getCount() { return filtrados.size(); }
        @Override public Object getItem(int pos) { return filtrados.get(pos); }
        @Override public long getItemId(int pos) { return filtrados.get(pos).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(InventarioActivity.this)
                        .inflate(R.layout.item_inventario_card, parent, false);
            }
            MaterialItem m = filtrados.get(position);
            ((TextView) convertView.findViewById(R.id.tvInvIcono)).setText(iconoCategoria(m.categoria));
            ((TextView) convertView.findViewById(R.id.tvInvNombre)).setText(m.nombre);
            ((TextView) convertView.findViewById(R.id.tvInvCantidad)).setText(m.cantidad + " unidades");
            ((TextView) convertView.findViewById(R.id.tvInvCategoria)).setText(m.categoria);

            TextView tvAlerta = convertView.findViewById(R.id.tvInvAlerta);
            if (m.cantidad <= 15) {
                tvAlerta.setVisibility(View.VISIBLE);
                tvAlerta.setText("⚠ Stock alert");
                tvAlerta.setBackgroundResource(R.drawable.bg_pill_red);
                tvAlerta.setTextColor(Color.parseColor("#B91C1C"));
            } else if (m.cantidad <= 20) {
                tvAlerta.setVisibility(View.VISIBLE);
                tvAlerta.setText("⚠ Stock moderado");
                tvAlerta.setBackgroundResource(R.drawable.bg_pill_yellow);
                tvAlerta.setTextColor(Color.parseColor("#B45309"));
            } else {
                tvAlerta.setVisibility(View.GONE);
            }
            return convertView;
        }
    }
}
