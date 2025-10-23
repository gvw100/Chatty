package edu.harvard.cs50.chatty;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firestore.v1.Write;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link UserProfileFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class UserProfileFragment extends Fragment {

    ImageView imageView;
    TextView username;
    TextView dateJoined;
    TextView description;
    TextView friend;
    LinearLayout containerView;
    TextView friendExtra;
    FirebaseStorage firebaseStorage;
    FirebaseFirestore db;

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String uname;
    private int isFriend;

    public UserProfileFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment UserProfileFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static UserProfileFragment newInstance(String param1, int param2) {
        UserProfileFragment fragment = new UserProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putInt(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            uname = getArguments().getString(ARG_PARAM1);
            isFriend = getArguments().getInt(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_user_profile, container, false);
        imageView = view.findViewById(R.id.user_profile_image);
        username = view.findViewById(R.id.user_profile_username);
        dateJoined = view.findViewById(R.id.user_profile_date_joined);
        description = view.findViewById(R.id.user_profile_description);
        friend = view.findViewById(R.id.user_profile_friend);
        containerView = view.findViewById(R.id.user_profile_container_view);
        if (isFriend == 0) {
            friend.setTextColor(getActivity().getResources().getColor(R.color.design_default_color_error, null));
            friend.setText("Unfriend");
        } else if (isFriend == 1) {
            friend.setTextColor(getActivity().getResources().getColor(R.color.black, null));
            friend.setText("Send Friend Request");
        } else if (isFriend == 2) {
            friend.setTextColor(getActivity().getResources().getColor(R.color.design_default_color_error, null));
            friend.setText("Revoke Request");
        } else {
            LayoutInflater layoutInflater = getLayoutInflater();
            View view1 = layoutInflater.inflate(R.layout.user_profile_decline_request, containerView, false);
            friend.setText("Accept Request");
            friendExtra = view1.findViewById(R.id.user_profile_friend_extra);
            friendExtra.setText("Decline Request");
            friendExtra.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    removeRequest();
                    friend.setTextColor(getActivity().getResources().getColor(R.color.black, null));
                    friend.setText("Send Friend Request");
                    ((ViewGroup) friendExtra.getParent()).removeView(friendExtra);
                    isFriend = 1;
                }
            });
            containerView.addView(view1);
        }
        friend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isFriend == 0) {
                    unfriend();
                } else if (isFriend == 1) {
                    Map<String, String> friendRequest = new HashMap<>();
                    friendRequest.put("username", MainActivity.username);
                    db.collection("users")
                            .document(uname)
                            .collection("friendRequests")
                            .document(MainActivity.username)
                            .set(friendRequest)
                            .addOnCompleteListener(new OnCompleteListener<Void>() {
                                @Override
                                public void onComplete(@NonNull Task<Void> task) {
                                    if (task.isSuccessful()) {
                                        friend.setTextColor(getActivity().getResources().getColor(R.color.design_default_color_error, null));
                                        friend.setText("Revoke Request");
                                        isFriend = 2;
                                    } else {
                                        Log.d("Friend Request", "Error sending friend request", task.getException());
                                        MainActivity.errorPopup.showPopup();
                                    }
                                }
                            });
                } else if (isFriend == 2) {
                    db.collection("users")
                            .document(uname)
                            .collection("friendRequests")
                            .document(MainActivity.username)
                            .delete()
                            .addOnCompleteListener(new OnCompleteListener<Void>() {
                                @Override
                                public void onComplete(@NonNull Task<Void> task) {
                                    if (task.isSuccessful()) {
                                        friend.setTextColor(getActivity().getResources().getColor(R.color.black, null));
                                        friend.setText("Send Friend Request");
                                        isFriend = 1;
                                    } else {
                                        Log.d("Friend Request", "Failed to revoke friend request", task.getException());
                                        MainActivity.errorPopup.showPopup();
                                    }
                                }
                            });
                } else {
                    CollectionReference friends = FirebaseFirestore.getInstance().
                            collection("users/" + MainActivity.username + "/friends");
                    Map<String, String> stringMap = new HashMap();
                    stringMap.put("username", uname);
                    DocumentReference documentReference = friends.document(uname);
                    WriteBatch batch = FirebaseFirestore.getInstance().batch();
                    batch.set(documentReference, stringMap);
                    Map<String, String> map = new HashMap();
                    map.put("username", MainActivity.username);
                    DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                            .document("users/" + uname + "/friends/" + MainActivity.username);
                    batch.set(documentReference1, map);
                    DocumentReference documentReference2 = FirebaseFirestore.getInstance()
                            .document("users/" + MainActivity.username + "/friendRequests/" + uname);
                    batch.delete(documentReference2);
                    batch.commit().addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void aVoid) {
                            friend.setTextColor(getActivity().getResources().getColor(R.color.design_default_color_error, null));
                            friend.setText("Unfriend");
                            ((ViewGroup) friendExtra.getParent()).removeView(friendExtra);
                            isFriend = 0;
                        }
                    }).addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.d("Friend Request", "Error adding Friend", e);
                            MainActivity.errorPopup.showPopup();
                        }
                    });
                }
            }
        });

        username.setText(uname + "'s Profile!");
        firebaseStorage = FirebaseStorage.getInstance();
        StorageReference storageReference = firebaseStorage.getReference();
        StorageReference profilePicReference = storageReference.child(uname + ".jpg");
        db = FirebaseFirestore.getInstance();
        db.collection("users").whereEqualTo("username", uname)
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

    private void unfriend() {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + uname)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        String id = documentSnapshot.getString("id");
                        FirebaseFirestore.getInstance()
                                .collection("directMessages/" + id + "/messages")
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                    @Override
                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                        ArrayList<DocumentReference> references = new ArrayList<>();
                                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                            references.add(FirebaseFirestore.getInstance()
                                                    .document("directMessages/" + id + "/messages/" + doc.getId()));
                                        }
                                        unfriendContinue(references, id);
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Unfriend", "Failed to get document references");
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Unfriend", "Failed to retrieve friend document", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void unfriendContinue(ArrayList<DocumentReference> references, String id) {
        DocumentReference documentReference = FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + uname);
        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                .document("users/" + uname + "/friends/" + MainActivity.username);
        DocumentReference documentReference2 = FirebaseFirestore.getInstance()
                .document("directMessages/" + id);
        FirebaseFirestore.getInstance()
                .runTransaction(new Transaction.Function<Void>() {
                    @Nullable
                    @Override
                    public Void apply(@NonNull Transaction transaction) throws FirebaseFirestoreException {
                        for (DocumentReference reference : references) {
                            transaction.delete(reference);
                        }
                        transaction.delete(documentReference);
                        transaction.delete(documentReference1);
                        transaction.delete(documentReference2);
                        return null;
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Unfriend", "Failed to unfriend", e);
                        MainActivity.errorPopup.showPopup();
                    }
                })
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        friend.setTextColor(getActivity().getResources().getColor(R.color.black, null));
                        friend.setText("Send Friend Request");
                        isFriend = 1;
                    }
                });
    }

    private void removeRequest() {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friendRequests/" + uname)
                .delete()
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d("Friend Request", "Successfully removed friend request");
                        } else {
                            Log.d("Friend Request", "Error removing friend request", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }
}