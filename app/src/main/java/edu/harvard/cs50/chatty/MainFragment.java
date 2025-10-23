package edu.harvard.cs50.chatty;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link MainFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class MainFragment extends Fragment {

    EditText username;
    Button search;

    public interface OnSearchListener {
        void OnMainSearch(ArrayList<String> results, boolean[] image);
    }

    OnSearchListener toSearch;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            toSearch = (MainFragment.OnSearchListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString()
                    + " must implement OnHeadlineSelectedListener");
        }
    }

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";

    // TODO: Rename and change types of parameters
    private String mParam1;

    public MainFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @return A new instance of fragment MainFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static MainFragment newInstance(String param1) {
        MainFragment fragment = new MainFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_main, container, false);
        username = view.findViewById(R.id.home_search_edit_text);
        search = view.findViewById(R.id.home_search_button);
        search.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSearch(username.getText().toString());
            }
        });
        return view;
    }

    private void onSearch(String username) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users")
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            ArrayList<String> users = new ArrayList<>();
                            ArrayList<Boolean> image = new ArrayList<>();
                            for (DocumentSnapshot doc : task.getResult()) {
                                String current = doc.getString("username");
                                if (current == null) {
                                    continue;
                                }
                                for (int i = 0; (i + username.length()) <= current.length(); i++) {
                                    String sub = current.substring(i, i + username.length());
                                    if (!(sub.equalsIgnoreCase(username))) {
                                        continue;
                                    }
                                    users.add(current);
                                    image.add(doc.getBoolean("isCustomImage"));
                                    break;
                                }
                            }
                            boolean[] arr = new boolean[image.size()];
                            int i = 0;
                            for (Boolean bool : image) {
                                arr[i++] = bool;
                            }
                            toSearch.OnMainSearch(users, arr);
                        } else {
                            Log.d("User Search", "Error retrieving user documents", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }
}