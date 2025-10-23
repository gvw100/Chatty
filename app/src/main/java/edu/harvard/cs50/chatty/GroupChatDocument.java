package edu.harvard.cs50.chatty;

import java.util.ArrayList;

public class GroupChatDocument {
    private String title;
    private ArrayList<String> members;

    GroupChatDocument(String title, ArrayList<String> members) {
        this.title = title;
        this.members = new ArrayList<>(members);
    }

    GroupChatDocument() {
    }

    public String getTitle() {
        return title;
    }

    public ArrayList<String> getMembers() {
        return members;
    }
}
