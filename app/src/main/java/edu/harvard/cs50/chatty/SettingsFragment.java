package edu.harvard.cs50.chatty;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.common.base.Strings;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public SettingsFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment SettingsFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsFragment newInstance(String param1, String param2) {
        SettingsFragment fragment = new SettingsFragment();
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
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        Button passwordChange = view.findViewById(R.id.settings_change_password_button);
        TextView notifyUser = view.findViewById(R.id.settings_notify_user);
        passwordChange.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Popup popup = new Popup(MainActivity.fragmentContainer, R.layout.change_password_popup);
                final boolean[] isChanged = {false};
                popup.getPopupWindow().setOnDismissListener(new PopupWindow.OnDismissListener() {
                    @Override
                    public void onDismiss() {
                        if (isChanged[0]) {
                            notifyUser.setText("Successfully changed password!");
                        } else {
                            notifyUser.setText("");
                        }
                    }
                });
                View view1 = popup.getPopupView();
                EditText currentPassword = view1.findViewById(R.id.password_popup_old_password);
                EditText newPassword = view1.findViewById(R.id.password_popup_new_password);
                EditText confirmation = view1.findViewById(R.id.password_popup_confirmation);
                Button change = view1.findViewById(R.id.password_popup_change_password_button);
                Button cancel = view1.findViewById(R.id.password_popup_cancel_button);
                TextView apology = view1.findViewById(R.id.password_popup_apology);
                change.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String current = currentPassword.getText().toString();
                        String newPass = newPassword.getText().toString();
                        String confirm = confirmation.getText().toString();
                        if (Strings.isNullOrEmpty(current) || Strings.isNullOrEmpty(newPass) || Strings.isNullOrEmpty(confirm)) {
                            apology.setText("Missing Field(s)");
                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                            return;
                        }
                        if (current.contains(" ") || newPass.contains(" ") || confirm.contains(" ")) {
                            apology.setText("No Whitespace Please");
                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                            return;
                        }
                        if (!newPass.equals(confirm)) {
                            apology.setText("Passwords don't match");
                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                            return;
                        }
                        if (newPass.length() < 6) {
                            apology.setText("Password must be at least 6 characters long");
                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                            return;
                        }

                        int lower, upper, number, symbol;
                        lower = upper = number = symbol = 0;
                        for (Character c : newPass.toCharArray()) {
                            if (Character.isLowerCase(c)) {
                                ++lower;
                                continue;
                            }
                            if (Character.isUpperCase(c)) {
                                ++upper;
                                continue;
                            }
                            if (Character.isDigit(c)) {
                                ++number;
                                continue;
                            }
                            ++symbol;
                        }
                        if (lower < 1 || upper < 1 || number < 1 || symbol < 1) {
                            apology.setText("Password must contain at least 1 lowercase letter, 1 uppercase 1 letter, 1 number, and 1 symbol");
                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                            return;
                        }
                        FirebaseFirestore.getInstance()
                                .document("users/" + MainActivity.username)
                                .get()
                                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                                    @Override
                                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                                        String hash = documentSnapshot.getString("hash");
                                        String salt = documentSnapshot.getString("salt");
                                        String hash1 = BCrypt.hashpw(current, salt);
                                        if (!hash.equals(hash1)) {
                                            apology.setText("Invalid password. Please try again.");
                                            clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                                            return;
                                        } else {
                                            if (newPass.equals(current)) {
                                                apology.setText("New password is the same as the current");
                                                clear(new ArrayList<>(Arrays.asList(currentPassword, newPassword, confirmation)));
                                                return;
                                            }
                                            String newHash = BCrypt.hashpw(newPass, salt);
                                            FirebaseFirestore.getInstance()
                                                    .document("users/" + MainActivity.username)
                                                    .update("hash", newHash)
                                                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                                                        @Override
                                                        public void onSuccess(Void aVoid) {
                                                            isChanged[0] = true;
                                                            popup.closePopup();
                                                        }
                                                    })
                                                    .addOnFailureListener(new OnFailureListener() {
                                                        @Override
                                                        public void onFailure(@NonNull Exception e) {
                                                            Log.d("Change Password", "Failed to change password", e);
                                                            MainActivity.errorPopup.showPopup();
                                                        }
                                                    });
                                        }
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        Log.d("Change Password", "Failed to retrieve user document", e);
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
        return view;
    }

    private void clear(ArrayList<EditText> editTexts) {
        for (EditText editText : editTexts) {
            editText.setText("");
        }
    }
}