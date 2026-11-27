package edu.ifam.br.ecosemente.bottomNavigation;

import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import edu.ifam.br.ecosemente.ListCompradorActivity;
import edu.ifam.br.ecosemente.ListSementeActivity;
import edu.ifam.br.ecosemente.ListVendaActivity;
import edu.ifam.br.ecosemente.NomeCientificoActivity;
import edu.ifam.br.ecosemente.R;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link HomeFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class HomeFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;
    private Button btn_seed;

    public HomeFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment HomeFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static HomeFragment newInstance(String param1, String param2) {
        HomeFragment fragment = new HomeFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }



    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Encontre a View que será clicada
        View button = view.findViewById(R.id.btnSemente);
        View buttonVenda = view.findViewById(R.id.btnNomesCientificos);
        button.setOnClickListener(v -> gotToSemente());
        buttonVenda.setOnClickListener(v -> goToNomesCientificos());
        view.findViewById(R.id.btnMinhaConta).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.accountFragment2));



        return view;

    }

    public void gotToSemente() {
        Intent intent = new Intent(requireActivity(), ListSementeActivity.class);
        startActivity(intent);
    }

    public void goToComprador() {
        Intent intent = new Intent(requireActivity(), ListCompradorActivity.class);
        startActivity(intent);
    }

    public void goToNomesCientificos() {
        Intent intent = new Intent(requireActivity(), NomeCientificoActivity.class);
        startActivity(intent);
    }
}