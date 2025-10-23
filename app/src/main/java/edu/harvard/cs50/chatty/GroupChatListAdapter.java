package edu.harvard.cs50.chatty;

import android.content.Context;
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
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.common.util.Strings;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;

public
class GroupChatListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    boolean isLoaded;
    public static ArrayList<GroupChat> groupChats;
    Context context;
    public static Popup friendsPopup;
    public static Popup invitePopup;

    public interface OnFragmentChange {
        void onToGroupChat(String id);
    }

    OnFragmentChange onFragmentChange;

    GroupChatListAdapter(Context context) {
        isLoaded = false;
        groupChats = new ArrayList<>();
        this.context = context;

        try {
            onFragmentChange = (OnFragmentChange) context;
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

    public static class GroupChatViewHolder extends RecyclerView.ViewHolder {
        CardView containerView;
        TextView groupName;
        Button rename;
        Button manageUsers;

        GroupChatViewHolder(View view) {
            super(view);
            containerView = view.findViewById(R.id.group_chat_list_card_view);
            groupName = view.findViewById(R.id.group_chat_list_name);
            rename = view.findViewById(R.id.group_chat_list_rename_button);
            manageUsers = view.findViewById(R.id.group_chat_list_add_people_button);
        }
    }

    private void load() {
        FirebaseFirestore.getInstance()
                .collection("groupChats")
                .whereArrayContains("members", MainActivity.username)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        groupChats.clear();
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            new GroupChatDocument();
                            GroupChatDocument groupChatDocument;
                            groupChatDocument = doc.toObject(GroupChatDocument.class);
                            String id = doc.getId();
                            groupChats.add(new GroupChat(groupChatDocument.getTitle(), id, groupChatDocument.getMembers()));
                        }
                        isLoaded = true;
                        notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to retrieve group chats", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    public void reload() {
        load();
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
                        .inflate(R.layout.group_chat_list_title, parent, false);
                return new TitleViewHolder(view);
            default:
                View view1 = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.group_chat_list_row, parent, false);
                return new GroupChatViewHolder(view1);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0:
                break;
            default:
                GroupChatViewHolder viewHolder = (GroupChatViewHolder) holder;
                viewHolder.groupName.setText(groupChats.get(viewHolder.getAdapterPosition() - 1).getTitle());

                viewHolder.containerView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onFragmentChange.onToGroupChat(groupChats.get(viewHolder.getAdapterPosition() - 1).getId());
                    }
                });

                viewHolder.rename.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Popup renamePopup = new Popup(MainActivity.fragmentContainer, R.layout.group_chat_list_rename_popup);
                        View view = renamePopup.getPopupView();
                        EditText newName = view.findViewById(R.id.group_chat_list_popup_rename_title_edit_text);
                        Button save = view.findViewById(R.id.group_chat_list_popup_rename_title_save_button);
                        Button cancel = view.findViewById(R.id.group_chat_list_popup_rename_title_cancel_button);
                        save.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (Strings.isEmptyOrWhitespace(newName.getText().toString())) {
                                    return;
                                }
                                FirebaseFirestore.getInstance()
                                        .document("groupChats/" + groupChats.get(holder.getAdapterPosition() - 1).getId())
                                        .update("title", newName.getText().toString())
                                        .addOnSuccessListener(new OnSuccessListener<Void>() {
                                            @Override
                                            public void onSuccess(Void aVoid) {
                                                renamePopup.closePopup();
                                                reload();
                                            }
                                        })
                                        .addOnFailureListener(new OnFailureListener() {
                                            @Override
                                            public void onFailure(@NonNull Exception e) {
                                                Log.d("Group Chat List", "Failed to rename group chat title", e);
                                                MainActivity.errorPopup.showPopup();
                                            }
                                        });
                            }
                        });
                        cancel.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                renamePopup.closePopup();
                            }
                        });
                        renamePopup.showPopup();
                    }
                });

                viewHolder.manageUsers.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Popup managePopup = new Popup(MainActivity.fragmentContainer, R.layout.group_chat_manage_users_popup);
                        View view = managePopup.getPopupView();
                        LinearLayout containerView = view.findViewById(R.id.group_chat_manage_users_member_container_view);
                        Button goBack = view.findViewById(R.id.group_chat_manage_users_go_back_button);
                        Button addFriends = view.findViewById(R.id.group_chat_manage_users_add_friends_button);
                        Button inviteUsers = view.findViewById(R.id.group_chat_manage_users_invite_users_button);
                        Button leaveGroup = view.findViewById(R.id.group_chat_manage_users_leave_group_button);
                        loadMembers(viewHolder, false, containerView, 0);
                        goBack.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                managePopup.closePopup();
                            }
                        });
                        addFriends.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                friendsPopup = new Popup(MainActivity.fragmentContainer, R.layout.group_chat_add_friends_popup);
                                friendsPopup.getPopupWindow().setOnDismissListener(new PopupWindow.OnDismissListener() {
                                    @Override
                                    public void onDismiss() {
                                        if (FriendsPopupAdapter0.isAdded) {
                                            loadMembers(viewHolder, true, containerView, 0);
                                        }
                                    }
                                });
                                View view = friendsPopup.getPopupView();
                                RecyclerView recyclerView = view.findViewById(R.id.group_chat_list_popup_add_friends_recycler_view);
                                FriendsPopupAdapter0 adapter0 = new FriendsPopupAdapter0(holder.getAdapterPosition() - 1, groupChats.get(holder.getAdapterPosition() - 1).getId());
                                RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(context);
                                recyclerView.setAdapter(adapter0);
                                recyclerView.setLayoutManager(layoutManager);
                                friendsPopup.showPopup();
                            }
                        });
                        inviteUsers.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                invitePopup = new Popup(MainActivity.fragmentContainer, R.layout.invite_users_popup);
                                View view1 = invitePopup.getPopupView();
                                RecyclerView recyclerView = view1.findViewById(R.id.group_chat_list_popup_invite_users_recycler_view);
                                InviteUsersAdapter0 adapter0 = new InviteUsersAdapter0(groupChats.get(holder.getAdapterPosition() - 1).getId(),
                                        groupChats.get(holder.getAdapterPosition() - 1).getMembers());
                                RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(context);
                                recyclerView.setAdapter(adapter0);
                                recyclerView.setLayoutManager(layoutManager);
                                invitePopup.showPopup();
                            }
                        });
                        leaveGroup.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Popup popup = new Popup(MainActivity.fragmentContainer, R.layout.leave_group_chat_confirmation);
                                View view1 = popup.getPopupView();
                                Button yes = view1.findViewById(R.id.leave_group_confirmation_yes);
                                Button cancel = view1.findViewById(R.id.leave_group_confirmation_cancel);
                                yes.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        String id = groupChats.get(holder.getAdapterPosition() - 1).getId();
                                        checkEmptyGroup(id, managePopup, holder, popup);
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
                        managePopup.showPopup();
                    }
                });
        }
    }

    private void checkEmptyGroup(String id, Popup managePopup, RecyclerView.ViewHolder holder, Popup popup) {
        FirebaseFirestore.getInstance()
                .document("groupChats/" + id)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        GroupChatDocument groupChatDocument = documentSnapshot.toObject(GroupChatDocument.class);
                        if (groupChatDocument.getMembers().size() == 1) {
                            ArrayList<DocumentReference> toDelete = new ArrayList<>();
                            toDelete.add(FirebaseFirestore.getInstance()
                                    .document("groupChats/" + id));
                            FirebaseFirestore.getInstance()
                                    .collection("groupChats/" + id + "/messages")
                                    .get()
                                    .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                        @Override
                                        public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                            for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                                toDelete.add(FirebaseFirestore.getInstance()
                                                        .document("groupChats/" + id + "/messages/" + doc.getId()));
                                            }
                                            FirebaseFirestore.getInstance()
                                                    .collection("groupChats/" + id + "/invites")
                                                    .get()
                                                    .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                                        @Override
                                                        public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                                            ArrayList<String> usersInvited = new ArrayList<>();
                                                            for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                                                toDelete.add(FirebaseFirestore.getInstance()
                                                                        .document("groupChats/" + id + "/invites/" + doc.getId()));
                                                                usersInvited.add(doc.getString("username"));
                                                            }
                                                            deleteGroupChat(toDelete, usersInvited, id, 0, managePopup, holder, popup);
                                                        }
                                                    })
                                                    .addOnFailureListener(new OnFailureListener() {
                                                        @Override
                                                        public void onFailure(@NonNull Exception e) {
                                                            Log.d("Group Chat List", "Failed to retrieve invites", e);
                                                            MainActivity.errorPopup.showPopup();
                                                        }
                                                    });
                                        }
                                    })
                                    .addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            Log.d("Group Chat List", "Failed to retrieve messages", e);
                                            MainActivity.errorPopup.showPopup();
                                        }
                                    });
                        } else {
                            FirebaseFirestore.getInstance()
                                    .document("groupChats/" + id)
                                    .update("members", FieldValue.arrayRemove(MainActivity.username))
                                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                                        @Override
                                        public void onSuccess(Void aVoid) {
                                            managePopup.closePopup();
                                            groupChats.remove(holder.getAdapterPosition() - 1);
                                            popup.closePopup();
                                            notifyItemRemoved(holder.getAdapterPosition());
                                        }
                                    })
                                    .addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            Log.d("Group Chat List", "Failed to leave group chat", e);
                                            MainActivity.errorPopup.showPopup();
                                        }
                                    });
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to retrieve group chat", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void deleteGroupChat(ArrayList<DocumentReference> documentReferences, ArrayList<String> usersInvited, String id, int index, Popup managePopup, RecyclerView.ViewHolder holder, Popup popup) {
        if (!(index < usersInvited.size())) {
            deleteContinued(documentReferences, managePopup, holder, popup);
            return;
        }
        String userInvited = usersInvited.get(index);
        FirebaseFirestore.getInstance()
                .collection("users/" + userInvited + "/invites")
                .whereEqualTo("id", id)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            documentReferences.add(FirebaseFirestore.getInstance()
                                    .document("users/" + userInvited + "/invites/" + doc.getId()));
                        }
                        deleteGroupChat(documentReferences, usersInvited, id, index + 1, managePopup, holder, popup);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to retrieve invites", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void deleteContinued(ArrayList<DocumentReference> documentReferences, Popup managePopup, RecyclerView.ViewHolder holder, Popup popup) {
        WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
        for (DocumentReference toDelete : documentReferences) {
            writeBatch.delete(toDelete);
        }
        writeBatch.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        managePopup.closePopup();
                        groupChats.remove(holder.getAdapterPosition() - 1);
                        popup.closePopup();
                        notifyItemRemoved(holder.getAdapterPosition());
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to delete group chat", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    private void loadMembers(GroupChatViewHolder holder, boolean isReload, LinearLayout containerView, int index) {
        GroupChat groupChat = groupChats.get(holder.getAdapterPosition() - 1);
        if (isReload) {
            containerView.removeViewsInLayout(2, containerView.getChildCount() - 2);
        }
        String member = groupChat.getMembers().get(index);
        View view = LayoutInflater.from(context)
                .inflate(R.layout.create_group_chat_popup_added_users, containerView, false);
        ImageView profilePicture = view.findViewById(R.id.group_chat_list_popup_added_user_profile_image);
        TextView username = view.findViewById(R.id.group_chat_list_popup_added_user_username);
        ImageView remove = view.findViewById(R.id.group_chat_list_popup_added_user_remove);
        if (!member.equals(MainActivity.username)) {
            remove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Popup popup = new Popup(MainActivity.fragmentContainer, R.layout.remove_user_confirmation_popup);
                    View view1 = popup.getPopupView();
                    Button yes = view1.findViewById(R.id.remove_user_confirmation_yes);
                    Button cancel = view1.findViewById(R.id.remove_user_confirmation_cancel);
                    yes.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            FirebaseFirestore.getInstance()
                                    .document("groupChats/" + groupChat.getId())
                                    .update("members", FieldValue.arrayRemove(member))
                                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                                        @Override
                                        public void onSuccess(Void aVoid) {
                                            containerView.removeView(view);
                                            groupChat.removeMembers(member);
                                            popup.closePopup();
                                        }
                                    })
                                    .addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            Log.d("Group Chat List", "Failed to remove user from group chat", e);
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
        } else {
            ((ViewManager) remove.getParent()).removeView(remove);
        }
        username.setText(member);
        FirebaseFirestore.getInstance()
                .document("users/" + member)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (documentSnapshot.getBoolean("isCustomImage")) {
                            FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                            StorageReference storageReference = firebaseStorage.getReference();
                            StorageReference profilePicReference = storageReference.child(member + ".jpg");
                            final long GIGABYTE = 1024 * 1024 * 1000;
                            profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                @Override
                                public void onSuccess(byte[] bytes) {
                                    Log.d("Invite Users Popup", "Successfully downloaded profile pic");
                                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                    profilePicture.setImageBitmap(bitmap);
                                    if (index + 1 < groupChat.getMembers().size()) {
                                        containerView.addView(view);
                                        loadMembers(holder, false, containerView, index + 1);
                                    } else {
                                        containerView.addView(view);
                                    }
                                }
                            }).addOnFailureListener(new OnFailureListener() {
                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    Log.d("Invite Users Popup", "Failed to download profile pic", e);
                                    MainActivity.errorPopup.showPopup();
                                }
                            });
                        } else {
                            profilePicture.setImageResource(R.drawable.profile_pic);
                            if (index + 1 < groupChat.getMembers().size()) {
                                containerView.addView(view);
                                loadMembers(holder, false, containerView, index + 1);
                            } else {
                                containerView.addView(view);
                            }
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.d("Group Chat List", "Failed to retrieve user data", e);
                        MainActivity.errorPopup.showPopup();
                    }
                });
    }

    @Override
    public int getItemCount() {
        if (!isLoaded) {
            return 1;
        } else {
            return groupChats.size() + 1;
        }
    }
}
