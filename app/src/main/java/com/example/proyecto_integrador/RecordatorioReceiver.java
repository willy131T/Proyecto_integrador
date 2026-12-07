package com.example.proyecto_integrador;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

public class RecordatorioReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "canal_citas";
    private static final String CHANNEL_MED_ID = "canal_medicamentos";

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) return;

        String tipo = intent.getStringExtra("tipo");
        int notifId = intent.getIntExtra("notif_id", 1);

        if ("medicamento".equals(tipo)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channelMed = new NotificationChannel(
                        CHANNEL_MED_ID,
                        "Recordatorios de Medicamentos",
                        NotificationManager.IMPORTANCE_HIGH
                );
                channelMed.setDescription("Recordatorios periódicos para toma de medicamentos");
                notificationManager.createNotificationChannel(channelMed);
            }

            String medicamento = intent.getStringExtra("medicamento");
            String dosis = intent.getStringExtra("dosis");
            int frecuenciaHoras = intent.getIntExtra("frecuencia_horas", 8);

            Intent i = new Intent(context, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            PendingIntent pendingIntent = PendingIntent.getActivity(context, notifId, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            String texto = "Toca tomar: " + (medicamento != null ? medicamento : "tu medicamento")
                    + (dosis != null && !dosis.isEmpty() ? " (" + dosis + ")" : "");

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_MED_ID)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("💊 Hora de tu medicamento")
                    .setContentText(texto)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(texto + " · Cada " + frecuenciaHoras + " hrs."))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);

            notificationManager.notify(notifId, builder.build());

            // Encadenar siguiente alarma exacta según frecuencia en horas
            if (frecuenciaHoras > 0) {
                long siguienteMs = System.currentTimeMillis() + (frecuenciaHoras * 60L * 60L * 1000L);
                AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                if (alarmManager != null) {
                    Intent nextIntent = new Intent(context, RecordatorioReceiver.class);
                    nextIntent.putExtra("tipo", "medicamento");
                    nextIntent.putExtra("medicamento", medicamento);
                    nextIntent.putExtra("dosis", dosis);
                    nextIntent.putExtra("frecuencia_horas", frecuenciaHoras);
                    nextIntent.putExtra("notif_id", notifId);

                    PendingIntent nextPending = PendingIntent.getBroadcast(
                            context,
                            notifId,
                            nextIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExact(AlarmManager.RTC_WAKEUP, siguienteMs, nextPending);
                    }
                }
            }
            return;
        }

        // Notificación de Cita Dental (2 horas antes / 1 hora antes)
        String fecha = intent.getStringExtra("fecha");
        String hora = intent.getStringExtra("hora");
        String doctor = intent.getStringExtra("doctor");
        String anticipacion = intent.getStringExtra("anticipacion");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de Citas",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Canal para notificar a los pacientes");
            notificationManager.createNotificationChannel(channel);
        }

        Intent i = new Intent(context, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, notifId, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String cuerpo = (anticipacion != null ? anticipacion + ": " : "")
                + "Cita con " + (doctor != null ? doctor : "tu especialista")
                + " el " + (fecha != null ? fecha : "")
                + " a las " + (hora != null ? hora : "") + " hrs.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("🦷 ¡Recordatorio de tu Cita Dental!")
                .setContentText(cuerpo)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(cuerpo))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        notificationManager.notify(notifId, builder.build());
    }
}