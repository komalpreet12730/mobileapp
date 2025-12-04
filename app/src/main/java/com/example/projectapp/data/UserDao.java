package com.example.projectapp.data;



import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface UserDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(UserEntity user);

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    UserEntity getLoggedInUser();

    @Query("UPDATE users SET isLoggedIn = 0")
    void logoutAll();

    @Query("DELETE FROM users")
    void deleteAll();
}
