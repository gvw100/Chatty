package edu.harvard.cs50.chatty;

import java.util.ArrayList;

public class GroupChat {
    private String title;
    private String id;
    private ArrayList<String> members;

    GroupChat(String title, String id, ArrayList<String> members) {
        this.title = title;
        this.id = id;
        this.members = new ArrayList<>(members);
    }

    public String getTitle() {
        return title;
    }

    public String getId() {
        return id;
    }

    public ArrayList<String> getMembers() {
        return members;
    }

    public void addMembers(String member) {
        members.add(member);
    }

    public void removeMembers(String member) {
        members.remove(member);
    }
}
