package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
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

public class UserSearchAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private ArrayList<String> users;
    private ArrayList<Boolean> isCustomImage;
    private ArrayList<String> filteredUsers;
    private ArrayList<Boolean> filteredImage;
    private boolean isLoaded;

    public interface OnUserClicked {
        void OnChangeToProfile(String username, int isFriend, boolean isMine);
    }

    public static OnUserClicked onUserClicked;

    UserSearchAdapter(ArrayList<String> users, boolean[] image, Context context) {
        this.users = new ArrayList<>();
        this.filteredUsers = new ArrayList<>(users);
        this.filteredImage = new ArrayList<>();
        this.isLoaded = false;
        for (Boolean b : image) {
            this.filteredImage.add(b);
        }
        try {
            onUserClicked = ((OnUserClicked) context);
        } catch (ClassCastException e) {
            Log.d("Implement Interfaces", "Activity must implement OnUserClicked", e);
            throw new ClassCastException();
        }
        loadUsers();
    }

    private void loadUsers() {
        isCustomImage = new ArrayList<>();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users")
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            for (DocumentSnapshot doc : task.getResult()) {
                                users.add(doc.getString("username"));
                                isCustomImage.add(doc.getBoolean("isCustomImage"));
                            }
                            isLoaded = true;
                        } else {
                            Log.d("User Search", "Error downloading from database", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void performFiltering(String constraint) {
        ArrayList<String> fUsers = new ArrayList<>();
        ArrayList fImage = new ArrayList<>();
        if (!isLoaded) {
            return;
        }
        for (String user : users) {
            for (int j = 0; (j + constraint.length()) <= user.length(); j++) {
                String sub = user.substring(j, j + constraint.length());
                if (!(sub.equalsIgnoreCase(constraint.toString()))) {
                    continue;
                }
                fUsers.add(user);
                fImage.add(isCustomImage.get(users.indexOf(user)));
                break;
            }
        }
        filteredUsers = fUsers;
        filteredImage = fImage;
        notifyDataSetChanged();
    }

    public static class UserSearchViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView imageView;
        TextView username;

        UserSearchViewHolder(View view) {
            super(view);
            cardView = view.findViewById(R.id.user_search_card_view);
            imageView = view.findViewById(R.id.user_search_profile_picture);
            username = view.findViewById(R.id.user_search_username);
        }
    }

    public static class SearchBarViewHolder extends RecyclerView.ViewHolder {
        EditText editText;
        Button search;

        SearchBarViewHolder(View view) {
            super(view);
            editText = view.findViewById(R.id.user_search_search_content);
            search = view.findViewById(R.id.user_search_search_button);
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
                        .inflate(R.layout.user_search_bar, parent, false);
                return new SearchBarViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.user_search_row, parent, false);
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
                        performFiltering(sholder.editText.getText().toString());
                    }
                });
                break;
            default:
                UserSearchViewHolder uholder = (UserSearchViewHolder) holder;
                uholder.username.setText(filteredUsers.get(position - 1));
                uholder.cardView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (MainActivity.username.equals(uholder.username.getText())) {
                            onUserClicked.OnChangeToProfile(null, 0, true);
                        } else {
                            checkUserStatus(uholder.username.getText().toString());
                        }
                    }
                });

                if (filteredImage.get(position - 1)) {
                    FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                    StorageReference storageReference = firebaseStorage.getReference();
                    StorageReference profilePicReference = storageReference.child(filteredUsers.get(position - 1) + ".jpg");
                    final long GIGABYTE = 1024 * 1024 * 1000;
                    profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                        @Override
                        public void onSuccess(byte[] bytes) {
                            Log.d("User Search", "Successfully downloaded profile pic");
                            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            uholder.imageView.setImageBitmap(bitmap);
                        }
                    }).addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.d("User Search", "Failed to download profile pic", e);
                            MainActivity.errorPopup.showPopup();
                        }
                    });
                } else {
                    uholder.imageView.setImageResource(R.drawable.profile_pic);
                }
        }
    }

    public static void checkUserStatus(String username) {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            if (task.getResult().exists()) {
                                openProfile(username, 0);
                            } else {
                                checkReceivedFriendRequests(username);
                            }
                        } else {
                            Log.d("Check friend", "Failed to retrieve friend document in friends collection", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private static void checkReceivedFriendRequests(String username) {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friendRequests/" + username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            if (task.getResult().exists()) {
                                openProfile(username, 3);
                            } else {
                                checkSentFriendRequests(username);
                            }
                        } else {
                            Log.d("Check Friend", "Failed to retrieve document in friend requests (this user)", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private static void checkSentFriendRequests(String username) {
        FirebaseFirestore.getInstance()
                .document("users/" + username + "/friendRequests/" + MainActivity.username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            if (task.getResult().exists()) {
                                openProfile(username, 2);
                            } else {
                                openProfile(username, 1);
                            }
                        } else {
                            Log.d("Check Friend", "Failed to retrieve document in friend requests (other user)", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private static void openProfile(String username, int isFriend) {
        onUserClicked.OnChangeToProfile(username, isFriend, false);
    }

    @Override
    public int getItemCount() {
        return filteredUsers.size() + 1;
    }
}