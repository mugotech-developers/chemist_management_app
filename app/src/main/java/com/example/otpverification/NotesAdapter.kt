package com.example.otpverification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.NoteEntity
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesAdapter(
    private val canEdit: Boolean,
    private val onOpen: (NoteEntity) -> Unit,
    private val onEdit: (NoteEntity) -> Unit,
    private val onDelete: (NoteEntity) -> Unit
) : RecyclerView.Adapter<NotesAdapter.NoteViewHolder>() {

    private val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    private var items: List<NoteEntity> = emptyList()

    fun submitList(newItems: List<NoteEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleText: TextView = itemView.findViewById(R.id.noteTitleText)
        private val previewText: TextView = itemView.findViewById(R.id.notePreviewText)
        private val updatedText: TextView = itemView.findViewById(R.id.noteUpdatedText)
        private val editButton: MaterialButton = itemView.findViewById(R.id.editNoteButton)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.deleteNoteButton)

        fun bind(item: NoteEntity) {
            titleText.text = item.title
            previewText.text = item.content
            updatedText.text = itemView.context.getString(
                R.string.note_updated_at,
                formatter.format(Date(item.updatedAt))
            )
            itemView.setOnClickListener { onOpen(item) }
            editButton.visibility = if (canEdit) View.VISIBLE else View.GONE
            deleteButton.visibility = if (canEdit) View.VISIBLE else View.GONE
            editButton.setOnClickListener { onEdit(item) }
            deleteButton.setOnClickListener { onDelete(item) }
        }
    }
}
