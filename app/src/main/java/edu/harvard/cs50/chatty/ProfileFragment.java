package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link ProfileFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class ProfileFragment extends Fragment {

    ImageView imageView;
    TextView username;
    TextView dateJoined;
    TextView description;
    Button button;
    FirebaseFirestore db;
    FirebaseStorage firebaseStorage;

    public interface OnChangeFragmentListener {
        void onChangeFragment(int position);
    }

    public static ProfileFragment.OnChangeFragmentListener callback;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            callback = (OnChangeFragmentListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString()
                    + " must implement OnHeadlineSelectedListener");
        }
    }

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public ProfileFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment ProfileFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static ProfileFragment newInstance(String param1, String param2) {
        ProfileFragment fragment = new ProfileFragment();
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
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        imageView = view.findViewById(R.id.my_profile_image);
        username = view.findViewById(R.id.profile_username);
        dateJoined = view.findViewById(R.id.my_profile_date_joined);
        description = view.findViewById(R.id.my_profile_description);
        button = view.findViewById(R.id.my_android_profile_edit_button);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                callback.onChangeFragment(1);
            }
        });
        username.setText(MainActivity.username + "'s Profile!");
        firebaseStorage = FirebaseStorage.getInstance();
        StorageReference storageReference = firebaseStorage.getReference();
        StorageReference profilePicReference = storageReference.child(MainActivity.username + ".jpg");
        db = FirebaseFirestore.getInstance();
        db.collection("users").whereEqualTo("username", MainActivity.username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            boolean isCustomImage = false;
                            String desc, dateJ;
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                Object object = doc.get("isCustomImage");
                                if (object != null && (Boolean) object) {
                                    isCustomImage = true;
                                }
                                desc = doc.get("description").toString();
                                dateJ = ("Date Joined: " + doc.get("dateJoined").toString());
                                description.setText(desc);
                                dateJoined.setText(dateJ);
                                break;
                            }
                            if (!isCustomImage) {
                                imageView.setImageResource(R.drawable.profile_pic);
                            } else {
                                final long GIGABYTE = 1024 * 1024 * 1000;
                                profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                    @Override
                                    public void onSuccess(byte[] bytes) {
                                        Log.d("Edit Profile", "Successfully downloaded profile pic");
                                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        imageView.setImageBitmap(bitmap);
                                    }
                                }).addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Edit Profile", "Failed to download profile pic", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                            }
                        } else {
                            Log.d("profile picture", "Error retrieving profile picture", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
        return view;
    }
}