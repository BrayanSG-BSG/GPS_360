package mx.edu.uth.GPS_360;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.os.Build;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.Locale;

import mx.edu.uth.GPS_360.dto.CoordenadaResponse;
import mx.edu.uth.GPS_360.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TrayectoActivity extends AppCompatActivity {
    private static final long INTERVALO_MS = 10000;
    private EditText etTrayecto;
    private Button btnCaptura;
    private Button btnPausa;
    private Chronometer cronometro;
    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private boolean capturando = false;
    private boolean pausado = false;
    private long tiempoPausado = 0;
    private int puntosEnviados = 0;
    private String username;
    private String trayecto;


    private final ActivityResultLauncher<String> notificacionesLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    concedido -> validarPermisoUbicacion()
            );
    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> {
                        Boolean finaccess = resultado.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        if (Boolean.TRUE.equals(finaccess)) {
                            iniciarCaptura();
                        } else {
                            Toast.makeText(this,
                                    "Se necesita el permiso de ubicación",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trayecto);

        // Inicialización de Vistas
        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        btnPausa = findViewById(R.id.btnPausa);
        cronometro = findViewById(R.id.cronometro);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);

        cronometro.setBase(SystemClock.elapsedRealtime());

        // Obtener usuario desde el Intent
        username  = getIntent().getStringExtra("usuario");
        if (username == null) {
            username = "invitado";
        }

        // Servicios de Ubicación
        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);

        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();

        // ESTAS LÍNEAS DEBEN IR DENTRO DE onCreate:
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (pausado) return;
                Location ubicacion = locationResult.getLastLocation();
                if (ubicacion != null) {
                    enviarCoordenada(
                            ubicacion.getLatitude(),
                            ubicacion.getLongitude());
                }
            }
        };

        btnCaptura.setOnClickListener(v -> {
            if (capturando) {
                detenerCaptura();
            } else {
                validarYComenzar();
            }
        });

        btnPausa.setOnClickListener(v -> {
            if (!capturando) return;
            if (pausado) {
                reanudarCaptura();
            } else {
                pausarCaptura();
            }
        });

        // Evita salir con el botón Atrás mientras se está capturando
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (capturando) {
                    Toast.makeText(TrayectoActivity.this,
                            "Detén la captura antes de salir", Toast.LENGTH_SHORT).show();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
    // <-- Aquí debe cerrar onCreate()

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();

        if (trayecto.isEmpty()) {
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            notificacionesLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
            );

        } else {
            validarPermisoUbicacion();
        }
    }

    private void validarPermisoUbicacion() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            iniciarCaptura();

        } else {
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    //el metodo iniciarCaptura
    @SuppressLint("MissingPermission")
    private void iniciarCaptura() {

        Intent servicio = new Intent(this, CapturaService.class);

        servicio.putExtra("usuario", username);
        servicio.putExtra("trayecto", trayecto);

        ContextCompat.startForegroundService(this, servicio);

        capturando = true;
        pausado = false;
        tiempoPausado = 0;
        puntosEnviados = 0;

        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener Captura");
        btnPausa.setEnabled(true);
        btnPausa.setText("Pausar Captura");

        cronometro.setBase(SystemClock.elapsedRealtime());
        cronometro.start();

        tvEstado.setText("Capturando... esperando la primera coordenada");
    }

    private void pausarCaptura() {

        Intent servicio = new Intent(this, CapturaService.class);
        servicio.setAction("PAUSAR");
        startService(servicio);

        tiempoPausado = SystemClock.elapsedRealtime() - cronometro.getBase();
        cronometro.stop();

        pausado = true;
        btnPausa.setText("Reanudar Captura");
        tvEstado.setText("Captura pausada");
    }

    @SuppressLint("MissingPermission")
    private void reanudarCaptura() {

        Intent servicio = new Intent(this, CapturaService.class);
        servicio.setAction("REANUDAR");
        startService(servicio);

        cronometro.setBase(SystemClock.elapsedRealtime() - tiempoPausado);
        cronometro.start();

        pausado = false;
        btnPausa.setText("Pausar Captura");
        tvEstado.setText("Capturando...");
    }

    //El metodo de detenerCaptura
    private void detenerCaptura() {

        Intent servicio = new Intent(this, CapturaService.class);
        stopService(servicio);

        cronometro.stop();

        capturando = false;
        pausado = false;
        tiempoPausado = 0;

        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar Captura");

        btnPausa.setEnabled(false);
        btnPausa.setText("Pausar Captura");

        tvEstado.setText("Captura detenida.");

    }

    private void enviarCoordenada(double latitud, double longitud) {
        tvUltimaCoordenada.setText(String.format(Locale.US, "Última: %.7f, %.7f",
                latitud, longitud));

        WebApiAdapter.getApiService()
                .guardarCoordenada(username, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CoordenadaResponse> call,
                                           @NonNull Response<CoordenadaResponse> response) {
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            if (!pausado) {
                                tvEstado.setText("Capturando... puntos enviados: " + puntosEnviados);
                            }
                        } else {
                            tvEstado.setText("El servidor respondió con error (" + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<CoordenadaResponse> call, @NonNull Throwable t) {
                        tvEstado.setText("Sin conexión, se reintentará con la siguiente coordenada");
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (cronometro != null) {
            cronometro.stop();
        }
    }
}