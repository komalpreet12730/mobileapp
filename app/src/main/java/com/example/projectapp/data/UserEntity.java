package com.example.projectapp.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class UserEntity {

    @PrimaryKey(autoGenerate = true)
    public int uid;

    public String staffId;      // Firebase UID or staff ID
    public String name;
    public String email;
    public String role;
    public String authToken;    // Firebase ID Token
    public long lastLoginTs;    // Timestamp of login
    public boolean isLoggedIn;  // Marks user as currently logged in
}
