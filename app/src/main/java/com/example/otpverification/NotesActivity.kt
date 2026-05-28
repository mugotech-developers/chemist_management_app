package com.example.otpverification

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.NoteEntity
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class NotesActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var toolbar: Toolbar
    private lateinit var searchInput: TextInputEditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var addNoteFab: FloatingActionButton
    private lateinit var adapter: NotesAdapter
    private var currentQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notes)

        toolbar = findViewById(R.id.notesToolbar)
        searchInput = findViewById(R.id.noteSearchInput)
        recyclerView = findViewById(R.id.notesRecyclerView)
        emptyText = findViewById(R.id.emptyNotesText)
        addNoteFab = findViewById(R.id.addNoteFab)

        toolbar.setNavigationOnClickListener { finish() }

        adapter = NotesAdapter(
            canEdit = sessionManager.isAdmin(),
            onOpen = { note -> showNoteViewer(note) },
            onEdit = { note -> showNoteDialog(note) },
            onDelete = { note -> confirmDeleteNote(note) }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        searchInput.doAfterTextChanged {
            loadNotes(it?.toString().orEmpty())
        }

        addNoteFab.setOnClickListener {
            showNoteDialog()
        }

        addNoteFab.visibility = if (sessionManager.isAdmin()) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        loadNotes(searchInput.text?.toString().orEmpty())
    }

    private fun loadNotes(query: String) {
        lifecycleScope.launch {
            currentQuery = query.trim()
            val notes = repository.getNotes(currentQuery)
            adapter.submitList(notes)
            emptyText.visibility = if (notes.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showNoteDialog(existingNote: NoteEntity? = null) {
        if (!sessionManager.isAdmin()) {
            showInfoDialog(
                getString(R.string.admin_only_title),
                getString(R.string.notes_admin_only_message, SessionManager.ADMIN_EMAIL)
            )
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_note_form, null, false)
        val titleContainer = dialogView.findViewById<TextInputLayout>(R.id.noteTitleContainer)
        val contentContainer = dialogView.findViewById<TextInputLayout>(R.id.noteContentContainer)
        val titleInput = dialogView.findViewById<TextInputEditText>(R.id.noteTitleInput)
        val contentInput = dialogView.findViewById<TextInputEditText>(R.id.noteContentInput)

        titleInput.setText(existingNote?.title.orEmpty())
        contentInput.setText(existingNote?.content.orEmpty())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existingNote == null) R.string.add_note else R.string.edit_note)
            .setView(dialogView)
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(
                if (existingNote == null) R.string.save_note else R.string.update_note,
                null
            )
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val title = titleInput.text?.toString()?.trim().orEmpty()
                val content = contentInput.text?.toString()?.trim().orEmpty()

                titleContainer.error = null
                contentContainer.error = null

                if (title.isBlank() || content.isBlank()) {
                    val errorText = getString(R.string.note_validation_message)
                    if (title.isBlank()) titleContainer.error = errorText
                    if (content.isBlank()) contentContainer.error = errorText
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    val savedNote = repository.saveNote(
                        NoteEntity(
                            id = existingNote?.id ?: 0,
                            title = title,
                            content = content
                        )
                    )

                    showInfoDialog(
                        getString(
                            if (existingNote == null) R.string.note_saved_title else R.string.note_updated_title
                        ),
                        getString(
                            if (existingNote == null) R.string.note_saved_message else R.string.note_updated_message,
                            savedNote.title
                        )
                    )
                    loadNotes(currentQuery)
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun confirmDeleteNote(note: NoteEntity) {
        if (!sessionManager.isAdmin()) {
            showInfoDialog(
                getString(R.string.admin_only_title),
                getString(R.string.notes_admin_only_message, SessionManager.ADMIN_EMAIL)
            )
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_note_title)
            .setMessage(getString(R.string.delete_note_message, note.title))
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(R.string.delete_label) { _, _ ->
                lifecycleScope.launch {
                    val deleted = repository.deleteNote(note.id)
                    if (deleted) {
                        loadNotes(currentQuery)
                        showInfoDialog(
                            getString(R.string.close_label),
                            getString(R.string.note_deleted_success, note.title)
                        )
                    } else {
                        showInfoDialog(
                            getString(R.string.error_dialog_title),
                            getString(R.string.note_not_found_message)
                        )
                    }
                }
            }
            .show()
    }

    private fun showNoteViewer(note: NoteEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(note.title)
            .setMessage(note.content)
            .setPositiveButton(R.string.close_label, null)
            .show()
    }

    private fun showInfoDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.close_label, null)
            .show()
    }
}
