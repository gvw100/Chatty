package edu.harvard.cs50.chatty;

import java.util.ArrayList;

public class Invite {
    private String title;
    private String id;

    Invite(String title, String id) {
        this.title = title;
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getId() {
        return id;
    }
}
