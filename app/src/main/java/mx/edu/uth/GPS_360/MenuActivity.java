package mx.edu.uth.GPS_360;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuActivity extends AppCompatActivity {

    private String password;
    private String username;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String nombre;
    private String correoElectronico;
    private int idPerfil;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu);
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
            apellidoPaterno = intentDestino.getStringExtra("apellidoPaterno");
            apellidoMaterno = intentDestino.getStringExtra("apellidoMaterno");
            correoElectronico = intentDestino.getStringExtra("correo");
            idPerfil = intentDestino.getIntExtra("idPerfil", 0);
        }

        TextView textView = findViewById(R.id.textView);
        if (textView != null) {
            StringBuilder info = new StringBuilder();
            info.append("INFORMACIÓN DEL USUARIO\n\n");
            info.append("• Usuario: ").append(username != null ? username : "N/A").append("\n");
            info.append("• Nombre: ").append(nombre != null ? nombre : "N/A").append("\n");
            info.append("• Apellido Paterno: ").append(apellidoPaterno != null ? apellidoPaterno : "N/A").append("\n");
            info.append("• Apellido Materno: ").append(apellidoMaterno != null ? apellidoMaterno : "N/A").append("\n");
            info.append("• Correo: ").append(correoElectronico != null ? correoElectronico : "N/A").append("\n");
            info.append("• ID Perfil: ").append(idPerfil);

            textView.setText(info.toString());
        }

        if (username != null && password != null) {
            Toast.makeText(this, "Sesión iniciada: " + username, Toast.LENGTH_LONG).show();

        }

        findViewById(R.id.cardTrayectos).setOnClickListener(v ->
                startActivity(new Intent(MenuActivity.this, ListaTrayectosActivity.class)));
    }
}