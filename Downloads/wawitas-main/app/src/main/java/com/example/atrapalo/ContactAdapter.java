package com.example.atrapalo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.atrapalo.databinding.ItemContactBinding;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    private final List<String> contacts = new ArrayList<>();
    private String selectedPhone;
    private OnContactListener listener;

    public interface OnContactListener {
        void onContactSelected(String phone);
        void onContactDeleted(String phone);
    }

    public void setListener(OnContactListener listener) {
        this.listener = listener;
    }

    public void setContacts(List<String> contacts) {
        this.contacts.clear();
        this.contacts.addAll(contacts);
        notifyDataSetChanged();
    }

    public void setSelectedPhone(String phone) {
        String oldSelected = selectedPhone;
        selectedPhone = phone;
        int oldPos = contacts.indexOf(oldSelected);
        int newPos = contacts.indexOf(phone);
        if (oldPos >= 0) notifyItemChanged(oldPos);
        if (newPos >= 0) notifyItemChanged(newPos);
    }

    public String getSelectedPhone() {
        return selectedPhone;
    }

    public void addContact(String phone) {
        if (!contacts.contains(phone)) {
            contacts.add(phone);
            notifyItemInserted(contacts.size() - 1);
        }
    }

    public void removeContact(String phone) {
        int pos = contacts.indexOf(phone);
        if (pos >= 0) {
            contacts.remove(pos);
            notifyItemRemoved(pos);
            if (phone.equals(selectedPhone) && !contacts.isEmpty()) {
                selectedPhone = contacts.get(0);
                if (listener != null) listener.onContactSelected(selectedPhone);
            }
        }
    }

    public List<String> getContacts() {
        return new ArrayList<>(contacts);
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemContactBinding binding = ItemContactBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ContactViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        String phone = contacts.get(position);
        holder.bind(phone, phone.equals(selectedPhone));
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    class ContactViewHolder extends RecyclerView.ViewHolder {
        private final ItemContactBinding binding;

        ContactViewHolder(ItemContactBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(String phone, boolean selected) {
            String display = PeruPhoneUtils.formatForDisplay(phone);
            binding.tvPhone.setText(display.isEmpty() ? phone : display);
            binding.iconSelected.setVisibility(selected ? View.VISIBLE : View.GONE);
            binding.iconUnselected.setVisibility(selected ? View.GONE : View.VISIBLE);

            binding.getRoot().setOnClickListener(v -> {
                selectedPhone = phone;
                notifyDataSetChanged();
                if (listener != null) listener.onContactSelected(phone);
            });

            binding.btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onContactDeleted(phone);
            });
        }
    }
}
