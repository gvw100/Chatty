package edu.harvard.cs50.chatty;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InviteUsersAdapter0 extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private ArrayList<String> users;
    private ArrayList<String> filteredUsers;
    private boolean isLoaded;
    private String id;
    private ArrayList<String> members;

    InviteUsersAdapter0(String id, ArrayList<String> members) {
        this.users = new ArrayList<>();
        this.filteredUsers = new ArrayList<>();
        this.isLoaded = false;
        this.id = id;
        this.members = new ArrayList<>(members);

        loadUsers();
    }

    private void loadUsers() {
        ArrayList<String> exclude = new ArrayList<>();
        FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/friends")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            exclude.add(doc.getString("username"));
                        }
                        FirebaseFirestore.getInstance()
                                .collection("groupChats/" + id + "/invites")
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                    @Override
                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                            exclude.add(doc.getString("username"));
                                        }
                                        exclude.addAll(members);
                                        exclude.add(MainActivity.username);
                                        FirebaseFirestore.getInstance()
                                                .collection("users")
                                                .whereNotIn("username", exclude)
                                                .get()
                                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                                    @Override
                                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                                            users.add(doc.getString("username"));
                                                        }
                                                        isLoaded = true;
                                                    }
                                                })
                                                .addOnFailureListener(new OnFailureListener() {
                                                    @Override
                                                    public void onFailure(@NonNull Exception e) {
                                                        Log.d("Group Chat List", "Failed to retrieve user documents", e);
                                                        MainActivity.errorPopup.showPopup();
                                                    }
                                                });
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Group Chat List", "Failed to retrieve invited users", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to retrieve friends");
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void performFiltering(String constraint) {
        ArrayList<String> fUsers = new ArrayList<>();
        if (!isLoaded) {
            return;
        }
        for (String user : users) {
            for (int j = 0; (j + constraint.length()) <= user.length(); j++) {
                String sub = user.substring(j, j + constraint.length());
                if (!(sub.equalsIgnoreCase(constraint))) {
                    continue;
                }
                fUsers.add(user);
                break;
            }
        }
        filteredUsers = fUsers;
        notifyDataSetChanged();
    }

    public static class UserSearchViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView username;
        Button button;

        UserSearchViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.group_chat_list_popup_search_row_invite_users_profile_picture);
            username = view.findViewById(R.id.group_chat_list_popup_search_row_invite_users_username);
            button = view.findViewById(R.id.group_chat_list_popup_search_row_invite_users_button);
        }
    }

    public static class SearchBarViewHolder extends RecyclerView.ViewHolder {
        EditText editText;
        Button search;
        Button cancel;
        Button save;

        SearchBarViewHolder(View view) {
            super(view);
            editText = view.findViewById(R.id.group_chat_list_popup_search_bar_invite_users_edit_text);
            search = view.findViewById(R.id.group_chat_list_popup_search_bar_invite_users_search_button);
            cancel = view.findViewById(R.id.group_chat_list_popup_search_bar_invite_users_cancel_button);
            ((ViewManager) cancel.getParent()).removeView(cancel);
            save = view.findViewById(R.id.group_chat_list_popup_search_bar_invite_users_save_button);
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0) {
            return 0;
        } else return 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case 0:
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.popup_search_bar, parent, false);
                return new SearchBarViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.popup_search_row, parent, false);
                return new UserSearchViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                SearchBarViewHolder sholder = (SearchBarViewHolder) holder;
                sholder.search.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!isLoaded) {
                            return;
                        }
                        performFiltering(sholder.editText.getText().toString());
                    }
                });
                sholder.save.setText("Done");
                sholder.save.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        GroupChatListAdapter.invitePopup.closePopup();
                    }
                });
                break;
            default:
                if (!isLoaded) {
                    break;
                }
                UserSearchViewHolder uholder = (UserSearchViewHolder) holder;
                uholder.username.setText(filteredUsers.get(holder.getAdapterPosition() - 1));
                uholder.button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
                        DocumentReference documentReference = FirebaseFirestore.getInstance()
                                .collection("groupChats/" + id + "/invites")
                                .document(filteredUsers.get(holder.getAdapterPosition() - 1));
                        Map<String, String> map = new HashMap<>();
                        map.put("username", filteredUsers.get(holder.getAdapterPosition() - 1));
                        writeBatch.set(documentReference, map);
                        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                                .collection("users/" + map.get("username") + "/invites")
                                .document();
                        Map<String, String> map1 = new HashMap<>();
                        map1.put("id", id);
                        writeBatch.set(documentReference1, map1);
                        writeBatch.commit()
                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                    @Override
                                    public void onSuccess(Void aVoid) {
                                        filteredUsers.remove(holder.getAdapterPosition() - 1);
                                        users.remove(holder.getAdapterPosition() - 1);
                                        notifyItemRemoved(holder.getAdapterPosition());
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Group Chat List", "Failed to send invite", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                });

                FirebaseFirestore.getInstance()
                        .document("users/" + filteredUsers.get(holder.getAdapterPosition() - 1))
                        .get()
                        .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                            @Override
                            public void onSuccess(DocumentSnapshot documentSnapshot) {
                                if (documentSnapshot.getBoolean("isCustomImage")) {
                                    FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                                    StorageReference storageReference = firebaseStorage.getReference();
                                    StorageReference profilePicReference = storageReference.child(filteredUsers.get(holder.getAdapterPosition() - 1) + ".jpg");
                                    final long GIGABYTE = 1024 * 1024 * 1000;
                                    profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                        @Override
                                        public void onSuccess(byte[] bytes) {
                                            Log.d("Invite Users Popup", "Successfully downloaded profile pic");
                                            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                            uholder.imageView.setImageBitmap(bitmap);
                                        }
                                    }).addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            Log.d("Invite Users Popup", "Failed to download profile pic", e);
                                            MainActivity.errorPopup.showPopup();
                                        }
                                    });
                                } else {
                                    uholder.imageView.setImageResource(R.drawable.profile_pic);
                                }
                            }
                        })
                        .addOnFailureListener(new OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception e) {
                                Log.d("Invite Users Popup", "Failed to retrieve user data", e);
                                MainActivity.errorPopup.showPopup();
                            }
                        });
        }
    }

    @Override
    public int getItemCount() {
        return filteredUsers.size() + 1;
    }
}
