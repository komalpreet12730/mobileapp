package com.example.projectapp.data;



import android.content.Context;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class UserRepository {
    private final UserDao userDao;
    private final Executor executor = Executors.newSingleThreadExecutor();

    public UserRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        userDao = db.userDao();
    }

    // Save user as the single logged-in user (marks others logged out)
    public void saveLoggedInUser(final UserEntity user) {
        // ensure timestamp and flag
        user.isLoggedIn = true;
        user.lastLoginTs = System.currentTimeMillis();

        executor.execute(() -> {
            userDao.logoutAll();               // mark other rows logged out
            userDao.insertOrUpdate(user);      // insert or replace
        });
    }

    // Get the currently logged-in user (callback executed on calling thread)
    public void getLoggedInUser(final RepoCallback<UserEntity> cb) {
        executor.execute(() -> {
            UserEntity u = userDao.getLoggedInUser();
            cb.onResult(u);
        });
    }

    // Logout (clears logged-in flag)
    public void logout(final Runnable onDone) {
        executor.execute(() -> {
            userDao.logoutAll();
            if (onDone != null) onDone.run();
        });
    }

    // Simple callback interface
    public interface RepoCallback<T> {
        void onResult(T result);
    }
}
