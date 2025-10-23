package edu.harvard.cs50.chatty;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.concurrent.Executor;

public class GroupInvitesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    ArrayList<Invite> invites;
    boolean isLoaded;
    public static ListenerRegistration listenerRegistration;

    GroupInvitesAdapter() {
        invites = new ArrayList<>();
        isLoaded = false;
        load();
    }

    public static class TitleViewHolder extends RecyclerView.ViewHolder {
        Button button;

        TitleViewHolder(View view) {
            super(view);
            button = view.findViewById(R.id.group_invites_ignore_all);
        }
    }

    public static class InvitesViewHolder extends RecyclerView.ViewHolder {
        TextView groupName;
        TextView accept;
        TextView decline;

        InvitesViewHolder(View view) {
            super(view);
            groupName = view.findViewById(R.id.group_invites_group_name);
            accept = view.findViewById(R.id.group_invites_accept);
            decline = view.findViewById(R.id.group_invites_decline);
        }
    }

    private void load() {
        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/invites")
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot value, @Nullable FirebaseFirestoreException error) {
                        if (error != null) {
                            Log.d("Group Invites", "Error listening to group invites collection", error);
                            MainActivity.errorPopup.showPopup();
                        } else {
                            if (!isLoaded) {
                                ArrayList<String> ids = new ArrayList<>();
                                if (value.getDocuments().isEmpty()) {
                                    isLoaded = true;
                                    return;
                                }
                                for (DocumentSnapshot doc : value.getDocuments()) {
                                    ids.add(doc.getString("id"));
                                }
                                retrieveTitles(ids, 0);
                            } else {
                                for (DocumentChange documentChange : value.getDocumentChanges()) {
                                    switch (documentChange.getType()) {
                                        case REMOVED:
                                            invites.remove(documentChange.getOldIndex());
                                            notifyItemRemoved(documentChange.getOldIndex() + 1);
                                            break;
                                        default:
                                            return;
                                    }
                                }
                            }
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
                        .inflate(R.layout.group_invites_title, parent, false);
                return new TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.group_invites_row, parent, false);
                return new InvitesViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                TitleViewHolder viewHolder = (TitleViewHolder) holder;
                viewHolder.button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!invites.isEmpty()) {
                            ignoreAll();
                        }
                    }
                });
                break;
            default:
                if (!isLoaded) {
                    return;
                }
                InvitesViewHolder viewHolder1 = (InvitesViewHolder) holder;
                viewHolder1.groupName.setText(invites.get(holder.getAdapterPosition() - 1).getTitle());
                viewHolder1.accept.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        accept(invites.get(holder.getAdapterPosition() - 1));
                    }
                });
                viewHolder1.decline.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        decline(invites.get(holder.getAdapterPosition() - 1));
                    }
                });
        }
    }

    private void ignoreAll() {
        ArrayList<DocumentReference> documentReferences = new ArrayList<>();
        for (Invite invite : invites) {
            documentReferences.add(FirebaseFirestore.getInstance()
                    .document("groupChats/" + invite.getId() + "/invites/" + MainActivity.username));
        }
        getIds(0, documentReferences);
    }

    private void getIds(int index, ArrayList<DocumentReference> documentReferences) {
        Invite invite = invites.get(index);
        FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/invites")
                .whereEqualTo("id", invite.getId())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            documentReferences.add(FirebaseFirestore.getInstance()
                                    .document("users/" + MainActivity.username + "/invites/" + doc.getId()));
                        }
                        if (index + 1 < invites.size()) {
                            getIds(index + 1, documentReferences);
                        } else {
                            WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
                            for (DocumentReference documentReference : documentReferences) {
                                writeBatch.delete(documentReference);
                            }
                            writeBatch.commit()
                                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                                        @Override
                                        public void onSuccess(Void aVoid) {
                                            return;
                                        }
                                    })
                                    .addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            Log.d("Group Invites", "Failed to ignore all invites", e);
                                            MainActivity.errorPopup.showPopup();
                                        }
                                    });
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Invites", "Failed to retrieve invite document", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void accept(Invite invite) {
        FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/invites")
                .whereEqualTo("id", invite.getId())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        String id = null;
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            id = doc.getId();
                        }
                        if (id == null) {
                            MainActivity.errorPopup.showPopup();
                            return;
                        }
                        WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
                        DocumentReference documentReference = FirebaseFirestore.getInstance()
                                .document("groupChats/" + invite.getId());
                        writeBatch.update(documentReference, "members", FieldValue.arrayUnion(MainActivity.username));
                        DocumentReference documentReference1 = documentReference
                                .collection("invites")
                                .document(MainActivity.username);
                        writeBatch.delete(documentReference1);
                        DocumentReference documentReference2 = FirebaseFirestore.getInstance()
                                .document("users/" + MainActivity.username + "/invites/" + id);
                        writeBatch.delete(documentReference2);
                        writeBatch.commit()
                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                    @Override
                                    public void onSuccess(Void aVoid) {
                                        return;
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Group Invites", "Failed to accept invite", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Invites", "Failed to retrieve invite document", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void decline(Invite invite) {
        FirebaseFirestore.getInstance()
                .collection("users/" + MainActivity.username + "/invites")
                .whereEqualTo("id", invite.getId())
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        String id = null;
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            id = doc.getId();
                        }
                        WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
                        DocumentReference documentReference = FirebaseFirestore.getInstance()
                                .document("groupChats/" + invite.getId() + "/invites/" + MainActivity.username);
                        writeBatch.delete(documentReference);
                        DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                                .document("users/" + MainActivity.username + "/invites/" + id);
                        writeBatch.delete(documentReference1);
                        writeBatch.commit()
                                .addOnCompleteListener(new OnCompleteListener<Void>() {
                                    @Override
                                    public void onComplete(@NonNull Task<Void> task) {
                                        if (!task.isSuccessful()) {
                                            Log.d("Group Invites", "Failed to decline invite", task.getException());
                                            MainActivity.errorPopup.showPopup();
                                        }
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Invites", "Failed to retrieve invite document", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    @Override
    public int getItemCount() {
        if (!isLoaded) {
            return 1;
        } else {
            return invites.size() + 1;
        }
    }

    private void retrieveTitles(ArrayList<String> ids, int index) {
        if (ids.size() == 0) {
            return;
        }
        String id = ids.get(index);
        FirebaseFirestore.getInstance()
                .document("groupChats/" + id)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        invites.add(new Invite(documentSnapshot.getString("title"), id));
                        if (index + 1 < ids.size()) {
                            retrieveTitles(ids, index + 1);
                        } else {
                            isLoaded = true;
                            notifyDataSetChanged();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Invites", "Failed to retrieve group chat", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }
}
