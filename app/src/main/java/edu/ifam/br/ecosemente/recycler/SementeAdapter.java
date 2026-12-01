package edu.ifam.br.ecosemente.recycler;

import android.content.Context;
import android.content.Intent;
import android.net.Uri; // IMPORTAÇÃO ADICIONADA
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView; // IMPORTAÇÃO ADICIONADA
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

import edu.ifam.br.ecosemente.DetalheSementeActivity;
import edu.ifam.br.ecosemente.R;
import edu.ifam.br.ecosemente.entity.Semente;

public class SementeAdapter extends RecyclerView.Adapter<SementeAdapter.SementeViewHolder> {
    private List<Semente> sementes;
    private Context context;

    public SementeAdapter(List<Semente> sementes, Context context) {
        this.sementes = sementes;
        this.context = context;
    }

    @NonNull
    @Override
    public SementeAdapter.SementeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Usa o NOVO layout (item_semente.xml)
        View view = LayoutInflater.from(context).inflate(R.layout.item_semente, parent, false);
        return new SementeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SementeAdapter.SementeViewHolder holder, int position) {
        Semente semente = sementes.get(position);

        holder.tvNomePopular.setText(semente.getNome());
        holder.tvTipoCultivo.setText(descricao(semente));
        if (semente.isSincronizada()) {
            holder.tvSync.setText(R.string.seed_synced);
            holder.tvSync.setTextColor(ContextCompat.getColor(context, R.color.green));
        } else if (semente.getErroSincronizacao() != null) {
            holder.tvSync.setText(context.getString(R.string.seed_sync_error, semente.getErroSincronizacao()));
            holder.tvSync.setTextColor(ContextCompat.getColor(context, R.color.bege));
        } else {
            holder.tvSync.setText(R.string.seed_pending);
            holder.tvSync.setTextColor(ContextCompat.getColor(context, R.color.bege));
        }

        try {
            if (semente.getCaminhoImagem() != null && !semente.getCaminhoImagem().isEmpty()) {
                Uri imageUri = Uri.parse(semente.getCaminhoImagem());

                // --- LINHA REMOVIDA ---
                // context.getContentResolver().takePersistableUriPermission(imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                // --- FIM DA REMOÇÃO ---

                holder.ivSemente.setImageURI(imageUri);
            } else {
                holder.ivSemente.setImageResource(R.drawable.design_sem_nome_removebg_preview);
            }
        } catch (SecurityException e) {
            Log.e("SementeAdapter", "Permission error loading image URI: " + semente.getCaminhoImagem(), e);
            holder.ivSemente.setImageResource(R.drawable.design_sem_nome_removebg_preview);
        } catch (Exception e) {
            Log.e("SementeAdapter", "Error loading image URI: " + semente.getCaminhoImagem(), e);
            holder.ivSemente.setImageResource(R.drawable.design_sem_nome_removebg_preview);
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetalheSementeActivity.class);
            intent.putExtra("id", semente.getId());
            context.startActivity(intent);
        });
    }

    private String descricao(Semente semente) {
        StringBuilder sb = new StringBuilder();
        if (semente.getTipoCultivo() != null && !semente.getTipoCultivo().isEmpty()) {
            sb.append(context.getString(R.string.seed_cultivation, semente.getTipoCultivo().toLowerCase(Locale.ROOT)));
        }
        if (semente.getTamanhoPorte() != null && !semente.getTamanhoPorte().isEmpty()) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(context.getString(R.string.seed_size, semente.getTamanhoPorte().toLowerCase(Locale.ROOT)));
        }
        return sb.toString();
    }

    @Override
    public int getItemCount() {
        return sementes.size();
    }

    /**
     * MUDANÇA: ViewHolder atualizado para os novos IDs
     */
    public static class SementeViewHolder extends RecyclerView.ViewHolder {
        ImageView ivSemente;
        TextView tvNomePopular;
        TextView tvTipoCultivo;
        TextView tvSync;

        public SementeViewHolder(@NonNull View itemView) {
            super(itemView);
            // Encontra os componentes do NOVO item_semente.xml
            ivSemente = itemView.findViewById(R.id.ivItemSemente);
            tvNomePopular = itemView.findViewById(R.id.tvItemNomePopular);
            tvTipoCultivo = itemView.findViewById(R.id.tvItemTipoCultivo);
            tvSync = itemView.findViewById(R.id.tvItemSync);
        }
    }

    /**
     * MUDANÇA: Método adicionado para a barra de pesquisa
     */
    public void filtrarLista(List<Semente> listaFiltrada) {
        this.sementes = listaFiltrada;
        notifyDataSetChanged();
    }
}