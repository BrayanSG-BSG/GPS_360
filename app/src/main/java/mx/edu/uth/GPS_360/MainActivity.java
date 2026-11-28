package mx.edu.uth.GPS_360;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import mx.edu.uth.GPS_360.dto.AccesoResponse;
import mx.edu.uth.GPS_360.ws.WebApiAdapter;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements Callback<AccesoResponse> {

    private EditText variableCampoUsername;
    private EditText variableCampoPassword;

    //private EditText valorUser;

    //private EditText valorUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        variableCampoUsername=findViewById(R.id.campoUser);
        variableCampoPassword=findViewById(R.id.campoPassword);
    }


    public void Ingresar(View v){

        String usuario = variableCampoUsername.getText().toString();
        String pass= variableCampoPassword.getText().toString();

        Call<AccesoResponse> call= WebApiAdapter.getApiService().validaAcceso(usuario,pass);
        call.enqueue(this);
    }

    @Override
    public void onResponse(Call<AccesoResponse> call, Response<AccesoResponse> response) {
        if(response.isSuccessful() && response.body() != null){
            AccesoResponse dto = response.body();
            if(dto.isAcceso()){
                Intent i = new Intent(this, MenuPrincipalActivity.class);
                i.putExtra("usuario", variableCampoUsername.getText().toString());
                i.putExtra("username", variableCampoUsername.getText().toString());
                i.putExtra("password", variableCampoPassword.getText().toString());
                i.putExtra("nombre", dto.getNombre());
                i.putExtra("apellidoPaterno", dto.getApellidoPaterno());
                i.putExtra("apellidoMaterno", dto.getApellidoMaterno());
                i.putExtra("correo", dto.getCorreoElectronico());
                i.putExtra("idPerfil", dto.getIdPerfil());
                startActivity(i);
                finish();
            }else{
                // datos incorrectos
                String mensaje = dto.getMensaje() != null ? dto.getMensaje() : "Datos de acceso incorrectos";
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Error en el servidor: " + response.code(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onFailure(Call<AccesoResponse> call, Throwable t) {
        Toast.makeText(this, "Error en: " + t.getMessage(), Toast.LENGTH_SHORT).show();
        System.out.println("Error: " + t.getMessage());
    }
}