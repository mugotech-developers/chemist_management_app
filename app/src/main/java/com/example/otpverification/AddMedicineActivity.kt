package com.example.otpverification

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.MedicineEntity
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class AddMedicineActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MEDICINE_ID = "extra_medicine_id"
    }

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }

    private lateinit var toolbar: Toolbar
    private lateinit var nameInput: TextInputEditText
    private lateinit var categoryInput: TextInputEditText
    private lateinit var dosageInput: TextInputEditText
    private lateinit var priceInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var prescriptionSwitch: SwitchMaterial
    private lateinit var saveButton: MaterialButton
    private var editingMedicineId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_medicine)

        toolbar = findViewById(R.id.addMedicineToolbar)
        nameInput = findViewById(R.id.medicineNameInput)
        categoryInput = findViewById(R.id.categoryInput)
        dosageInput = findViewById(R.id.dosageInput)
        priceInput = findViewById(R.id.priceInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        prescriptionSwitch = findViewById(R.id.prescriptionSwitch)
        saveButton = findViewById(R.id.saveMedicineButton)
        editingMedicineId = intent.getIntExtra(EXTRA_MEDICINE_ID, -1).takeIf { it != -1 }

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
        toolbar.title = getString(
            if (editingMedicineId == null) R.string.add_medicine_title else R.string.edit_medicine_title
        )
        saveButton.text = getString(
            if (editingMedicineId == null) R.string.save_medicine else R.string.update_medicine
        )

        saveButton.setOnClickListener {
            saveMedicine()
        }

        if (editingMedicineId != null) {
            loadMedicineForEditing(editingMedicineId!!)
        }
    }

    private fun loadMedicineForEditing(medicineId: Int) {
        lifecycleScope.launch {
            val medicine = repository.getMedicineById(medicineId)
            if (medicine == null) {
                showDialog(
                    getString(R.string.error_dialog_title),
                    getString(R.string.medicine_not_found_message)
                )
                finish()
                return@launch
            }

            nameInput.setText(medicine.name)
            categoryInput.setText(medicine.category)
            dosageInput.setText(medicine.dosage)
            priceInput.setText(medicine.price.toString())
            descriptionInput.setText(medicine.description)
            prescriptionSwitch.isChecked = medicine.requiresPrescription
        }
    }

    private fun saveMedicine() {
        val name = nameInput.text?.toString()?.trim().orEmpty()
        val category = categoryInput.text?.toString()?.trim().orEmpty()
        val dosage = dosageInput.text?.toString()?.trim().orEmpty()
        val price = priceInput.text?.toString()?.trim().orEmpty().toDoubleOrNull()
        val description = descriptionInput.text?.toString()?.trim().orEmpty()

        if (name.isBlank() || category.isBlank() || dosage.isBlank() || description.isBlank()) {
            showDialog(getString(R.string.error_dialog_title), getString(R.string.add_medicine_validation))
            return
        }

        if (price == null) {
            showDialog(getString(R.string.error_dialog_title), getString(R.string.add_medicine_invalid_price))
            return
        }

        lifecycleScope.launch {
            val medicineNameForMessage = name
            repository.saveMedicine(
                MedicineEntity(
                    id = editingMedicineId ?: 0,
                    name = name,
                    category = category,
                    dosage = dosage,
                    price = price,
                    stock = Int.MAX_VALUE,
                    description = description,
                    requiresPrescription = prescriptionSwitch.isChecked
                )
            )

            if (editingMedicineId == null) {
                clearForm()
                showDialog(
                    getString(R.string.add_medicine_success_title),
                    getString(R.string.add_medicine_success_message, medicineNameForMessage)
                )
            } else {
                MaterialAlertDialogBuilder(this@AddMedicineActivity)
                    .setTitle(R.string.edit_medicine_success_title)
                    .setMessage(getString(R.string.edit_medicine_success_message, medicineNameForMessage))
                    .setPositiveButton(R.string.close_label) { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
            }
        }
    }

    private fun clearForm() {
        nameInput.text = null
        categoryInput.text = null
        dosageInput.text = null
        priceInput.text = null
        descriptionInput.text = null
        prescriptionSwitch.isChecked = false
    }

    private fun showDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.close_label, null)
            .show()
    }
}
