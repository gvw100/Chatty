package edu.harvard.cs50.chatty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.google.android.gms.common.util.Strings;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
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

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link GroupChatListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class GroupChatListFragment extends Fragment implements FriendsPopupAdapter.OnFieldChanged {

    RecyclerView recyclerView;
    FloatingActionButton button;
    GroupChatListAdapter adapter;
    RecyclerView.LayoutManager layoutManager;
    LinearLayout addedUsersContainerView;
    Popup popup;
    public static Popup friendsPopup;
    public static Popup invitePopup;
    public static ArrayList<String> addedFriends;
    public static ArrayList<String> invitedUsers;
    public static ArrayList<String> filteredUsers;

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public GroupChatListFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment GroupChatList.
     */
    // TODO: Rename and change types and number of parameters
    public static GroupChatListFragment newInstance(String param1, String param2) {
        GroupChatListFragment fragment = new GroupChatListFragment();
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
        View view = inflater.inflate(R.layout.fragment_group_chat_list, container, false);
        recyclerView = view.findViewById(R.id.group_chat_list_recycler_view);
        button = view.findViewById(R.id.group_chat_list_add_group_chat_button);
        GroupChatListFragment context = this;
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                popup = new Popup(MainActivity.fragmentContainer, R.layout.create_group_chat_popup);
                View view1 = popup.getPopupView();
                EditText title = view1.findViewById(R.id.group_chat_list_popup_title_edit_text);
                Button addFriends = view1.findViewById(R.id.group_chat_list_popup_add_friends_button);
                EditText searchContent = view1.findViewById(R.id.group_chat_list_popup_search_edit_text);
                Button search = view1.findViewById(R.id.group_chat_list_popup_search_button);
                Button create = view1.findViewById(R.id.group_chat_list_popup_create_conversation_button);
                Button cancel = view1.findViewById(R.id.group_chat_list_popup_cancel);
                addedUsersContainerView = view1.findViewById(R.id.group_chat_list_popup_added_users_container_view);
                addedFriends = new ArrayList<>();
                addedFriends.add(MainActivity.username);
                invitedUsers = new ArrayList<>();
                filteredUsers = new ArrayList<>();
                addFriends.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        friendsPopup = new Popup(MainActivity.fragmentContainer, R.layout.group_chat_add_friends_popup);
                        View view2 = friendsPopup.getPopupView();
                        RecyclerView friendsRecyclerView = view2.findViewById(R.id.group_chat_list_popup_add_friends_recycler_view);
                        FriendsPopupAdapter friendsAdapter = new FriendsPopupAdapter(context);
                        RecyclerView.LayoutManager friendsLayoutManager = new LinearLayoutManager(getActivity());
                        friendsRecyclerView.setAdapter(friendsAdapter);
                        friendsRecyclerView.setLayoutManager(friendsLayoutManager);
                        friendsPopup.showPopup();
                    }
                });
                search.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String username = searchContent.getText().toString();

                        filteredUsers.clear();

                        FirebaseFirestore db = FirebaseFirestore.getInstance();

                        db.collection("users/" + MainActivity.username + "/friends")
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                                    @Override
                                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                                        ArrayList<String> exclude = new ArrayList<>();
                                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                                            exclude.add(doc.getString("username"));
                                        }
                                        exclude.addAll(invitedUsers);
                                        exclude.add(MainActivity.username);
                                        db.collection("users")
                                                .whereNotIn("username", exclude)
                                                .get()
                                                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                                                    @Override
                                                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                                                        if (task.isSuccessful()) {
                                                            for (DocumentSnapshot doc : task.getResult()) {
                                                                String current = doc.getString("username");
                                                                if (current == null) {
                                                                    continue;
                                                                }
                                                                for (int i = 0; (i + username.length()) <= current.length(); i++) {
                                                                    String sub = current.substring(i, i + username.length());
                                                                    if (!(sub.equalsIgnoreCase(username))) {
                                                                        continue;
                                                                    }
                                                                    filteredUsers.add(current);
                                                                    break;
                                                                }
                                                            }
                                                            invitePopup = new Popup(MainActivity.fragmentContainer, R.layout.invite_users_popup);
                                                            View view2 = invitePopup.getPopupView();
                                                            RecyclerView inviteRecyclerView = view2.findViewById(R.id.group_chat_list_popup_invite_users_recycler_view);
                                                            InviteUsersAdapter inviteAdapter = new InviteUsersAdapter();
                                                            RecyclerView.LayoutManager inviteLayoutManager = new LinearLayoutManager(getActivity());
                                                            inviteRecyclerView.setAdapter(inviteAdapter);
                                                            inviteRecyclerView.setLayoutManager(inviteLayoutManager);
                                                            invitePopup.showPopup();
                                                        } else {
                                                            Log.d("Group Chat List", "Error retrieving user documents", task.getException());
                                                            MainActivity.errorPopup.showPopup();
                                                        }
                                                    }
                                                });
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Group Chat List", "Error retrieving friends", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                    }
                });
                create.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (Strings.isEmptyOrWhitespace(title.getText().toString())) {
                            return;
                        }
                        DocumentReference groupChat = FirebaseFirestore.getInstance()
                                .collection("groupChats")
                                .document();
                        WriteBatch writeBatch = FirebaseFirestore.getInstance().batch();
                        GroupChatDocument groupChatDocument = new GroupChatDocument(title.getText().toString(), addedFriends);
                        writeBatch.set(groupChat, groupChatDocument);
                        for (String invited : invitedUsers) {
                            DocumentReference documentReference = FirebaseFirestore.getInstance()
                                    .collection("users/" + invited + "/invites")
                                    .document();
                            Map<String, String> map = new HashMap<>();
                            map.put("id", groupChat.getId());
                            writeBatch.set(documentReference, map);
                            DocumentReference documentReference1 = FirebaseFirestore.getInstance()
                                    .collection("groupChats/" + groupChat.getId() + "/invites")
                                    .document(invited);
                            Map<String, String> map1 = new HashMap<>();
                            map1.put("username", invited);
                            writeBatch.set(documentReference1, map1);
                        }
                        writeBatch.commit()
                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                    @Override
                                    public void onSuccess(Void aVoid) {
                                        popup.closePopup();
                                        adapter.reload();
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Create Group Chat", "Failed to create group chat", e);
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
        adapter = new GroupChatListAdapter(getActivity());
        layoutManager = new LinearLayoutManager(getActivity());
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(layoutManager);
        return view;
    }

    @Override
    public void onAddedUser() {
        if (this.addedUsersContainerView == null) {
            MainActivity.errorPopup.showPopup();
        } else {
            View view = LayoutInflater.from(getActivity())
                    .inflate(R.layout.create_group_chat_popup_added_users, addedUsersContainerView, false);
            ImageView imageView = view.findViewById(R.id.group_chat_list_popup_added_user_profile_image);
            TextView textView = view.findViewById(R.id.group_chat_list_popup_added_user_username);
            ImageView delete = view.findViewById(R.id.group_chat_list_popup_added_user_remove);
            String username = addedFriends.get(addedFriends.size() - 1);
            textView.setText(username);
            delete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (addedFriends.remove(username)) {
                        ((ViewGroup) view.getParent()).removeView(view);
                    } else {
                        Log.d("Create Group Chat", "Failed to remove added user");
                        MainActivity.errorPopup.showPopup();
                    }
                }
            });
            FirebaseFirestore.getInstance()
                    .document("users/" + username)
                    .get()
                    .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                        @Override
                        public void onSuccess(DocumentSnapshot documentSnapshot) {
                            if (documentSnapshot.getBoolean("isCustomImage")) {
                                FirebaseStorage firebaseStorage = FirebaseStorage.getInstance();
                                StorageReference storageReference = firebaseStorage.getReference();
                                StorageReference profilePicReference = storageReference.child(username + ".jpg");
                                final long GIGABYTE = 1024 * 1024 * 1000;
                                profilePicReference.getBytes(GIGABYTE).addOnSuccessListener(new OnSuccessListener<byte[]>() {
                                    @Override
                                    public void onSuccess(byte[] bytes) {
                                        Log.d("Create Group Chat", "Successfully downloaded profile pic");
                                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                        imageView.setImageBitmap(bitmap);
                                        addedUsersContainerView.addView(view);
                                    }
                                }).addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Create Group Chat", "Failed to download profile pic", e);
                                        MainActivity.errorPopup.showPopup();
                                    }
                                });
                            } else {
                                imageView.setImageResource(R.drawable.profile_pic);
                                addedUsersContainerView.addView(view);
                            }
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.d("Create Group Chat", "Failed to retrieve user document", e);
                            MainActivity.errorPopup.showPopup();
                        }
                    });
        }
    }
}