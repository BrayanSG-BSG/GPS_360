package mx.edu.uth.GPS_360.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.GPS_360.R;
import mx.edu.uth.GPS_360.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.TrayectoViewHolder> {

    public interface OnTrayectoClickListener {
        void onTrayectoClick(Trayecto trayecto);
    }

    private final OnTrayectoClickListener listener;
    private final List<Trayecto> trayectos = new ArrayList<>();

    public TrayectoAdapter(List<Trayecto> trayectos, OnTrayectoClickListener listener) {
        this.listener = listener;
        if (trayectos != null) {
            this.trayectos.addAll(trayectos);
        }
    }

    public void actualizarLista(List<Trayecto> nuevaLista) {
        trayectos.clear();
        if (nuevaLista != null) {
            trayectos.addAll(nuevaLista);
        }
        notifyDataSetChanged();
    }

    public static class TrayectoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre;
        TextView tvDetalle;
        TextView tvBadgePuntos;

        TrayectoViewHolder(View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvDetalle = itemView.findViewById(R.id.tvDetalle);
            tvBadgePuntos = itemView.findViewById(R.id.tvBadgePuntos);
        }
    }

    @NonNull
    @Override
    public TrayectoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trayecto, parent, false);
        return new TrayectoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TrayectoViewHolder holder, int position) {
        Trayecto t = trayectos.get(position);
        holder.tvNombre.setText(t.getNombre());

        String detalle = t.getFecha_creacion() != null && !t.getFecha_creacion().isEmpty()
                ? "Creado: " + t.getFecha_creacion()
                : "Trayecto registrado";
        holder.tvDetalle.setText(detalle);
        holder.tvBadgePuntos.setText(String.format(Locale.getDefault(), "%d pts", t.getPuntos()));

        holder.itemView.setOnClickListener(v -> listener.onTrayectoClick(t));
    }

    @Override
    public int getItemCount() {
        return trayectos.size();
    }
}