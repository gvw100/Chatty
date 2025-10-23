package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;

import static edu.harvard.cs50.chatty.UserSearchAdapter.checkUserStatus;
import static edu.harvard.cs50.chatty.UserSearchAdapter.onUserClicked;

public class FriendsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    ArrayList<String> friends;
    Boolean isLoaded;

    public interface OnFragmentChange {
        void onToChat(String username);
    }

    public static OnFragmentChange onFragmentChange;

    FriendsAdapter(Context context) {
        isLoaded = false;
        friends = new ArrayList<>();
        try {
            onUserClicked = ((UserSearchAdapter.OnUserClicked) context);
            onFragmentChange = ((OnFragmentChange) context);
        } catch (ClassCastException e) {
            Log.d("Implement Interfaces", "Activity must implement interfaces", e);
            throw new ClassCastException();
        }
        load();
    }

    public static class TitleViewHolder extends RecyclerView.ViewHolder {
        TitleViewHolder(View view) {
            super(view);
        }
    }

    public static class FriendViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView imageView;
        TextView username;
        TextView unfriend;
        TextView chat;

        FriendViewHolder(View view) {
            super(view);
            cardView = view.findViewById(R.id.friends_profile_image_card_view);
            imageView = view.findViewById(R.id.friends_profile_image);
            username = view.findViewById(R.id.friends_username);
            unfriend = view.findViewById(R.id.friends_unfriend);
            chat = view.findViewById(R.id.friends_chat);
        }
    }

    private void load() {
        FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/friends")
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            for (DocumentSnapshot doc : task.getResult()) {
                                friends.add(doc.getString("username"));
                            }
                            isLoaded = true;
                            notifyDataSetChanged();
                        } else {
                            Log.d("Friends", "Unable to retrieve friends collection", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    @Override
    public int getItemViewType(int position) {
        switch (position) {
            case 0:
                return 0;
            default:
                return 1;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case 0:
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.friends_title, parent, false);
                return new FriendsAdapter.TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.friend_row, parent, false);
                return new FriendsAdapter.FriendViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                break;
            default:
                FriendViewHolder fholder = (FriendViewHolder) holder;
                if (isLoaded) {
                    onBindViewHolder0(fholder);
                } else {
                    return;
                }
        }
    }

    public void onBindViewHolder0(@NonNull FriendViewHolder holder) {
        holder.username.setText(friends.get(holder.getAdapterPosition() - 1));
        holder.cardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (friends.get(holder.getAdapterPosition() - 1).equals(MainActivity.username)) {
                    onUserClicked.OnChangeToProfile(null, 0, true);
                } else {
                    checkUserStatus(friends.get(holder.getAdapterPosition() - 1));
                }
            }
        });
        holder.unfriend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                unfriend(friends.get(holder.getAdapterPosition() - 1), holder.getAdapterPosition());
            }
        });
        holder.chat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onFragmentChange.onToChat(friends.get(holder.getAdapterPosition() - 1));
            }
        });
        FirebaseFirestore.getInstance()
                .document("users/" + friends.get(holder.getAdapterPosition() - 1))
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            if (!task.getResult().getBoolean("isCustomImage")) {
                                holder.imageView.setImageResource(R.drawable.profile_pic);
                            } else {
                                FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                                StorageReference storageReference = firebaseStorage.getReference();
                                StorageReference profilePicReference = storageReference.child(friends.get(holder.getAdapterPosition() - 1) + ".jpg");
                                final long GIGABYTE = 1024 * 1024 * 1000;
                                profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                    @Override
                                    public void onSuccess(byte[] bytes) {
                                        Log.d("Friends", "Successfully downloaded profile pic");
                                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        holder.imageView.setImageBitmap(bitmap);
                                    }
                                }).addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Friends", "Failed to download profile pic", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                            }
                        } else {
                            Log.d("Friends", "Unable to retrieve user document", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void unfriend(String username, int position) {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + username)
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
                                        unfriendContinue(references, id, position, username);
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

    private void unfriendContinue(ArrayList<DocumentReference> references, String id, int position, String username) {
        DocumentReference documentReference = FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + username);
        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                .document("users/" + username + "/friends/" + MainActivity.username);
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
                        friends.remove(username);
                        notifyItemRemoved(position);
                    }
                });
    }

    @Override
    public int getItemCount() {
        if (!isLoaded) {
            return 1;
        } else {
            return friends.size() + 1;
        }
    }
}
