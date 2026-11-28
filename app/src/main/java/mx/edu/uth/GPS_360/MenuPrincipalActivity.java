package mx.edu.uth.GPS_360;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuPrincipalActivity extends AppCompatActivity {

    private ListView listaTrayectos;
    private  String modulos[];

    private String password;
    private String username;
    private String nombre;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu_principal);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        Intent intentDestino = getIntent();
        if (intentDestino.getExtras() != null) {
            username = intentDestino.getStringExtra("username");
            password = intentDestino.getStringExtra("password");
            nombre = intentDestino.getStringExtra("nombre");

        }

        listaTrayectos = findViewById(R.id.listaTrayectos);
        modulos = new String[]{"Capturar Trayecto", "Lista de Trayectos"};

        ArrayAdapter adapter = new ArrayAdapter(this, android.R.layout.simple_list_item_1, modulos);
        listaTrayectos.setAdapter(adapter);

        listaTrayectos.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long l) {
                Toast.makeText(MenuPrincipalActivity.this,"Indice"+i,Toast.LENGTH_SHORT).show();
                Intent nuevaActividad=null;
                switch (i){
                    case 0:
                        nuevaActividad = new Intent(MenuPrincipalActivity.this, TrayectoActivity.class);
                        nuevaActividad.putExtra("usuario", username);
                        break;
                    case 1:
                        nuevaActividad = new Intent(MenuPrincipalActivity.this, ListaTrayectosActivity.class);
                        nuevaActividad.putExtra("usuario", username);
                        break;
                }
                if (nuevaActividad != null) {
                    startActivity(nuevaActividad);
                }

            }
        });
        if (username != null && password != null) {
            Toast.makeText(this, "Sesión iniciada: " + username, Toast.LENGTH_LONG).show();
        }

    }
}