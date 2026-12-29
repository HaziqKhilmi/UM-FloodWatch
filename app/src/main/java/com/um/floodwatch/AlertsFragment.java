package com.um.floodwatch;

import android.graphics.Color;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** FR4.3: history of verified incidents and official broadcasts. */
public class AlertsFragment extends Fragment {

    private ListenerRegistration listener;

    public AlertsFragment() {
        super(R.layout.fragment_alerts);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        View scroll = view.findViewById(R.id.alerts_scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            v.setPadding(0, insets.getInsets(WindowInsetsCompat.Type.systemBars()).top, 0, 0);
            return insets;
        });
        ViewCompat.requestApplyInsets(scroll);

        TextView empty = view.findViewById(R.id.alerts_empty);
        LinearLayout list = view.findViewById(R.id.alerts_list);
        listener = FirebaseFirestore.getInstance().collection("notifications")
                .addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) {
                        empty.setText("Could not load alerts");
                        return;
                    }
                    list.removeAllViews();
                    for (DocumentSnapshot doc : newestFirst(snapshot.getDocuments())) {
                        addCard(list, doc);
                    }
                    empty.setText("No active alerts");
                    empty.setVisibility(list.getChildCount() == 0 ? View.VISIBLE : View.GONE);
                });
    }

    /** Alerts the admin has not cleared, newest first. */
    static List<DocumentSnapshot> newestFirst(List<DocumentSnapshot> all) {
        List<DocumentSnapshot> active = new ArrayList<>();
        for (DocumentSnapshot doc : all) {
            if (Boolean.FALSE.equals(doc.getBoolean("active"))) continue;
            // skip incomplete entries, e.g. hand-made test documents
            if (doc.getString("title") == null || doc.getString("message") == null) continue;
            active.add(doc);
        }
        active.sort((a, b) -> date(b).compareTo(date(a)));
        return active;
    }

    private static Date date(DocumentSnapshot doc) {
        Date date = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return date == null ? new Date(0) : date;
    }

    private void addCard(ViewGroup list, DocumentSnapshot doc) {
        TextView card = new TextView(list.getContext());
        card.setText(doc.getString("title") + "\n" + doc.getString("message") + "\n"
                + DateUtils.getRelativeTimeSpanString(date(doc).getTime()));
        card.setTextColor(Color.WHITE);
        card.setTextSize(15);
        card.setBackgroundResource(R.drawable.bg_home_card);
        int pad = getResources().getDimensionPixelSize(R.dimen.spacing_16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = pad;
        list.addView(card, params);
    }

    @Override
    public void onDestroyView() {
        if (listener != null) listener.remove();
        super.onDestroyView();
    }
}
