package com.example.founditapp;


import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ItemAdapter
        extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    private final List<Item> items;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Item item);
    }

    public ItemAdapter(List<Item> items,
                       OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    // 1. Create a card from item_object.xml
    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater
                .from(parent.getContext())
                .inflate(R.layout.item_object, parent, false);

        return new ItemViewHolder(view);
    }

    // 2. Fill the card with item information
    @Override
    public void onBindViewHolder(
            @NonNull ItemViewHolder holder, int position) {

        Item item = items.get(position);

        holder.textName.setText(item.getName());
        holder.textDescription.setText(item.getDescription());
        holder.textLocation.setText(item.getLocation());
        holder.textStatus.setText(item.getStatus());


        if (item.getPhotoUri() != null &&
                !item.getPhotoUri().isEmpty()) {

            try {
                holder.imageItem.setImageURI(
                        Uri.parse(item.getPhotoUri())
                );
            } catch (Exception e) {
                holder.imageItem.setImageResource(
                        item.getImageResId()
                );
            }

        } else {
            holder.imageItem.setImageResource(
                    item.getImageResId()
            );
        }

        if (item.getStatus().equalsIgnoreCase("LOST")) {
            holder.textStatus.setTextColor(
                    Color.parseColor("#9C4545"));
        } else {
            holder.textStatus.setTextColor(
                    Color.parseColor("#347A5D"));
        }

        holder.itemView.setOnClickListener(v -> {
            listener.onItemClick(item);
        });
    }

    // 3. How many items do we have?
    @Override
    public int getItemCount() {
        return items.size();
    }

    // 4. Find the views inside one card
    public static class ItemViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imageItem;
        TextView textName;
        TextView textDescription;
        TextView textLocation;
        TextView textStatus;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);

            imageItem = itemView.findViewById(
                    R.id.imageItem);

            textName = itemView.findViewById(
                    R.id.textItemName);

            textDescription = itemView.findViewById(
                    R.id.textItemDescription);

            textLocation = itemView.findViewById(
                    R.id.textItemLocation);

            textStatus = itemView.findViewById(
                    R.id.textItemStatus);
        }
    }
}

