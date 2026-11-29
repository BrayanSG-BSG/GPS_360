package mx.edu.uth.GPS_360;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.GPS_360.dto.Coordenada;
import mx.edu.uth.GPS_360.dto.DetalleTrayectoResponse;
import mx.edu.uth.GPS_360.dto.EliminarResponse;
import mx.edu.uth.GPS_360.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaTrayectoActivity extends AppCompatActivity {

    private MapView mapa;
    private TextView tvResumen;
    private TextView tvDistancia;
    private TextView tvDuracion;
    private TextView tvPuntos;
    private Button btnEliminar;
    private ExtendedFloatingActionButton btnCentrarRuta;
    private String usuario;
    private String trayecto;
    private final List<GeoPoint> puntosRuta = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        org.osmdroid.config.IConfigurationProvider config = Configuration.getInstance();
        config.setUserAgentValue("MiAppRutaPro/1.0 (Android OS)");
        // 2. FORZAR RUTA DE CACHÉ INTERNA LIMPIA
        config.setOsmdroidBasePath(getCacheDir());
        config.setOsmdroidTileCache(getCacheDir());

        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_mapa_trayecto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usuario = getIntent().getStringExtra("usuario");
        trayecto = getIntent().getStringExtra("trayecto");

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(trayecto);
        tvResumen = findViewById(R.id.tvResumen);
        tvDistancia = findViewById(R.id.tvDistancia);
        tvDuracion = findViewById(R.id.tvDuracion);
        tvPuntos = findViewById(R.id.tvPuntos);

        btnEliminar = findViewById(R.id.btnEliminar);
        btnEliminar.setOnClickListener(v -> eliminarTrayecto());

        btnCentrarRuta = findViewById(R.id.btnCentrarRuta);
        btnCentrarRuta.setEnabled(false);
        btnCentrarRuta.setOnClickListener(v -> centrarRuta());

        mapa = findViewById(R.id.mapa);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(16.0);

        // Centro inicial (se ajustará dinámicamente al cargar los datos)
        GeoPoint puntoInicial = new GeoPoint(20.6677, -103.3490);
        mapa.getController().setCenter(puntoInicial);

        mapa.invalidate();
        cargarCoordenadas();
    }

    private void centrarRuta() {
        if (puntosRuta.isEmpty()) return;
        mapa.post(() -> {
            BoundingBox box = BoundingBox.fromGeoPoints(puntosRuta);
            mapa.zoomToBoundingBox(box, true, 130);
        });
    }

    private Drawable getMarkerDrawable(int drawableResId) {
        Drawable drawable = ContextCompat.getDrawable(this, drawableResId);
        if (drawable == null) return null;
        int width = drawable.getIntrinsicWidth() > 0 ? drawable.getIntrinsicWidth() : 80;
        int height = drawable.getIntrinsicHeight() > 0 ? drawable.getIntrinsicHeight() : 80;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, width, height);
        drawable.draw(canvas);
        return new BitmapDrawable(getResources(), bitmap);
    }

    private double calcularDistanciaTotal(List<GeoPoint> puntos) {
        double distanciaTotal = 0;
        for (int i = 0; i < puntos.size() - 1; i++) {
            GeoPoint p1 = puntos.get(i);
            GeoPoint p2 = puntos.get(i + 1);
            float[] res = new float[1];
            Location.distanceBetween(p1.getLatitude(), p1.getLongitude(),
                    p2.getLatitude(), p2.getLongitude(), res);
            distanciaTotal += res[0];
        }
        return distanciaTotal;
    }

    private String formatearDistancia(double metros) {
        if (metros >= 1000) {
            return String.format(Locale.getDefault(), "%.2f km", metros / 1000.0);
        } else {
            return String.format(Locale.getDefault(), "%.0f m", metros);
        }
    }

    private Date parseFecha(String fechaStr, String[] patrones) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) return null;
        for (String patron : patrones) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(patron, Locale.getDefault());
                return sdf.parse(fechaStr);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String calcularDuracion(List<Coordenada> coords) {
        if (coords == null || coords.size() < 2) {
            return "0 min";
        }
        String inicioStr = coords.get(0).getFecha_registro();
        String finStr = coords.get(coords.size() - 1).getFecha_registro();

        String[] patrones = {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
                "yyyy-MM-dd HH:mm"
        };

        Date fechaInicio = parseFecha(inicioStr, patrones);
        Date fechaFin = parseFecha(finStr, patrones);

        if (fechaInicio != null && fechaFin != null) {
            long diffMs = Math.abs(fechaFin.getTime() - fechaInicio.getTime());
            long segundosTotales = diffMs / 1000;
            long horas = segundosTotales / 3600;
            long minutos = (segundosTotales % 3600) / 60;
            long segundos = segundosTotales % 60;

            if (horas > 0) {
                return String.format(Locale.getDefault(), "%dh %dmin", horas, minutos);
            } else if (minutos > 0) {
                return String.format(Locale.getDefault(), "%dmin %ds", minutos, segundos);
            } else {
                return String.format(Locale.getDefault(), "%ds", segundos);
            }
        }

        // Estimación si no se tienen fechas válidas (intervalo típico de 10s por punto)
        long segundosAprox = (long) (coords.size() - 1) * 10;
        long m = segundosAprox / 60;
        long s = segundosAprox % 60;
        return m > 0 ? String.format(Locale.getDefault(), "%dmin %ds", m, s) : String.format(Locale.getDefault(), "%ds", s);
    }

    private void dibujarTrayecto(List<Coordenada> coordenadas) {
        if (coordenadas == null || coordenadas.isEmpty()) return;

        puntosRuta.clear();
        for (Coordenada c : coordenadas) {
            puntosRuta.add(new GeoPoint(c.getLatitud(), c.getLongitud()));
        }

        // Cálculo de métricas
        double distanciaMetros = calcularDistanciaTotal(puntosRuta);
        String distanciaStr = formatearDistancia(distanciaMetros);
        String duracionStr = calcularDuracion(coordenadas);

        tvDistancia.setText(distanciaStr);
        tvDuracion.setText(duracionStr);
        tvPuntos.setText(String.format(Locale.getDefault(), "%d pts", coordenadas.size()));
        tvResumen.setText("Trayecto cargado exitosamente");

        // Limpiar overlays previos
        mapa.getOverlays().clear();

        // 1. Línea de contorno (borde / contraste)
        Polyline lineaSombra = new Polyline(mapa);
        lineaSombra.setPoints(puntosRuta);
        lineaSombra.getOutlinePaint().setColor(Color.parseColor("#0D47A1")); // Azul profundo
        lineaSombra.getOutlinePaint().setStrokeWidth(16f);
        lineaSombra.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        lineaSombra.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);
        mapa.getOverlays().add(lineaSombra);

        // 2. Línea principal de la ruta
        Polyline lineaPrincipal = new Polyline(mapa);
        lineaPrincipal.setPoints(puntosRuta);
        lineaPrincipal.getOutlinePaint().setColor(Color.parseColor("#1E88E5")); // Azul vibrante
        lineaPrincipal.getOutlinePaint().setStrokeWidth(10f);
        lineaPrincipal.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        lineaPrincipal.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);
        mapa.getOverlays().add(lineaPrincipal);

        // Marcador personalizado de Inicio
        GeoPoint primerPunto = puntosRuta.get(0);
        Marker startMarker = new Marker(mapa);
        startMarker.setPosition(primerPunto);
        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        startMarker.setTitle("Punto de Inicio");
        String fechaInicio = coordenadas.get(0).getFecha_registro();
        startMarker.setSnippet(fechaInicio != null ? "Inicio: " + fechaInicio : "Punto de partida");
        Drawable iconStart = getMarkerDrawable(R.drawable.ic_marcador_inicio);
        if (iconStart != null) {
            startMarker.setIcon(iconStart);
        }
        mapa.getOverlays().add(startMarker);

        // Marcador personalizado de Fin
        if (puntosRuta.size() > 1) {
            GeoPoint ultimoPunto = puntosRuta.get(puntosRuta.size() - 1);
            Marker endMarker = new Marker(mapa);
            endMarker.setPosition(ultimoPunto);
            endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            endMarker.setTitle("Punto Final");
            endMarker.setSnippet("Distancia: " + distanciaStr + " | Duración: " + duracionStr);
            Drawable iconEnd = getMarkerDrawable(R.drawable.ic_marcador_fin);
            if (iconEnd != null) {
                endMarker.setIcon(iconEnd);
            }
            mapa.getOverlays().add(endMarker);
        }

        btnCentrarRuta.setEnabled(true);
        centrarRuta();
        mapa.invalidate();
    }

    private void cargarCoordenadas() {
        tvResumen.setText("Cargando coordenadas...");
        WebApiAdapter.getApiService().getCoordenadas(usuario, trayecto)
                .enqueue(new Callback<DetalleTrayectoResponse>() {
                    @Override
                    public void onResponse(Call<DetalleTrayectoResponse> call,
                                           Response<DetalleTrayectoResponse> response) {
                        DetalleTrayectoResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isEncontrado() && body.getCoordenadas() != null) {
                            dibujarTrayecto(body.getCoordenadas());
                        } else {
                            tvResumen.setText("No se encontraron coordenadas para este trayecto");
                        }
                    }

                    @Override
                    public void onFailure(Call<DetalleTrayectoResponse> call, Throwable t) {
                        tvResumen.setText("Error al cargar: " + t.getMessage());
                    }
                });
    }

    private void eliminarTrayecto() {
        btnEliminar.setEnabled(false);
        WebApiAdapter.getApiService().eliminarTrayecto(usuario, trayecto)
                .enqueue(new Callback<EliminarResponse>() {
                    @Override
                    public void onResponse(Call<EliminarResponse> call,
                                           Response<EliminarResponse> response) {
                        btnEliminar.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null) {
                            EliminarResponse body = response.body();
                            if (body.isEliminado()) {
                                Toast.makeText(MapaTrayectoActivity.this, "Trayecto eliminado", Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                String msg = body.getMensaje() != null ? body.getMensaje() : "Error al eliminar";
                                Toast.makeText(MapaTrayectoActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            String mensajeError = "El trayecto no existe";
                            try {
                                if (response.errorBody() != null) {
                                    String errorJson = response.errorBody().string();
                                    JSONObject json = new JSONObject(errorJson);
                                    if (json.has("mensaje")) {
                                        mensajeError = json.getString("mensaje");
                                    }
                                }
                            } catch (Exception e) {
                                mensajeError = "Error en el servidor: " + response.code();
                            }
                            Toast.makeText(MapaTrayectoActivity.this, mensajeError, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<EliminarResponse> call, Throwable t) {
                        btnEliminar.setEnabled(true);
                        Toast.makeText(MapaTrayectoActivity.this, "Sin conexión con el servidor", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapa.onPause();
    }
}
