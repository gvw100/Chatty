package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.common.util.Strings;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static edu.harvard.cs50.chatty.UserSearchAdapter.checkUserStatus;
import static edu.harvard.cs50.chatty.UserSearchAdapter.onUserClicked;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    boolean isLoaded;
    String username;
    ArrayList<Message> messages;
    String identifier = null;
    public ListenerRegistration listenerRegistration;
    Context context;
    Map<String, Bitmap> profilePictures;

    MessageAdapter(Context context, String username) {
        isLoaded = false;
        this.username = username;
        messages = new ArrayList<>();
        this.context = context;
        profilePictures = new HashMap<>();
        try {
            UserSearchAdapter.onUserClicked = ((UserSearchAdapter.OnUserClicked) context);
        } catch (ClassCastException e) {
            Log.d("Implement Interfaces", "Activity must implement interfaces", e);
            throw new ClassCastException();
        }
        load();
    }

    public static class SendViewHolder extends RecyclerView.ViewHolder {

        EditText sendContent;
        Button sendButton;

        SendViewHolder(View view) {
            super(view);
            sendContent = view.findViewById(R.id.message_content_send);
            sendButton = view.findViewById(R.id.message_send);
        }
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {

        CardView imageCardView;
        ImageView imageView;
        TextView usernameView;
        TextView date;
        TextView messageContent;
        ImageView delete;
        ImageView edit;
        TextView isEdited;

        MessageViewHolder(View view) {
            super(view);
            imageCardView = view.findViewById(R.id.message_card_view_clickable);
            imageView = view.findViewById(R.id.message_profile_image);
            usernameView = view.findViewById(R.id.message_username);
            date = view.findViewById(R.id.message_date);
            messageContent = view.findViewById(R.id.message_content);
            delete = view.findViewById(R.id.message_delete);
            edit = view.findViewById(R.id.message_edit);
            isEdited = view.findViewById(R.id.message_is_edited);
        }
    }

    private void load() {
        FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + username)
                .get()
                .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            if (task.getResult().get("id") != null) {
                                getMessages(task.getResult().getString("id"));
                            } else {
                                createDirectMessage();
                            }
                        } else {
                            Log.d("DM", "Unable to retrieve direct message id", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void createDirectMessage() {
        WriteBatch batch = FirebaseFirestore.getInstance().batch();
        DocumentReference documentReference = FirebaseFirestore.getInstance()
                .collection("directMessages")
                .document();
        Map<String, Boolean> map = new HashMap<>();
        map.put("isExists", true);
        batch.set(documentReference, map);
        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                .document("users/" + MainActivity.username + "/friends/" + username);
        batch.update(documentReference1, "id", documentReference.getId());
        DocumentReference documentReference2 = FirebaseFirestore.getInstance()
                .document("users/" + username + "/friends/" + MainActivity.username);
        batch.update(documentReference2, "id", documentReference.getId());
        batch.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        getMessages(documentReference.getId());
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("DM", "Failed to create direct message", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void getMessages(String id) {

        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("directMessages/" + id + "/messages")
                .orderBy("date", Query.Direction.DESCENDING)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (error == null) {
                            if (!isLoaded) {
                                for (DocumentSnapshot doc : Objects.requireNonNull(value.getDocuments())) {
                                    String sender = doc.getString("sender");
                                    Date date = doc.getTimestamp("date").toDate();
                                    String content = doc.getString("content");
                                    Boolean isEdited = Objects.requireNonNull(doc.getBoolean("isEdited"));
                                    messages.add(new Message(sender, content, date, isEdited));
                                }
                                ArrayList<String> chatters = new ArrayList<>(Arrays.asList(MainActivity.username, username));
                                loadProfilePictures(id, chatters, 0);
                            } else {
                                for (DocumentChange dc : value.getDocumentChanges()) {
                                    switch (dc.getType()) {
                                        case ADDED:
                                            int index = dc.getNewIndex();
                                            String sender = dc.getDocument().getString("sender");
                                            Date date = dc.getDocument().getTimestamp("date").toDate();
                                            String content = dc.getDocument().getString("content");
                                            Boolean isEdited = dc.getDocument().getBoolean("isEdited");
                                            messages.add(index, new Message(sender, content, date, isEdited));
                                            notifyItemInserted(index + 1);
                                            break;
                                        case MODIFIED:
                                            int index2 = dc.getNewIndex();
                                            String content1 = dc.getDocument().getString("content");
                                            messages.get(index2).setContent(content1);
                                            messages.get(index2).setIsEdited(true);
                                            notifyItemChanged(index2 + 1);
                                            break;
                                        case REMOVED:
                                            int index3 = dc.getOldIndex();
                                            messages.remove(index3);
                                            notifyItemRemoved(index3 + 1);
                                            break;
                                    }
                                }
                            }
                        } else {
                            Log.d("DM", "Failed to retrieve message contents", error);
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void loadProfilePictures(String id, ArrayList<String> chatters, int index) {
        if (isLoaded) {
            return;
        }
        if (index >= chatters.size()) {
            isLoaded = true;
            identifier = id;
            notifyDataSetChanged();
            return;
        }
        FirebaseFirestore.getInstance()
                .document("users/" + chatters.get(index))
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (!documentSnapshot.getBoolean("isCustomImage")) {
                            profilePictures.put(chatters.get(index), null);
                            loadProfilePictures(id, chatters, index + 1);
                        } else {
                            FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                            StorageReference storageReference = firebaseStorage.getReference();
                            StorageReference profilePicReference = storageReference.child(chatters.get(index) + ".jpg");
                            final long GIGABYTE = 1024 * 1024 * 1000;
                            profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                @Override
                                public void onSuccess(byte[] bytes) {
                                    Log.d("DM", "Successfully downloaded profile pic");
                                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                    profilePictures.put(chatters.get(index), bitmap);
                                    loadProfilePictures(id, chatters, index + 1);
                                }
                            }).addOnFailureListener(new OnFailureListener() {
                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    Log.d("DM", "Failed to download profile pic", e);
                                    MainActivity.errorPopup.showPopup();
                                }
                            });
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("DM", "Failed to load profile pictures", e);
                        MainActivity.errorPopup.showPopup();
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
                        .inflate(R.layout.send_message, parent, false);
                return new SendViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.message_row, parent, false);
                return new MessageViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                SendViewHolder holder1 = (SendViewHolder) holder;
                holder1.sendButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String content = holder1.sendContent.getText().toString();
                        if (Strings.isEmptyOrWhitespace(content)) {
                            return;
                        }
                        String sender = MainActivity.username;
                        Message message = new Message(sender, content, Calendar.getInstance().getTime(), false);

                        FirebaseFirestore.getInstance()
                                .collection("directMessages/" + identifier + "/messages")
                                .add(message)
                                .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                                    @Override
                                    public void onSuccess(DocumentReference documentReference) {
                                        Log.d("DM", "Message Sent");
                                        holder1.sendContent.setText("");
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("DM", "Failed to send message", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                });
                break;
            default:
                if (!isLoaded) {
                    break;
                }
                onBindViewHolder0((MessageViewHolder) holder);
        }
    }

    public void onBindViewHolder0(@NonNull MessageViewHolder holder) {
        holder.imageCardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (messages.get(holder.getAdapterPosition() - 1).getSender().equals(MainActivity.username)) {
                    onUserClicked.OnChangeToProfile(null, 0, true);
                } else {
                    checkUserStatus(messages.get(holder.getAdapterPosition() - 1).getSender());
                }
            }
        });

        holder.delete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!messages.get(holder.getAdapterPosition() - 1).getSender().equals(MainActivity.username)) {
                    return;
                }
                Popup popup = new Popup(MainActivity.fragmentContainer, R.layout.delete_message_popup);
                View view = popup.getPopupView();
                Button yes = view.findViewById(R.id.message_popup_yes);
                Button cancel = view.findViewById(R.id.message_popup_cancel);
                int temp = holder.getAdapterPosition() - 1;

                yes.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        FirebaseFirestore.getInstance()
                                .collection("directMessages/" + identifier + "/messages")
                                .orderBy("date", Query.Direction.DESCENDING)
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                    @Override
                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                        DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(temp);
                                        deleteMessage(doc.getId(), popup);
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("DM", "Failed to retrieve message to delete", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                });

                cancel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        popup.closePopup();
                    }
                });
                popup.showPopup();
            }
        });

        holder.edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!messages.get(holder.getAdapterPosition() - 1).getSender().equals(MainActivity.username)) {
                    return;
                }
                Popup popup = new Popup(MainActivity.fragmentContainer, R.layout.edit_message_popup);
                View view = popup.getPopupView();
                EditText editText = view.findViewById(R.id.message_popup_edit_text);
                Button save = view.findViewById(R.id.message_popup_save);
                Button cancel = view.findViewById(R.id.message_popup_cancel_edit);
                String message = messages.get(holder.getAdapterPosition() - 1).getContent();
                int temp = holder.getAdapterPosition() - 1;
                editText.setText(message);

                save.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (Strings.isEmptyOrWhitespace(editText.getText().toString())) {
                            editText.setText("Please type something");
                            return;
                        }
                        if (editText.getText().toString().equals(message)) {
                            popup.closePopup();
                            return;
                        }
                        FirebaseFirestore.getInstance()
                                .collection("directMessages/" + identifier + "/messages")
                                .orderBy("date", Query.Direction.DESCENDING)
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                    @Override
                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                        DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(temp);
                                        saveMessage(doc.getId(), editText.getText().toString(), popup);
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("DM", "Failed to retrieve message to save", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });

                    }
                });

                cancel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        popup.closePopup();
                    }
                });
                popup.showPopup();
            }
        });

        String current = messages.get(holder.getAdapterPosition() - 1).getSender();
        holder.usernameView.setText(current);
        Date date = messages.get(holder.getAdapterPosition() - 1).getDate();
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        String formatted = df.format(date);
        holder.date.setText(formatted);
        holder.messageContent.setText(messages.get(holder.getAdapterPosition() - 1).getContent());
        if (messages.get(holder.getAdapterPosition() - 1).getIsEdited()) {
            holder.isEdited.setText("(Edited)");
        } else {
            holder.isEdited.setText("");
        }
        Bitmap bitmap = profilePictures.get(current);
        if (bitmap == null) {
            holder.imageView.setImageResource(R.drawable.profile_pic);
        } else {
            holder.imageView.setImageBitmap(bitmap);
        }
    }

    private void deleteMessage(String id, Popup popup) {
        FirebaseFirestore.getInstance()
                .document("directMessages/" + identifier + "/messages/" + id)
                .delete()
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d("DM", "Message Deleted");
                            popup.closePopup();
                        } else {
                            Log.d("DM", "Failed to delete message", task.getException());
                            MainActivity.errorPopup.showPopup();
                        }
                    }
                });
    }

    private void saveMessage(String id, String newMessage, Popup popup) {
        FirebaseFirestore.getInstance()
                .document("directMessages/" + identifier + "/messages/" + id)
                .update("content", newMessage, "isEdited", true)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Log.d("DM", "Message Edited");
                            popup.closePopup();
                        } else {
                            Log.d("DM", "Failed to edit message", task.getException());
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
            return messages.size() + 1;
        }
    }
}
