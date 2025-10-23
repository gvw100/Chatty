package edu.harvard.cs50.chatty;

import android.graphics.Bitmap;

import java.util.Calendar;
import java.util.Date;

public class Message {

    private String sender;
    private Date date;
    private String content;
    private boolean isEdited;

    Message(String sender, String content, Date date, boolean isEdited) {
        this.sender = sender;
        this.date = date;
        this.content = content;
        this.isEdited = isEdited;
    }

    public String getSender() {
        return sender;
    }

    public Date getDate() {
        return date;
    }

    public String getContent() {
        return content;
    }

    public Boolean getIsEdited() {
        return isEdited;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setIsEdited(boolean isEdited) {
        this.isEdited = isEdited;
    }
}
