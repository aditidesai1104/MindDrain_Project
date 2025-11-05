package com.example.minddrain;

public class UserModel {
    public String username;
    public String email;
    public String userId;

    public UserModel() {
        // Required for Firebase
    }

    public UserModel(String username, String email, String userId) {
        this.username = username;
        this.email = email;
        this.userId = userId;
    }
}

