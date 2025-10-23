package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static edu.harvard.cs50.chatty.UserSearchAdapter.checkUserStatus;
import static edu.harvard.cs50.chatty.UserSearchAdapter.onUserClicked;

public class FriendRequestAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    boolean isLoaded;
    ArrayList<String> pendingRequests;

    FriendRequestAdapter(Context context) {
        isLoaded = false;
        pendingRequests = new ArrayList<>();
        try {
            UserSearchAdapter.onUserClicked = ((UserSearchAdapter.OnUserClicked) context);
        } catch (ClassCastException e) {
            Log.d("Implement Interfaces", "Activity must implement OnUserClicked", e);
            throw new ClassCastException();
        }
        load();
    }

    public static class TitleViewHolder extends RecyclerView.ViewHolder {
        Button ignoreAll;

        TitleViewHolder(View view) {
            super(view);
            ignoreAll = view.findViewById(R.id.friend_request_ignore_all);
        }
    }

    public static class FriendRequestViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView imageView;
        TextView username;
        TextView accept;
        TextView decline;

        FriendRequestViewHolder(View view) {
            super(view);
            cardView = view.findViewById(R.id.friend_request_profile_image_card_view);
            imageView = view.findViewById(R.id.friend_request_profile_image);
            username = view.findViewById(R.id.friend_request_username);
            accept = view.findViewById(R.id.friend_request_accept);
            decline = view.findViewById(R.id.friend_request_decline);
        }
    }

    private void load() {
        CollectionReference collectionRef = FirebaseFirestore.getInstance().collection("users/" + MainActivity.username + "/friendRequests");
        collectionRef
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            pendingRequests.clear();
                            if (Objects.requireNonNull(task.getResult()).isEmpty()) {
                                isLoaded = true;
                                return;
                            }
                            for (DocumentSnapshot doc : task.getResult()) {
                                pendingRequests.add(doc.getString("username"));
                            }
                            isLoaded = true;
                            notifyDataSetChanged();
                        } else {
                            Log.d("Friend Request", "Failed to retrieve friend requests", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    @Override
    public int getItemViewType(int position) {
        if (position == 0) {
            return 0;
        } else {
            return 1;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case 0:
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.friend_request_title, parent, false);
                return new TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.friend_request_row, parent, false);
                return new FriendRequestViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                TitleViewHolder titleViewHolder = (TitleViewHolder) holder;
                titleViewHolder.ignoreAll.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!isLoaded) {
                            return;
                        } else {
                            ignoreAll();
                        }
                    }
                });
                break;
            default:
                if (isLoaded) {
                    FriendRequestViewHolder friendRequestViewHolder = (FriendRequestViewHolder) holder;
                    onBindViewHolder0(friendRequestViewHolder);
                } else {
                    return;
                }
        }
    }

    @Override
    public int getItemCount() {
        if (!isLoaded) {
            return 1;
        }
        return pendingRequests.size() + 1;
    }

    private void onBindViewHolder0(@NonNull FriendRequestViewHolder holder) {
        holder.username.setText(pendingRequests.get(holder.getAdapterPosition() - 1));
        holder.accept.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                accept(holder.username.getText().toString(), holder.getAdapterPosition());
            }
        });
        holder.decline.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                decline(holder.username.getText().toString(), holder.getAdapterPosition());
            }
        });
        holder.cardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingRequests.get(holder.getAdapterPosition() - 1).equals(MainActivity.username)) {
                    onUserClicked.OnChangeToProfile(null, 0, true);
                } else {
                    checkUserStatus(pendingRequests.get(holder.getAdapterPosition() - 1));
                }
            }
        });
        if (!isLoaded) {
            return;
        }
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users")
                .whereEqualTo("username", holder.username.getText().toString())
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            if (!(Boolean) task.getResult().getDocuments().get(0).get("isCustomImage")) {
                                holder.imageView.setImageResource(R.drawable.profile_pic);
                            } else {
                                FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                                StorageReference storageReference = firebaseStorage.getReference();
                                StorageReference profilePicReference = storageReference.child(holder.username.getText().toString() + ".jpg");
                                final long GIGABYTE = 1024 * 1024 * 1000;
                                profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                    @Override
                                    public void onSuccess(byte[] bytes) {
                                        Log.d("Friend Request", "Successfully downloaded profile pic");
                                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        holder.imageView.setImageBitmap(bitmap);
                                    }
                                }).addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Friend Request", "Failed to download profile pic", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                            }
                        } else {
                            Log.d("Friend Request", "Failed to retrieve user data", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void ignoreAll() {
        ArrayList<DocumentReference> requests = new ArrayList<>();
        for (String request : pendingRequests) {
            requests.add(FirebaseFirestore.getInstance()
                    .document("users/" + MainActivity.username + "/friendRequests/" + request));
        }
        WriteBatch batch = FirebaseFirestore.getInstance().batch();
        for (DocumentReference reference : requests) {
            batch.delete(reference);
        }
        batch.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        int size = pendingRequests.size();
                        pendingRequests.clear();
                        notifyItemRangeRemoved(1, size);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Friend Request", "Failed to ignore all friend requests", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void accept(String username, int position) {
        CollectionReference friends = FirebaseFirestore.getInstance().
                collection("users/" + MainActivity.username + "/friends");
        Map<String, String> stringMap = new HashMap();
        stringMap.put("username", username);
        DocumentReference documentReference = friends.document(username);
        WriteBatch batch = FirebaseFirestore.getInstance().batch();
        batch.set(documentReference, stringMap);
        Map<String, String> map = new HashMap();
        map.put("username", MainActivity.username);
        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                .document("users/" + username + "/friends/" + MainActivity.username);
        batch.set(documentReference1, map);
        DocumentReference documentReference2 = FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friendRequests/" + username);
        batch.delete(documentReference2);
        batch.commit().addOnSuccessListener(new OnSuccessListener<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                pendingRequests.remove(username);
                notifyItemRemoved(position);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                Log.d("Friend Request", "Error adding Friend", e);
                MainActivity.errorPopup.showPopup();
            }
        });
    }

    private void decline(String username, int position) {
        removeRequest(username, position, false);
    }

    private void removeRequest(String username, int position, boolean isIgnoreAll) {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friendRequests/" + username)
                .delete()
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d("Friend Request", "Successfully removed friend request");
                            if (!isIgnoreAll) {
                                pendingRequests.remove(username);
                                notifyItemRemoved(position);
                            }
                        } else {
                            Log.d("Friend Request", "Error removing friend request", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }
}
