package com.um.floodwatch;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Handler;
import android.os.Looper;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable next = () -> {
        if (!getSharedPreferences("auth", MODE_PRIVATE).getBoolean("remember", false)) {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut();
        }
        AuthRouter.openDashboard(this); // goes to Login if signed out
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.postDelayed(next, 2300);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(next);
        super.onStop();
    }
}
