package edu.ifam.br.ecosemente.navegacao;

import android.app.Activity;
import android.content.Intent;
import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import edu.ifam.br.ecosemente.ListSementeActivity;
import edu.ifam.br.ecosemente.MainActivity;
import edu.ifam.br.ecosemente.NomeCientificoActivity;
import edu.ifam.br.ecosemente.R;

public final class Navegacao {

    public static final String EXTRA_DESTINO = "destino";
    public static final String DESTINO_INICIO = "inicio";
    public static final String DESTINO_CONTA = "conta";

    private Navegacao() {
    }

    public static void configurar(Activity activity, BottomNavigationView barra, int itemAtual, boolean telaPrincipalDoItem) {
        MenuItem atual = barra.getMenu().findItem(itemAtual);
        if (atual != null) {
            atual.setChecked(true);
        }
        barra.setOnItemSelectedListener(item -> {
            if (item.getItemId() != itemAtual) {
                navegar(activity, item.getItemId());
            }
            return false;
        });
        barra.setOnItemReselectedListener(item -> {
            if (!telaPrincipalDoItem) {
                navegar(activity, item.getItemId());
            }
        });
    }

    public static void navegar(Activity activity, int itemId) {
        Intent intent;
        if (itemId == R.id.homeFragment) {
            intent = new Intent(activity, MainActivity.class).putExtra(EXTRA_DESTINO, DESTINO_INICIO);
        } else if (itemId == R.id.accountFragment2) {
            intent = new Intent(activity, MainActivity.class).putExtra(EXTRA_DESTINO, DESTINO_CONTA);
        } else if (itemId == R.id.menuMatrizes) {
            intent = new Intent(activity, ListSementeActivity.class);
        } else if (itemId == R.id.menuNomesCientificos) {
            intent = new Intent(activity, NomeCientificoActivity.class);
        } else {
            return;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }
}
