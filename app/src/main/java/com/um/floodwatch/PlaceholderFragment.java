package com.um.floodwatch;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Temporary screen. Each tab owner replaces it with their own screen. */
public class PlaceholderFragment extends Fragment {

    private static final String ARG_TITLE = "title";

    public PlaceholderFragment() {
        super(R.layout.fragment_placeholder);
    }

    public static PlaceholderFragment newInstance(int titleRes) {
        PlaceholderFragment fragment = new PlaceholderFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TITLE, titleRes);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        TextView title = view.findViewById(R.id.placeholder_title);
        title.setText(requireArguments().getInt(ARG_TITLE));
    }
}
