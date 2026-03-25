package com.example.cartuneup.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cartuneup.R;
import com.example.cartuneup.models.Branch;

import java.util.List;

public class BranchAdapter extends RecyclerView.Adapter<BranchAdapter.ViewHolder> {
    private List<Branch> branches;
    private OnBranchClickListener listener;

    public BranchAdapter(List<Branch> branches, OnBranchClickListener listener) {
        this.branches = branches;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_branch, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Branch branch = branches.get(position);
        holder.name.setText(branch.getName());
        holder.address.setText(branch.getAddress());
        holder.phone.setText(branch.getPhone());
        holder.workTime.setText(branch.getWorkStart() + " – " + branch.getWorkEnd());
        holder.itemView.setOnClickListener(v -> listener.onBranchClick(branch));
    }

    @Override
    public int getItemCount() {
        return branches.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, address, phone, workTime;

        ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.branch_name);
            address = itemView.findViewById(R.id.branch_address);
            phone = itemView.findViewById(R.id.branch_phone);
            workTime = itemView.findViewById(R.id.branch_work_time);
        }
    }

    public interface OnBranchClickListener {
        void onBranchClick(Branch branch);
    }
}
