package com.example.otpverification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.AppUserEntity
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UsersAdapter(
    private val onEdit: (AppUserEntity) -> Unit,
    private val onDelete: (AppUserEntity) -> Unit
) : RecyclerView.Adapter<UsersAdapter.UserViewHolder>() {

    private val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    private var items: List<AppUserEntity> = emptyList()

    fun submitList(newItems: List<AppUserEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val emailText: TextView = itemView.findViewById(R.id.userEmailText)
        private val roleText: TextView = itemView.findViewById(R.id.userRoleText)
        private val seenText: TextView = itemView.findViewById(R.id.userLastSeenText)
        private val editButton: MaterialButton = itemView.findViewById(R.id.editUserButton)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.deleteUserButton)

        fun bind(item: AppUserEntity) {
            emailText.text = item.email
            roleText.text = item.roleLabel
            seenText.text = itemView.context.getString(
                R.string.user_last_seen,
                formatter.format(Date(item.lastSeenAt))
            )
            editButton.setOnClickListener { onEdit(item) }
            deleteButton.setOnClickListener { onDelete(item) }
        }
    }
}
