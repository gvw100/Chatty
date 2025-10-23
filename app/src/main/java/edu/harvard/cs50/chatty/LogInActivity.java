package edu.harvard.cs50.chatty;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.common.base.Strings;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

public class LogInActivity extends AppCompatActivity {

    EditText username;
    EditText password;
    TextView apology;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log_in);

        username = findViewById(R.id.login_username);
        password = findViewById(R.id.login_password);
        apology = findViewById(R.id.login_apology);
        db = FirebaseFirestore.getInstance();

        if (getIntent().getBooleanExtra("justRegistered", false)) {
            apology.setText("Registered! Please Login.");
        }
    }

    public void login(View view) {
        String uname = username.getText().toString();
        String pass = password.getText().toString();
        if (Strings.isNullOrEmpty(uname) || Strings.isNullOrEmpty(pass)) {
            apology.setText("Missing Field(s)");
            clear();
            return;
        }
        if (uname.contains(" ") || pass.contains(" ")) {
            apology.setText("No whitespace please");
            clear();
            return;
        }
        db.collection("users")
                .whereEqualTo("username", uname)
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            Log.d("login", "successfully retrieved user information");
                            if (task.getResult().isEmpty()) {
                                apology.setText("Invalid username and/or password");
                                clear();
                                return;
                            }
                            String hash = null;
                            String salt = null;
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                hash = doc.get("hash").toString();
                                salt = doc.get("salt").toString();
                                break;
                            }
                            String hash1 = BCrypt.hashpw(pass, salt);
                            if (!hash.equals(hash1)) {
                                apology.setText("Invalid username and/or password");
                                clear();
                                return;
                            }
                            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
                            intent.putExtra("logged in", true);
                            intent.putExtra("username", uname);
                            startActivity(intent);
                        } else {
                            Log.d("login", "failed to retrieve user information");
                            apology.setText("Error logging in");
                            return;
                        }
                    }
                });
    }

    private void clear() {
        username.setText("");
        password.setText("");
    }

    public void toRegister(View view) {
        Intent intent = new Intent(getApplicationContext(), RegisterActivity.class);
        startActivity(intent);
    }

    @Override
    public void onBackPressed() {
        return;
    }
}