package edu.ifam.br.ecosemente;

import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

import edu.ifam.br.ecosemente.entity.NomeCientifico;
import edu.ifam.br.ecosemente.repository.NomeCientificoDAO;

public class NomeCientificoActivity extends AppCompatActivity {

    private EditText etNome;
    private EditText etNomePopular;
    private Button btnSalvar, btnLimpar, btnDeletar;
    private ListView lvNomes;
    private ProgressBar pb;

    private NomeCientificoDAO dao;
    private List<NomeCientifico> listaNomesCientificos;
    private ArrayAdapter<NomeCientifico> adapter;

    // Guarda o item selecionado no ListView para Update/Delete
    private NomeCientifico nomeCientificoSelecionado = null;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_crud_nome_cientifico);
        edu.ifam.br.ecosemente.navegacao.Navegacao.configurar(this, (com.google.android.material.bottomnavigation.BottomNavigationView) findViewById(R.id.bnvNavegacao), R.id.menuNomesCientificos, true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Conectar componentes do layout
        etNome = findViewById(R.id.etNomeCientificoInput);
        etNomePopular = findViewById(R.id.etNomePopularInput);
        btnSalvar = findViewById(R.id.btnNomeCientificoSalvar);
        btnLimpar = findViewById(R.id.btnNomeCientificoLimpar);
        btnDeletar = findViewById(R.id.btnNomeCientificoDeletar);
        lvNomes = findViewById(R.id.lvNomesCientificos);
        pb = findViewById(R.id.pbCrudNomeCientifico);

        // 2. Inicializar DAO e lista
        dao = new NomeCientificoDAO(this);
        listaNomesCientificos = new ArrayList<>();

        // 3. Configurar o Adapter do ListView
        // Usamos o 'toString()' da classe NomeCientifico para exibir o texto
        adapter = new ArrayAdapter<>(this, R.layout.list_item_verde, listaNomesCientificos);
        lvNomes.setAdapter(adapter);

        // 4. Configurar Listeners de Clique
        configurarListeners();

        // 5. Estado inicial dos botões
        limparCampos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        dao.open(); // Abre a conexão com o banco
        carregarLista(); // Carrega a lista sempre que a tela ficar visível
    }

    @Override
    protected void onPause() {
        super.onPause();
        dao.close(); // Fecha a conexão com o banco
    }

    private void configurarListeners() {
        // --- Ação Salvar/Atualizar ---
        btnSalvar.setOnClickListener(v -> salvar());

        // --- Ação Limpar ---
        btnLimpar.setOnClickListener(v -> limparCampos());

        // --- Ação Deletar ---
        btnDeletar.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.scientific_delete_title)
                .setMessage(R.string.scientific_delete_confirm)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_delete, (d, w) -> deletar())
                .show());

        // --- Ação de clique no Item da Lista (para Update/Delete) ---
        lvNomes.setOnItemClickListener((parent, view, position, id) -> {
            // Pega o objeto clicado
            nomeCientificoSelecionado = listaNomesCientificos.get(position);

            // Preenche o campo de texto
            etNome.setText(nomeCientificoSelecionado.getNome());
            etNomePopular.setText(nomeCientificoSelecionado.getNomePopular());

            // Ajusta os botões
            btnSalvar.setText(R.string.btn_update);
            btnDeletar.setEnabled(true);
        });
    }

    private void carregarLista() {
        pb.setVisibility(View.VISIBLE);
        listaNomesCientificos.clear();
        listaNomesCientificos.addAll(dao.listarTodos());
        adapter.notifyDataSetChanged(); // Avisa o adapter que os dados mudaram
        pb.setVisibility(View.GONE);
    }

    private void salvar() {
        String nome = etNome.getText().toString().trim();
        String nomePopular = etNomePopular.getText().toString().trim();
        if (nome.isEmpty()) {
            Toast.makeText(this, R.string.scientific_error_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        pb.setVisibility(View.VISIBLE);

        if (nomeCientificoSelecionado == null) {
            // --- Lógica de INSERIR (Create) ---
            long resultado = dao.inserir(nome,nomePopular);
            if (resultado > 0) {
                Toast.makeText(this, R.string.scientific_saved, Toast.LENGTH_SHORT).show();
            } else if (resultado == -1) {
                Toast.makeText(this, R.string.scientific_error_duplicate, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.scientific_error_save, Toast.LENGTH_SHORT).show();
            }

        } else {
            // --- Lógica de ATUALIZAR (Update) ---
            nomeCientificoSelecionado.setNome(nome);
            nomeCientificoSelecionado.setNomePopular(nomePopular);
            int rowsAfetadas = dao.atualizar(nomeCientificoSelecionado);
            if (rowsAfetadas > 0) {
                Toast.makeText(this, R.string.scientific_updated, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.scientific_error_update, Toast.LENGTH_SHORT).show();
            }
        }

        pb.setVisibility(View.GONE);
        limparCampos();
        carregarLista();
    }

    private void deletar() {
        if (nomeCientificoSelecionado == null) {
            return; // Nenhuma ação se nada estiver selecionado
        }

        pb.setVisibility(View.VISIBLE);
        try {
            // --- Lógica de DELETAR (Delete) ---
            int rowsAfetadas = dao.deletar(nomeCientificoSelecionado);
            if (rowsAfetadas > 0) {
                Toast.makeText(this, R.string.scientific_deleted, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.scientific_error_delete, Toast.LENGTH_SHORT).show();
            }
        } catch (SQLiteConstraintException e) {
            // Captura a exceção se a FOREIGN KEY impedir a exclusão
            Toast.makeText(this, R.string.scientific_error_in_use, Toast.LENGTH_LONG).show();
        }

        pb.setVisibility(View.GONE);
        limparCampos();
        carregarLista();
    }

    /**
     * Reseta a tela para o estado inicial (Inserção).
     */
    private void limparCampos() {
        nomeCientificoSelecionado = null;
        etNome.setText("");
        etNomePopular.setText("");
        btnSalvar.setText(R.string.btn_save);
        btnDeletar.setEnabled(false); // Desabilita o "Deletar"
        etNome.requestFocus();
    }

}