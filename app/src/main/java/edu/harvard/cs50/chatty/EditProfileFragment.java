package edu.harvard.cs50.chatty;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.common.base.Strings;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.IOException;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link EditProfileFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class EditProfileFragment extends Fragment {

    ImageView imageView;
    Bitmap bitmap;
    TextView changeImage;
    Button save;
    Button cancel;
    TextView username;
    EditText description;
    boolean isCustomImage;
    boolean isImageChanged;
    String desc;
    StorageReference profilePicReference;
    FirebaseFirestore db;
    FirebaseStorage firebaseStorage;

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public EditProfileFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment EditProfileFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static EditProfileFragment newInstance(String param1, String param2) {
        EditProfileFragment fragment = new EditProfileFragment();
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
        View view = inflater.inflate(R.layout.fragment_edit_profile, container, false);
        imageView = view.findViewById(R.id.edit_profile_image);
        cancel = view.findViewById(R.id.profile_edit_cancel);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ProfileFragment.callback.onChangeFragment(2);
            }
        });
        username = view.findViewById(R.id.edit_profile_username);
        username.setText(MainActivity.username + "'s Profile!");
        description = view.findViewById(R.id.profile_edit_description);
        isImageChanged = false;
        firebaseStorage = FirebaseStorage.getInstance();
        StorageReference storageReference = firebaseStorage.getReference();
        profilePicReference = storageReference.child(MainActivity.username + ".jpg");
        db = FirebaseFirestore.getInstance();
        db.collection("users").whereEqualTo("username", MainActivity.username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            isCustomImage = false;
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                Object object = doc.get("isCustomImage");
                                if (object != null && (Boolean) object) {
                                    isCustomImage = true;
                                }
                                desc = doc.get("description").toString();
                                description.setText(desc);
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
                            changeImage = view.findViewById(R.id.profile_change_picture);
                            changeImage.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                    intent.setType("image/*");
                                    startActivityForResult(intent, 1);
                                }
                            });
                            save = view.findViewById(R.id.profile_edit_save_changes);
                            save.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    updateDescription(task);
                                }
                            });
                        } else {
                            Log.d("profile picture", "Error retrieving profile picture", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
        return view;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            try {
                ParcelFileDescriptor parcelFileDescriptor =
                        getActivity().getContentResolver().openFileDescriptor(uri, "r");
                FileDescriptor fileDescriptor = parcelFileDescriptor.getFileDescriptor();
                bitmap = BitmapFactory.decodeFileDescriptor(fileDescriptor);
                parcelFileDescriptor.close();
                imageView.setImageBitmap(bitmap);
                isImageChanged = true;
            } catch (IOException e) {
                Log.d("Profile Chat", "Image not found", e);
                MainActivity.errorPopup.showPopup();
            }
        }
    }

    public void updateProfilePicture() {
        String id = MainActivity.username;
        db.collection("users").document(id)
                .update("isCustomImage", true)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d("Edit Profile", "Profile picture determinate successfully added");

                        imageView.setDrawingCacheEnabled(true);
                        imageView.buildDrawingCache();
                        Bitmap image = ((BitmapDrawable) imageView.getDrawable()).getBitmap();
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        image.compress(Bitmap.CompressFormat.JPEG, 100, baos);
                        byte[] data = baos.toByteArray();

                        UploadTask uploadTask = profilePicReference.putBytes(data);
                        uploadTask.addOnFailureListener(new OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception exception) {
                                Log.d("Edit Profile", "failed to upload photo", exception);
                                MainActivity.errorPopup.showPopup();
                            }
                        }).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                            @Override
                            public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                                Log.d("Edit Profile", "successfully uploaded profile pic");
                                ProfileFragment.callback.onChangeFragment(2);
                            }
                        });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Edit Profile", "failed to add prof picture determinate", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    public void updateDescription(Task<QuerySnapshot> task) {
        String newDescription = description.getText().toString();
        if (Strings.isNullOrEmpty(newDescription) || newDescription.trim().length() == 0 || newDescription == desc) {
            if (isImageChanged) {
                updateProfilePicture();
            } else {
                ProfileFragment.callback.onChangeFragment(2);
            }
            return;
        }
        String id = task.getResult().getDocuments().get(0).getId();
        DocumentReference documentReference = db.collection("users").document(id);
        documentReference
                .update("description", newDescription)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            if (isImageChanged) {
                                updateProfilePicture();
                            } else {
                                ProfileFragment.callback.onChangeFragment(2);
                            }
                        } else {
                            Log.d("Edit Profile", "Failed to update description", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });

    }
}