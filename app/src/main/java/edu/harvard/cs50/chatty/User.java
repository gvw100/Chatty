package edu.harvard.cs50.chatty;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class User {
    private String username;
    private String hash;
    private String salt;
    private String dateJoined;
    private String description;
    private Boolean isCustomImage;

    User(String username, String hash, String salt) {
        this.username = username;
        this.hash = hash;
        this.salt = salt;
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("E, MMM dd yyyy");
        this.dateJoined = LocalDate.now().format(dateTimeFormatter);
        this.description = "Hello World! This is my Chatty Profile Description";
        this.isCustomImage = false;
    }

    public String getUsername() {
        return username;
    }

    public String getHash() {
        return hash;
    }

    public String getSalt() {
        return salt;
    }

    public String getDateJoined() {
        return dateJoined;
    }

    public String getDescription() {
        return description;
    }

    public Boolean getIsCustomImage() {
        return isCustomImage;
    }
}
