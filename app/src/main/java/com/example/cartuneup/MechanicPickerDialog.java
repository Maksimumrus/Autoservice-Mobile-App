package com.example.cartuneup;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.support.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.cartuneup.adapter.MechanicAdapter;
import com.example.cartuneup.models.Mechanic;

import java.util.ArrayList;
import java.util.List;

public class MechanicPickerDialog extends DialogFragment {
    private List<Mechanic> mechanics;
    private OnMechanicSelectedListener listener;

    public static MechanicPickerDialog newInstance(List<Mechanic> mechanics) {
        MechanicPickerDialog dialog = new MechanicPickerDialog();
        Bundle args = new Bundle();
        args.putSerializable("mechanics", new ArrayList<>(mechanics));
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mechanics = (List<Mechanic>) getArguments().getSerializable("mechanics");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_mechanic_picker, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.mechanic_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        MechanicAdapter adapter = new MechanicAdapter(mechanics, mechanic -> {
            if (listener != null) listener.onMechanicSelected(mechanic);
            dismiss();
        });
        recyclerView.setAdapter(adapter);
        return view;
    }

    public void setOnMechanicSelectedListener(OnMechanicSelectedListener listener) {
        this.listener = listener;
    }

    public interface OnMechanicSelectedListener {
        void onMechanicSelected(Mechanic mechanic);
    }
}