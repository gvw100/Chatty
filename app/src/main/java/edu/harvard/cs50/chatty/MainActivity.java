package edu.harvard.cs50.chatty;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.FrameLayout;

import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener,
        ProfileFragment.OnChangeFragmentListener, MainFragment.OnSearchListener, UserSearchAdapter.OnUserClicked,
        FriendsAdapter.OnFragmentChange, GroupChatListAdapter.OnFragmentChange {

    public static String username;
    private Toolbar toolbar;
    private DrawerLayout drawer;
    NavigationView navigationView;
    public static FrameLayout fragmentContainer;
    public static Popup errorPopup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (getIntent().getBooleanExtra("logged in", false)) {
            String uname = getIntent().getStringExtra("username");
            username = uname;
            getPreferences(Context.MODE_PRIVATE).edit().putBoolean("logged in", true).apply();
            getPreferences(Context.MODE_PRIVATE).edit().putString("username", uname).apply();
        }

        boolean is_logged_in = getPreferences(Context.MODE_PRIVATE).getBoolean("logged in", false);
        if (!is_logged_in) {
            Intent intent = new Intent(getApplicationContext(), LogInActivity.class);
            startActivity(intent);
        }

        username = getPreferences(Context.MODE_PRIVATE).getString("username", null);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawer = findViewById(R.id.main_drawer);
        navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawer, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();

        fragmentContainer = findViewById(R.id.fragment_container);

        errorPopup = new Popup(fragmentContainer, R.layout.error_popup);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                    new MainFragment()).commit();
            navigationView.setCheckedItem(R.id.home);
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        switch (item.getItemId()) {
            case R.id.home:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new MainFragment()).commit();
                break;
            case R.id.profile:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new ProfileFragment()).commit();
                break;
            case R.id.direct_message:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new MessageListFragment()).commit();
                break;
            case R.id.group_chat:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new GroupChatListFragment()).commit();
                break;
            case R.id.friends:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new FriendsFragment()).commit();
                break;
            case R.id.friend_request:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new FriendRequestFragment()).commit();
                break;
            case R.id.group_invites:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new InvitesFragment()).commit();
                break;
            case R.id.settings:
                getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                        new SettingsFragment()).commit();
                break;
            case R.id.logout:
                getPreferences(MODE_PRIVATE).edit().putBoolean("logged in", false).apply();
                getPreferences(MODE_PRIVATE).edit().putString("username", null).apply();
                username = null;
                Intent intent = new Intent(getApplicationContext(), LogInActivity.class);
                startActivity(intent);
                break;
            case R.id.exit:
                this.finishAffinity();
                break;
        }

        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            FragmentManager fm = getSupportFragmentManager();
            if (fm.getBackStackEntryCount() > 0) {
                Log.i("MainActivity", "popping backstack");
                fm.popBackStackImmediate();
            } else {
                Log.i("MainActivity", "nothing on backstack, calling super");
                super.onBackPressed();
            }
        }
    }

    @Override
    public void onChangeFragment(int position) {
        if (position == 1) {
            getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                    new EditProfileFragment()).commit();
        } else if (position == 2) {
            getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                    new ProfileFragment()).commit();
        }
    }

    @Override
    public void OnMainSearch(ArrayList<String> results, boolean[] image) {
        UserSearchFragment fragment = UserSearchFragment.newInstance(results, image);
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.addToBackStack(null);
        transaction.replace(R.id.fragment_container, fragment).commit();
    }

    @Override
    public void OnChangeToProfile(String username, int isFriend, boolean isMine) {
        if (isMine) {
            getSupportFragmentManager().beginTransaction().addToBackStack(null).replace(R.id.fragment_container,
                    new ProfileFragment()).commit();
        } else {
            UserProfileFragment fragment = UserProfileFragment.newInstance(username, isFriend);
            FragmentManager fragmentManager = getSupportFragmentManager();
            FragmentTransaction transaction = fragmentManager.beginTransaction();
            transaction.addToBackStack(null);
            transaction.replace(R.id.fragment_container, fragment).commit();
        }
    }

    @Override
    public void onToChat(String username) {
        MessageFragment fragment = MessageFragment.newInstance(username);
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.addToBackStack(null);
        transaction.replace(R.id.fragment_container, fragment).commit();
        navigationView.setCheckedItem(R.id.direct_message);
    }

    @Override
    public void onToGroupChat(String id) {
        GroupChatFragment fragment = GroupChatFragment.newInstance(id);
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.addToBackStack(null);
        transaction.replace(R.id.fragment_container, fragment).commit();
        navigationView.setCheckedItem(R.id.group_chat);
    }
}