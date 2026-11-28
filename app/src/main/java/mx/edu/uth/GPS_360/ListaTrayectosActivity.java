package mx.edu.uth.GPS_360;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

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
    private String usuario;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_trayectos);

        rvTrayectos = findViewById(R.id.rvTrayectos);
        progress = findViewById(R.id.progress);
        tvMensaje = findViewById(R.id.tvMensaje);

        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        rvTrayectos.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        usuario = getIntent().getStringExtra("usuario");
        if (usuario == null) usuario = "invitado";

        cargarTrayectos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarTrayectos();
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
                                List<Trayecto> listaActivos = new ArrayList<>();
                                for (Trayecto t : lista) {
                                    if (t.getActivo() == 1) {
                                        listaActivos.add(t);
                                    }
                                }

                                if (!listaActivos.isEmpty()) {
                                    rvTrayectos.setAdapter(new TrayectoAdapter(listaActivos,
                                            trayecto -> abrirTrayecto(trayecto)));
                                } else {
                                    mostrarMensaje("No se encontraron trayectos activos.");
                                }
                            } else {
                                mostrarMensaje("No se encontraron trayectos.");
                            }
                        } else {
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