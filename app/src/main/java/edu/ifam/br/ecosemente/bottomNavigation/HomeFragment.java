package edu.ifam.br.ecosemente.bottomNavigation;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import edu.ifam.br.ecosemente.ListSementeActivity;
import edu.ifam.br.ecosemente.NomeCientificoActivity;
import edu.ifam.br.ecosemente.R;
import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.repository.SementeDAO;

public class HomeFragment extends Fragment {

    private TextView tvSync;

    public HomeFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        tvSync = view.findViewById(R.id.tvHomeSync);
        view.findViewById(R.id.btnSemente).setOnClickListener(v ->
                startActivity(new Intent(requireActivity(), ListSementeActivity.class)));
        view.findViewById(R.id.btnNomesCientificos).setOnClickListener(v ->
                startActivity(new Intent(requireActivity(), NomeCientificoActivity.class)));
        view.findViewById(R.id.btnMinhaConta).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.accountFragment2));
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (SessaoApp.precisaEntrarDeNovo(requireContext())) {
            tvSync.setText(R.string.sync_aviso_entrar_de_novo);
            return;
        }
        SementeDAO dao = new SementeDAO(requireContext());
        long pendentes;
        try {
            pendentes = dao.contarPendentes(SessaoApp.email(requireContext()));
        } finally {
            dao.close();
        }
        tvSync.setText(pendentes == 0
                ? getString(R.string.sync_tudo_em_dia)
                : getResources().getQuantityString(R.plurals.sync_pendentes, (int) pendentes, (int) pendentes));
    }
}
