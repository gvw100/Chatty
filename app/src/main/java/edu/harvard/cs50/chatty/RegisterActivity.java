package edu.harvard.cs50.chatty;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.common.base.Strings;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;

public class RegisterActivity extends AppCompatActivity {

    EditText username;
    EditText password;
    EditText confirmation;
    TextView apology;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        username = findViewById(R.id.register_username);
        password = findViewById(R.id.register_password);
        confirmation = findViewById(R.id.register_confirmation);
        apology = findViewById(R.id.register_apology);
        db = FirebaseFirestore.getInstance();
    }

    public void register(View view) {
        String uname = username.getText().toString();
        String pass = password.getText().toString();
        String confirm = confirmation.getText().toString();
        if (Strings.isNullOrEmpty(uname) || Strings.isNullOrEmpty(pass) || Strings.isNullOrEmpty(confirm)) {
            apology.setText("Missing Field(s)");
            clear();
            return;
        }
        if (uname.contains(" ") || pass.contains(" ") || confirm.contains(" ")) {
            apology.setText("No whitespace please");
            clear();
            return;
        }

        if (!(uname.length() >= 3)) {
            apology.setText("Username must be 3-13 characters long.");
            clear();
            return;
        }

        if (!pass.equals(confirm)) {
            apology.setText("Passwords don't match");
            clear();
            return;
        }
        if (pass.length() < 6) {
            apology.setText("Password must be at least 6 characters long");
            clear();
            return;
        }
        int lower, upper, number, symbol;
        lower = upper = number = symbol = 0;
        for (Character c : pass.toCharArray()) {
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
            clear();
            return;
        }

        DocumentReference docRef = db.document("users/" + uname);
        final boolean[] isRegistered = {false};

        db.runTransaction(new Transaction.Function<Void>() {
            @Nullable
            @Override
            public Void apply(@NonNull Transaction transaction) throws FirebaseFirestoreException {
                DocumentSnapshot documentSnapshot = transaction.get(docRef);
                if (documentSnapshot.exists()) {
                    isRegistered[0] = true;
                    apology.setText("Username already taken");
                    clear();
                    throw new FirebaseFirestoreException("Username already taken",
                            FirebaseFirestoreException.Code.ABORTED);
                } else {
                    String salt = BCrypt.gensalt();
                    String hash = BCrypt.hashpw(pass, salt);
                    User user = new User(uname, hash, salt);
                    transaction.set(docRef, user);
                    return null;
                }
            }
        }).addOnSuccessListener(new OnSuccessListener<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                Intent intent = new Intent(getApplicationContext(), LogInActivity.class);
                intent.putExtra("justRegistered", true);
                startActivity(intent);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                if (!isRegistered[0]) {
                    Log.d("Register", "Failed to register user", e);
                    apology.setText("Sorry, an error occurred. Please try again later");
                    clear();
                }
            }
        });
    }

    private void clear() {
        username.setText("");
        password.setText("");
        confirmation.setText("");
    }

    public void toLogin(View view) {
        Intent intent = new Intent(getApplicationContext(), LogInActivity.class);
        startActivity(intent);
    }

    @Override
    public void onBackPressed() {
        return;
    }
}