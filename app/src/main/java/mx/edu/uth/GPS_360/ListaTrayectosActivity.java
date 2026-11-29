package mx.edu.uth.GPS_360;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.GPS_360.adapters.TrayectoAdapter;
import mx.edu.uth.GPS_360.dto.Trayecto;
import mx.edu.uth.GPS_360.dto.TrayectoResponse;
import mx.edu.uth.GPS_360.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListaTrayectosActivity extends AppCompatActivity {

    private RecyclerView rvTrayectos;
    private ProgressBar progress;
    private TextView tvMensaje;
    private TextInputEditText etBuscarTrayecto;
    private TrayectoAdapter adapter;
    private String usuario;

    private final List<Trayecto> todosLosTrayectosActivos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_trayectos);

        rvTrayectos = findViewById(R.id.rvTrayectos);
        progress = findViewById(R.id.progress);
        tvMensaje = findViewById(R.id.tvMensaje);
        etBuscarTrayecto = findViewById(R.id.etBuscarTrayecto);

        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TrayectoAdapter(new ArrayList<>(), this::abrirTrayecto);
        rvTrayectos.setAdapter(adapter);

        usuario = getIntent().getStringExtra("usuario");
        if (usuario == null) usuario = "invitado";

        configurarBuscador();
        cargarTrayectos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarTrayectos();
    }

    private void configurarBuscador() {
        etBuscarTrayecto.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarTrayectos(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filtrarTrayectos(String consulta) {
        if (todosLosTrayectosActivos.isEmpty()) {
            return;
        }

        String filtro = consulta.trim().toLowerCase(Locale.getDefault());
        if (filtro.isEmpty()) {
            tvMensaje.setVisibility(View.GONE);
            adapter.actualizarLista(todosLosTrayectosActivos);
            return;
        }

        List<Trayecto> filtrados = new ArrayList<>();
        for (Trayecto t : todosLosTrayectosActivos) {
            if (t.getNombre() != null && t.getNombre().toLowerCase(Locale.getDefault()).contains(filtro)) {
                filtrados.add(t);
            }
        }

        adapter.actualizarLista(filtrados);
        if (filtrados.isEmpty()) {
            mostrarMensaje("No se encontraron trayectos con \"" + consulta.trim() + "\"");
        } else {
            tvMensaje.setVisibility(View.GONE);
        }
    }

    private void cargarTrayectos() {
        progress.setVisibility(View.VISIBLE);
        tvMensaje.setVisibility(View.GONE);

        WebApiAdapter.getApiService()
                .listarTrayectos(usuario)
                .enqueue(new Callback<TrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<TrayectoResponse> call,
                                           @NonNull Response<TrayectoResponse> response) {
                        progress.setVisibility(View.GONE);
                        TrayectoResponse body = response.body();

                        if (response.isSuccessful() && body != null && body.isEncontrado()) {
                            List<Trayecto> lista = body.getTrayectos();
                            if (lista != null && !lista.isEmpty()) {
                                todosLosTrayectosActivos.clear();
                                for (Trayecto t : lista) {
                                    if (t.getActivo() == 1) {
                                        todosLosTrayectosActivos.add(t);
                                    }
                                }

                                if (!todosLosTrayectosActivos.isEmpty()) {
                                    String textoActual = etBuscarTrayecto.getText() != null
                                            ? etBuscarTrayecto.getText().toString()
                                            : "";
                                    filtrarTrayectos(textoActual);
                                } else {
                                    adapter.actualizarLista(new ArrayList<>());
                                    mostrarMensaje("No se encontraron trayectos activos.");
                                }
                            } else {
                                adapter.actualizarLista(new ArrayList<>());
                                mostrarMensaje("No se encontraron trayectos.");
                            }
                        } else {
                            adapter.actualizarLista(new ArrayList<>());
                            mostrarMensaje("Aún no tienes trayectos registrados");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<TrayectoResponse> call, @NonNull Throwable t) {
                        progress.setVisibility(View.GONE);
                        mostrarMensaje("Error: " + t.getMessage());
                    }
                });
    }

    private void mostrarMensaje(String texto) {
        tvMensaje.setText(texto);
        tvMensaje.setVisibility(View.VISIBLE);
    }

    private void abrirTrayecto(Trayecto trayecto) {
        Toast.makeText(this, "Elegiste: " + trayecto.getNombre(), Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MapaTrayectoActivity.class);
        intent.putExtra("usuario", usuario);
        intent.putExtra("trayecto", trayecto.getNombre());
        startActivity(intent);
    }
}