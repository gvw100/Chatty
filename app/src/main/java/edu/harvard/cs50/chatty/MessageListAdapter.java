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
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;

public class MessageListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    boolean isLoaded;
    ArrayList<String> friends;

    MessageListAdapter(Context context) {
        isLoaded = false;
        friends = new ArrayList<>();
        try {
            FriendsAdapter.onFragmentChange = ((FriendsAdapter.OnFragmentChange) context);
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

    public static class MessageViewHolder extends RecyclerView.ViewHolder {

        CardView containerView;
        ImageView imageView;
        TextView username;

        MessageViewHolder(View view) {
            super(view);
            containerView = view.findViewById(R.id.message_list_card_view);
            imageView = view.findViewById(R.id.message_list_profile_image);
            username = view.findViewById(R.id.message_list_username);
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
                            friends.clear();
                            for (DocumentSnapshot doc : task.getResult()) {
                                friends.add(doc.getString("username"));
                            }
                            isLoaded = true;
                            notifyDataSetChanged();
                        } else {
                            Log.d("Message List", "Failed to retrieve friends collection", task.getException());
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
                        .inflate(R.layout.message_list_title, parent, false);
                return new TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.message_list_row, parent, false);
                return new MessageViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                break;
            default:
                MessageViewHolder holder1 = (MessageViewHolder) holder;
                onBindViewHolder0(holder1);
        }
    }

    public void onBindViewHolder0(@NonNull MessageViewHolder holder) {
        holder.containerView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FriendsAdapter.onFragmentChange.onToChat(friends.get(holder.getAdapterPosition() - 1));
            }
        });
        holder.username.setText(friends.get(holder.getAdapterPosition() - 1));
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
                                        Log.d("Message List", "Successfully downloaded profile pic");
                                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        holder.imageView.setImageBitmap(bitmap);
                                    }
                                }).addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Message List", "Failed to download profile pic", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                            }
                        } else {
                            Log.d("Message List", "Failed to retrieve user information (isCustomImage)", task.getException());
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
