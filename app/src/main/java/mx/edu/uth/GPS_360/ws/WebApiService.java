package mx.edu.uth.GPS_360.ws;

import mx.edu.uth.GPS_360.dto.AccesoResponse;
import mx.edu.uth.GPS_360.dto.CoordenadaResponse;
import mx.edu.uth.GPS_360.dto.DetalleTrayectoResponse;
import mx.edu.uth.GPS_360.dto.EliminarResponse;
import mx.edu.uth.GPS_360.dto.TrayectoResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;


public interface WebApiService {
    @POST("guardar_coordenada.php")
    Call<CoordenadaResponse> guardarCoordenada(
            @Query("usuario") String usuario,
            @Query("trayecto") String trayecto,
            @Query("latitud") double latitud,
            @Query("longitud") double longitud
    );

    @GET("acceso.php")
    Call<AccesoResponse> validaAcceso(
            @Query("user") String username,
            @Query("pass") String password
    );

    @GET("listar_trayectos.php")
    Call<TrayectoResponse> listarTrayectos(
            @Query("usuario") String username

    );

    @GET("obtener_coordenadas.php")
    Call<DetalleTrayectoResponse> getCoordenadas(
            @Query("usuario") String username,
            @Query("trayecto") String trayecto
    );

    @GET("eliminar_trayecto.php")
    Call<EliminarResponse> eliminarTrayecto(
            @Query("usuario") String usuario,
            @Query("trayecto") String trayecto
    );
}
