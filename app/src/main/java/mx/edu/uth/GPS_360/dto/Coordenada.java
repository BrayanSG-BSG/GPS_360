package mx.edu.uth.GPS_360.dto;

import com.google.gson.annotations.SerializedName;

public class Coordenada {
    private double latitud;
    private double longitud;

    @SerializedName(value = "registrado_en", alternate = {"fecha_registro"})
    private String fecha_registro;

    public Coordenada() {
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }

    public String getFecha_registro() {
        return fecha_registro;
    }

    public void setFecha_registro(String fecha_registro) {
        this.fecha_registro = fecha_registro;
    }
}
