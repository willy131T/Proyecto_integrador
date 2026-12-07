package com.example.proyecto_integrador;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ConsultorioUbicacion {

    public static class InfoConsultorio {
        public final String doctor;
        public final String nombreClinica;
        public final String direccion;
        public final double latitud;
        public final double longitud;

        public InfoConsultorio(String doctor, String nombreClinica, String direccion, double latitud, double longitud) {
            this.doctor = doctor;
            this.nombreClinica = nombreClinica;
            this.direccion = direccion;
            this.latitud = latitud;
            this.longitud = longitud;
        }
    }

    private static final Map<String, InfoConsultorio> CONSULTORIOS = new LinkedHashMap<>();

    static {
        CONSULTORIOS.put("Dr. Admin", new InfoConsultorio(
                "Dr. Admin",
                "OdontoCloud Sede Centro",
                "Av. Reforma 222, Juárez, Cuauhtémoc, CDMX",
                19.4296, -99.1636
        ));
        CONSULTORIOS.put("Dra. López", new InfoConsultorio(
                "Dra. López",
                "OdontoCloud Sede Roma",
                "Av. Álvaro Obregón 150, Roma Norte, CDMX",
                19.4182, -99.1605
        ));
        CONSULTORIOS.put("Dr. Martínez", new InfoConsultorio(
                "Dr. Martínez",
                "OdontoCloud Sede Polanco",
                "Av. Presidente Masaryk 111, Polanco, CDMX",
                19.4319, -99.1862
        ));
    }

    public static InfoConsultorio obtenerPorDoctor(String doctor) {
        if (doctor != null && CONSULTORIOS.containsKey(doctor)) {
            return CONSULTORIOS.get(doctor);
        }
        return CONSULTORIOS.get("Dr. Admin");
    }

    public static Location obtenerUltimaUbicacion(Context context) {
        boolean fine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            return null;
        }
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;

        Location best = null;
        for (String provider : lm.getProviders(true)) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getAccuracy() < best.getAccuracy())) {
                    best = l;
                }
            } catch (SecurityException ignored) {
            }
        }
        return best;
    }

    public static float calcularDistanciaKm(Location origen, InfoConsultorio destino) {
        if (origen == null || destino == null) return -1f;
        float[] results = new float[1];
        Location.distanceBetween(origen.getLatitude(), origen.getLongitude(), destino.latitud, destino.longitud, results);
        return results[0] / 1000f;
    }

    public static String obtenerDoctorMasCercano(Location origen) {
        if (origen == null) return null;
        String masCercano = null;
        float minDist = Float.MAX_VALUE;
        for (InfoConsultorio info : CONSULTORIOS.values()) {
            float d = calcularDistanciaKm(origen, info);
            if (d >= 0 && d < minDist) {
                minDist = d;
                masCercano = info.doctor;
            }
        }
        return masCercano;
    }

    public static String formatearResumenUbicacion(Context context, String doctor) {
        InfoConsultorio info = obtenerPorDoctor(doctor);
        Location ubicacion = obtenerUltimaUbicacion(context);
        StringBuilder sb = new StringBuilder();
        sb.append("🏥 ").append(info.nombreClinica).append("\n");
        sb.append("📍 ").append(info.direccion);
        if (ubicacion != null) {
            float distKm = calcularDistanciaKm(ubicacion, info);
            String masCercano = obtenerDoctorMasCercano(ubicacion);
            sb.append(String.format(Locale.getDefault(), "\n📏 Aprox. %.1f km de tu ubicación", distKm));
            if (info.doctor.equals(masCercano)) {
                sb.append(" (Consultorio más cercano)");
            }
        }
        return sb.toString();
    }

    public static void abrirEnGoogleMaps(Context context, String doctor) {
        InfoConsultorio info = obtenerPorDoctor(doctor);
        String uriStr = String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                info.latitud, info.longitud, info.latitud, info.longitud, Uri.encode(info.nombreClinica));
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uriStr));
        try {
            context.startActivity(intent);
        } catch (Exception e) {
            String webUrl = String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
                    info.latitud, info.longitud);
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)));
            } catch (Exception ex) {
                Toast.makeText(context, "No se encontró aplicación de mapas instalada.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
