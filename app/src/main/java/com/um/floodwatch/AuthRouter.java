package com.um.floodwatch;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/** FW-08: opens the right dashboard based on users/{userId}.role */
public final class AuthRouter {

    private AuthRouter() { }

    public static void openDashboard(Activity activity) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            open(activity, LoginActivity.class);
            return;
        }
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> open(activity,
                        "admin".equals(doc.getString("role"))
                                ? AdminDashboardActivity.class : MainActivity.class))
                .addOnFailureListener(e -> {
                    Toast.makeText(activity, e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                    FirebaseAuth.getInstance().signOut();
                    open(activity, LoginActivity.class);
                });
    }

    public static void logOut(Activity activity) {
        FirebaseAuth.getInstance().signOut();
        open(activity, LoginActivity.class);
    }

    private static void open(Activity activity, Class<?> screen) {
        Intent intent = new Intent(activity, screen);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }
}
