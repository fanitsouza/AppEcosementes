package edu.ifam.br.ecosemente;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.navegacao.Navegacao;
import edu.ifam.br.ecosemente.sync.SincronizadorMatrizes;

public class MainActivity extends AppCompatActivity {

    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessaoApp.estaLogado(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        navController = host.getNavController();
        configurarBarra(findViewById(R.id.bnvNavegacao));
        irPara(getIntent());
    }

    private void configurarBarra(BottomNavigationView barra) {
        barra.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.homeFragment || id == R.id.accountFragment2) {
                abrirDestino(id);
                return true;
            }
            Navegacao.navegar(this, id);
            return false;
        });
        barra.setOnItemReselectedListener(item -> { });
        navController.addOnDestinationChangedListener((controller, destino, argumentos) -> {
            MenuItem item = barra.getMenu().findItem(destino.getId());
            if (item != null) {
                item.setChecked(true);
            }
        });
    }

    private void abrirDestino(int destinoId) {
        if (navController.getCurrentDestination() != null && navController.getCurrentDestination().getId() == destinoId) {
            return;
        }
        if (destinoId == R.id.homeFragment) {
            navController.popBackStack(R.id.homeFragment, false);
            return;
        }
        NavOptions opcoes = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.homeFragment, false)
                .build();
        navController.navigate(destinoId, null, opcoes);
    }

    private void irPara(Intent intent) {
        if (intent == null || navController == null) {
            return;
        }
        String destino = intent.getStringExtra(Navegacao.EXTRA_DESTINO);
        if (Navegacao.DESTINO_CONTA.equals(destino)) {
            abrirDestino(R.id.accountFragment2);
        } else if (Navegacao.DESTINO_INICIO.equals(destino)) {
            abrirDestino(R.id.homeFragment);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        irPara(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (SessaoApp.estaLogado(this) && SincronizadorMatrizes.temInternet(this)) {
            SincronizadorMatrizes.sincronizar(this, null);
        }
    }
}
