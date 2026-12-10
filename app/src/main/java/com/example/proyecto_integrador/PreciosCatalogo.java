package com.example.proyecto_integrador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo único de precios estimados por procedimiento (usado como fallback instantáneo offline/Render).
 */
public final class PreciosCatalogo {

    public static class Item {
        public final String procedimiento;
        public final String categoria;
        public final String duracion;
        public final String precio;
        public final String detalle;

        public Item(String procedimiento, String categoria, String duracion, String precio, String detalle) {
            this.procedimiento = procedimiento;
            this.categoria = categoria;
            this.duracion = duracion;
            this.precio = precio;
            this.detalle = detalle;
        }
    }

    private PreciosCatalogo() {}

    public static List<Item> obtenerFallback() {
        List<Item> list = new ArrayList<>();
        list.add(new Item("Revisión general y diagnóstico", "Preventiva", "30 min", "$450.00 MXN", "Valoración bucal completa y plan de tratamiento."));
        list.add(new Item("Limpieza dental (Profilaxis)", "Preventiva", "45 min", "$650.00 MXN", "Eliminación de sarro con ultrasonido y pulido."));
        list.add(new Item("Resina / Calce estético", "Restauración", "50 min", "$750.00 - $950.00 MXN", "Obturación estética del tono natural del diente."));
        list.add(new Item("Ortodoncia (Ajuste / Revisión)", "Ortodoncia", "40 min", "$850.00 MXN", "Cambio de ligas, arcos y control mensual."));
        list.add(new Item("Dolor agudo / Urgencia", "Urgencias", "45 min", "$700.00 - $1,100.00 MXN", "Atención inmediata para alivio de dolor o infección."));
        list.add(new Item("Extracción dental simple", "Cirugía", "45 min", "$900.00 - $1,300.00 MXN", "Incluye anestesia local y sutura simple si aplica."));
        list.add(new Item("Blanqueamiento dental LED", "Estética", "60 min", "$1,800.00 - $2,400.00 MXN", "Sesión clínica de aclaramiento dental asistido."));
        list.add(new Item("Endodoncia (Conductos)", "Especialidad", "75 min", "$2,500.00 - $3,500.00 MXN", "Tratamiento de conductos radiculares por especialista."));
        return list;
    }

    public static List<Item> parsearDesdeApi(Object procedimientosObj) {
        if (!(procedimientosObj instanceof List)) {
            return obtenerFallback();
        }
        List<Item> parsed = new ArrayList<>();
        for (Object obj : (List<?>) procedimientosObj) {
            if (obj instanceof Map) {
                Map<?, ?> m = (Map<?, ?>) obj;
                String proc = str(m.get("procedimiento"), "");
                if (proc.isEmpty()) continue;
                parsed.add(new Item(
                        proc,
                        str(m.get("categoria"), "General"),
                        str(m.get("duracion"), "45 min"),
                        str(m.get("precio_estimado"), "$450.00 MXN"),
                        str(m.get("detalle"), "")
                ));
            }
        }
        return parsed.isEmpty() ? obtenerFallback() : parsed;
    }

    public static Map<String, Item> mapaPorNombre(List<Item> items) {
        Map<String, Item> map = new LinkedHashMap<>();
        for (Item it : items) {
            map.put(it.procedimiento, it);
        }
        return map;
    }

    private static String str(Object v, String def) {
        return v != null ? String.valueOf(v) : def;
    }
}
