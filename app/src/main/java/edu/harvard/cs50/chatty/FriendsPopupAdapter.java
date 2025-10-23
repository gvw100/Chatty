package edu.harvard.cs50.chatty;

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
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;


public class FriendsPopupAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    ArrayList<String> friends;
    Boolean isLoaded;

    public interface OnFieldChanged {
        void onAddedUser();
    }

    OnFieldChanged onFieldChanged;

    public static FriendsAdapter.OnFragmentChange onFragmentChange;

    FriendsPopupAdapter(OnFieldChanged onFieldChanged) {
        isLoaded = false;
        friends = new ArrayList<>();
        this.onFieldChanged = onFieldChanged;

        load();
    }

    public static class TitleViewHolder extends RecyclerView.ViewHolder {
        Button button;

        TitleViewHolder(View view) {
            super(view);
            button = view.findViewById(R.id.friends_popup_done_button);
        }
    }

    public static class FriendViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView username;
        Button add;

        FriendViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.friends_popup_profile_image);
            username = view.findViewById(R.id.friends_popup_username);
            add = view.findViewById(R.id.friends_popup_add_button);
        }
    }

    private void load() {
        Query query = FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/friends");
        if (!GroupChatListFragment.addedFriends.isEmpty()) {
            query = query
                    .whereNotIn("username", GroupChatListFragment.addedFriends);
        }
        query
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            friends.clear();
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
                        .inflate(R.layout.friends_popup_title_row, parent, false);
                return new FriendsPopupAdapter.TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.friends_popup_row, parent, false);
                return new FriendsPopupAdapter.FriendViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                TitleViewHolder tholder = (TitleViewHolder) holder;
                tholder.button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        GroupChatListFragment.friendsPopup.closePopup();
                    }
                });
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

    public void onBindViewHolder0(@NonNull FriendsPopupAdapter.FriendViewHolder holder) {
        holder.username.setText(friends.get(holder.getAdapterPosition() - 1));
        holder.add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GroupChatListFragment.addedFriends.add(friends.get(holder.getAdapterPosition() - 1));
                onFieldChanged.onAddedUser();
                load();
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

    @Override
    public int getItemCount() {
        if (!isLoaded) {
            return 1;
        } else {
            return friends.size() + 1;
        }
    }
}
