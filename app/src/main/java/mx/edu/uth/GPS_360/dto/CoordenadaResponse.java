package mx.edu.uth.GPS_360.dto;

import com.google.gson.annotations.SerializedName;

public class CoordenadaResponse {

    private boolean guardado;
    private String mensaje;

    @SerializedName("trayecto_id")
    private String trayectoId;

    public boolean isGuardado() {
        return guardado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getTrayectoId() {
        return trayectoId;
    }
}
