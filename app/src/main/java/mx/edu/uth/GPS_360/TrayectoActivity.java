package mx.edu.uth.GPS_360;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class TrayectoActivity extends AppCompatActivity {

    private EditText etTrayecto;
    private Button btnCaptura;
    private Chronometer cronometro;
    private TextView tvEstado;

    private boolean capturando = false;
    private String username;
    private String trayecto;

    private final ActivityResultLauncher<String> notificacionesLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    concedido -> {
                        if (!concedido) {
                            Toast.makeText(
                                    this,
                                    "Sin permiso, la captura funciona pero no verás la notificación",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                        validarPermisoUbicacion();
                    }
            );

    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> {
                        Boolean permisoFino = resultado.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        Boolean permisoAproximado = resultado.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                        if (Boolean.TRUE.equals(permisoFino) || Boolean.TRUE.equals(permisoAproximado)) {
                            iniciarCaptura();
                        } else {
                            Toast.makeText(
                                    this,
                                    "Se necesita el permiso de ubicación",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trayecto);

        View mainView = findViewById(R.id.main);
        int padLeft = mainView.getPaddingLeft();
        int padTop = mainView.getPaddingTop();
        int padRight = mainView.getPaddingRight();
        int padBottom = mainView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    padLeft + systemBars.left,
                    padTop + systemBars.top,
                    padRight + systemBars.right,
                    padBottom + systemBars.bottom
            );
            return insets;
        });

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        cronometro = findViewById(R.id.cronometro);
        tvEstado = findViewById(R.id.tvEstado);

        cronometro.setBase(SystemClock.elapsedRealtime());

        username = getIntent().getStringExtra("usuario");
        if (username == null || username.trim().isEmpty()) {
            username = "invitado";
        }

        btnCaptura.setOnClickListener(v -> {
            if (capturando) {
                detenerCaptura();
            } else {
                validarYComenzar();
            }
        });

        // Evita salir con el botón Atrás mientras se está capturando
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (capturando) {
                    Toast.makeText(
                            TrayectoActivity.this,
                            "Detén la captura antes de salir",
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();

        if (trayecto.isEmpty()) {
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            validarPermisoUbicacion();
        }
    }

    private void validarPermisoUbicacion() {
        boolean permisoFino = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean permisoAproximado = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (permisoFino || permisoAproximado) {
            iniciarCaptura();
        } else {
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void iniciarCaptura() {
        Intent servicio = new Intent(this, CapturaService.class);
        servicio.putExtra("usuario", username);
        servicio.putExtra("trayecto", trayecto);

        ContextCompat.startForegroundService(this, servicio);

        capturando = true;
        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener Captura");

        cronometro.setBase(SystemClock.elapsedRealtime());
        cronometro.start();

        tvEstado.setText("Capturando en segundo plano...");
        Toast.makeText(this, "Captura iniciada", Toast.LENGTH_SHORT).show();
    }

    private void detenerCaptura() {
        stopService(new Intent(this, CapturaService.class));

        cronometro.stop();

        capturando = false;
        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar Captura");
        tvEstado.setText("¡Captura Detenida!");
        Toast.makeText(this, "Captura detenida", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (cronometro != null) {
            cronometro.stop();
        }
        super.onDestroy();
    }
}
