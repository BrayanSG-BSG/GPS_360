package mx.edu.uth.GPS_360.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import mx.edu.uth.GPS_360.R;
import mx.edu.uth.GPS_360.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.TrayectoViewHolder> {

    public interface OnTrayectoClickListener {
        void onTrayectoClick(Trayecto trayecto);
    }

    private final OnTrayectoClickListener listener;
    private final List<Trayecto> trayectos;

    public TrayectoAdapter(List<Trayecto> trayectos, OnTrayectoClickListener listener) {
        this.listener = listener;
        this.trayectos = trayectos != null ? trayectos : new ArrayList<>();
    }

    public static class TrayectoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre;
        TextView tvDetalle;

        TrayectoViewHolder(View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvDetalle = itemView.findViewById(R.id.tvDetalle);
        }

    }
    @NonNull
    @Override
    public TrayectoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trayecto, parent, false);
        return new TrayectoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TrayectoViewHolder holder, int position) {
        Trayecto t = trayectos.get(position);
        holder.tvNombre.setText(t.getNombre());
        String detalle = t.getPuntos() + " puntos";
        if (t.getFecha_creacion() != null) {
            detalle += " - " + t.getFecha_creacion();
        }
        holder.tvDetalle.setText(detalle);
        holder.itemView.setOnClickListener(v -> listener.onTrayectoClick(t));
    }
    @Override
    public int getItemCount() {
        return trayectos.size();
    }

}