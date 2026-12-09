package mx.edu.uth.GPS_360;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.List;

import mx.edu.uth.GPS_360.dto.CoordenadaResponse;
import mx.edu.uth.GPS_360.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CapturaService extends Service {

    private static final String CANAL_ID = "canal_captura";
    private static final int NOTIFICACION_ID = 2;
    private static final long INTERVALO_MS = 10000;

    private NotificationManager manager;

    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;

    private String usuario;
    private String trayecto;

    private int puntosEnviados = 0;
    private boolean pausado = false;

    @Override
    public void onCreate() {
        super.onCreate();

        manager = getSystemService(NotificationManager.class);

        crearCanal();

        clienteUbicacion =
                LocationServices.getFusedLocationProviderClient(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String accion = intent.getAction();

        if ("PAUSAR".equals(accion)) {
            pausado = true;

            if (clienteUbicacion != null && locationCallback != null) {
                clienteUbicacion.removeLocationUpdates(locationCallback);
            }

            actualizarNotificacion();
            return START_NOT_STICKY;
        }

        if ("REANUDAR".equals(accion)) {
            pausado = false;
            iniciarActualizaciones();
            actualizarNotificacion();
            return START_NOT_STICKY;
        }

        usuario = intent.getStringExtra("usuario");
        trayecto = intent.getStringExtra("trayecto");

        if (usuario == null || trayecto == null ||
                usuario.trim().isEmpty() || trayecto.trim().isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }

        puntosEnviados = 0;
        pausado = false;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICACION_ID,
                    crearNotificacion(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            );
        } else {
            startForeground(NOTIFICACION_ID, crearNotificacion());
        }

        iniciarActualizaciones();

        return START_NOT_STICKY;
    }
    private void iniciarActualizaciones() {

        boolean permisoFino =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean permisoAproximado =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!permisoFino && !permisoAproximado) {
            Log.e("CAPTURA", "No hay permiso de ubicación");
            stopSelf();
            return;
        }

        locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                INTERVALO_MS
        )
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();

        locationCallback = new LocationCallback() {

            @Override
            public void onLocationResult(
                    @NonNull LocationResult locationResult) {
                if (pausado) return;

                List<Location> ubicaciones =
                        locationResult.getLocations();

                for (Location ubicacion : ubicaciones) {

                    if (ubicacion != null) {

                        guardarCoordenada(
                                ubicacion.getLatitude(),
                                ubicacion.getLongitude()
                        );
                    }
                }
            }
        };

        try {

            clienteUbicacion.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    getMainLooper()
            );

            Log.d("CAPTURA", "Captura GPS iniciada");

        } catch (SecurityException e) {

            Log.e("CAPTURA", "Permiso de ubicación no disponible", e);
            stopSelf();
        }
    }

    private void guardarCoordenada(
            double latitud,
            double longitud) {

        WebApiAdapter.getApiService()
                .guardarCoordenada(
                        usuario,
                        trayecto,
                        latitud,
                        longitud
                )
                .enqueue(new Callback<CoordenadaResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<CoordenadaResponse> call,
                            @NonNull Response<CoordenadaResponse> response) {

                        CoordenadaResponse body = response.body();

                        if (response.isSuccessful()
                                && body != null
                                && body.isGuardado()) {

                            puntosEnviados++;

                            actualizarNotificacion();

                            Log.d("CAPTURA",
                                    "Puntos enviados: " + puntosEnviados);

                        } else {

                            Log.e("CAPTURA",
                                    "Error del servidor: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<CoordenadaResponse> call,
                            @NonNull Throwable t) {

                        Log.e("CAPTURA",
                                "Error de conexión: " + t.getMessage());
                    }
                });
    }

    private void crearCanal() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel canal = new NotificationChannel(
                    CANAL_ID,
                    "Captura GPS",
                    NotificationManager.IMPORTANCE_LOW
            );

            canal.setDescription(
                    "Muestra el avance de captura de coordenadas"
            );

            manager.createNotificationChannel(canal);
        }
    }

    private Notification crearNotificacion() {

        Intent abrir = new Intent(this, TrayectoActivity.class);

        PendingIntent pendiente = PendingIntent.getActivity(
                this,
                0,
                abrir,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CANAL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("GPS 360 activo")
                .setContentText(
                        trayecto + " · " +
                                puntosEnviados + " puntos enviados"
                )
                .setContentIntent(pendiente)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void actualizarNotificacion() {

        manager.notify(
                NOTIFICACION_ID,
                crearNotificacion()
        );
    }

    @Override
    public void onDestroy() {

        if (clienteUbicacion != null && locationCallback != null) {

            clienteUbicacion.removeLocationUpdates(locationCallback);
        }

        Log.d("CAPTURA", "Servicio de captura detenido");

        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}