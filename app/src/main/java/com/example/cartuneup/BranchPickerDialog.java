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

import com.example.cartuneup.adapter.BranchAdapter;
import com.example.cartuneup.models.Branch;

import java.util.ArrayList;
import java.util.List;

public class BranchPickerDialog extends DialogFragment {
    private List<Branch> branches;
    private OnBranchSelectedListener listener;

    public static BranchPickerDialog newInstance(List<Branch> branches) {
        BranchPickerDialog dialog = new BranchPickerDialog();
        Bundle args = new Bundle();
        args.putSerializable("branches", new ArrayList<>(branches));
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            branches = (List<Branch>) getArguments().getSerializable("branches");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_branch_picker, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.branch_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        BranchAdapter adapter = new BranchAdapter(branches, branch -> {
            if (listener != null) listener.onBranchSelected(branch);
            dismiss();
        });
        recyclerView.setAdapter(adapter);
        return view;
    }

    public void setOnBranchSelectedListener(OnBranchSelectedListener listener) {
        this.listener = listener;
    }

    public interface OnBranchSelectedListener {
        void onBranchSelected(Branch branch);
    }
}