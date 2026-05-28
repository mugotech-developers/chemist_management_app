package com.example.otpverification

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.AppUserEntity
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class UsersActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var toolbar: Toolbar
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var addUserFab: FloatingActionButton
    private lateinit var adapter: UsersAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_users)

        toolbar = findViewById(R.id.usersToolbar)
        recyclerView = findViewById(R.id.usersRecyclerView)
        emptyText = findViewById(R.id.emptyUsersText)
        addUserFab = findViewById(R.id.addUserFab)

        toolbar.setNavigationOnClickListener { finish() }

        if (!sessionManager.isAdmin()) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.admin_only_title)
                .setMessage(getString(R.string.admin_only_message, SessionManager.ADMIN_EMAIL))
                .setPositiveButton(R.string.close_label) { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }

        adapter = UsersAdapter(
            onEdit = { user -> showUserDialog(user) },
            onDelete = { user -> confirmDeleteUser(user) }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        addUserFab.setOnClickListener {
            showUserDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        if (sessionManager.isAdmin()) {
            loadUsers()
        }
    }

    private fun loadUsers() {
        lifecycleScope.launch {
            val users = repository.getAllUsers()
            adapter.submitList(users)
            emptyText.visibility = if (users.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showUserDialog(existingUser: AppUserEntity? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_user_form, null, false)
        val emailContainer = dialogView.findViewById<TextInputLayout>(R.id.userEmailContainer)
        val emailInput = dialogView.findViewById<TextInputEditText>(R.id.userEmailInput)
        val roleInput = dialogView.findViewById<AutoCompleteTextView>(R.id.userRoleInput)
        val roleOptions = resources.getStringArray(R.array.user_role_options)

        roleInput.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, roleOptions)
        )

        emailInput.setText(existingUser?.email.orEmpty())
        roleInput.setText(existingUser?.roleLabel ?: getString(R.string.user_role_user), false)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existingUser == null) R.string.add_user else R.string.edit_user)
            .setView(dialogView)
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(
                if (existingUser == null) R.string.save_user else R.string.update_user,
                null
            )
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val email = emailInput.text?.toString()?.trim().orEmpty()
                val role = roleInput.text?.toString()?.trim().orEmpty()

                emailContainer.error = null
                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || role.isBlank()) {
                    emailContainer.error = getString(R.string.user_validation_message)
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    if (existingUser == null) {
                        val createdUser = repository.createUser(email, role)
                        showInfoDialog(
                            getString(R.string.user_saved_title),
                            getString(R.string.user_saved_message, createdUser.email)
                        )
                    } else {
                        val updatedUser = repository.updateUser(existingUser.email, email, role)
                        showInfoDialog(
                            getString(R.string.user_updated_title),
                            getString(R.string.user_updated_message, updatedUser.email)
                        )
                    }

                    loadUsers()
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun confirmDeleteUser(user: AppUserEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.user_deleted_title)
            .setMessage(getString(R.string.user_deleted_message, user.email))
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(R.string.delete_user) { _, _ ->
                lifecycleScope.launch {
                    repository.deleteUser(user.email)
                    loadUsers()
                    showInfoDialog(
                        getString(R.string.close_label),
                        getString(R.string.user_deleted_success, user.email)
                    )
                }
            }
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
