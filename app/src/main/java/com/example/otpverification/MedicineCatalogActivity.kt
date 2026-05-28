package com.example.otpverification

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.FileProvider
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.MedicineEntity
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MedicineCatalogActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private val sessionManager by lazy { SessionManager(applicationContext) }
    private lateinit var toolbar: Toolbar
    private lateinit var searchInput: TextInputEditText
    private lateinit var exportPdfButton: MaterialButton
    private lateinit var cartFab: FloatingActionButton
    private lateinit var cartBadgeText: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var adapter: MedicineAdapter
    private var currentCurrency = "KES"
    private var currentPharmacyName = "MediStock KE"
    private var currentQuery = ""
    private var currentMedicines: List<MedicineEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_catalog)

        toolbar = findViewById(R.id.catalogToolbar)
        searchInput = findViewById(R.id.searchInput)
        exportPdfButton = findViewById(R.id.exportPdfButton)
        cartFab = findViewById(R.id.catalogCartFab)
        cartBadgeText = findViewById(R.id.catalogCartBadge)
        recyclerView = findViewById(R.id.medicineRecyclerView)
        emptyText = findViewById(R.id.emptyCatalogText)

        toolbar.setNavigationOnClickListener { finish() }

        adapter = MedicineAdapter(
            currencyProvider = { currentCurrency },
            onAddToCart = { medicine ->
                lifecycleScope.launch {
                    repository.addToCart(medicine.id)
                    updateCartBadge()
                    Snackbar.make(
                        recyclerView,
                        getString(R.string.added_to_cart_message, medicine.name),
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
            },
            onMoreInfo = { medicine ->
                showMedicineDetails(medicine)
            },
            onMedicineClick = { medicine ->
                showMedicineDetails(medicine)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        searchInput.doAfterTextChanged {
            loadMedicines(it?.toString().orEmpty())
        }

        exportPdfButton.setOnClickListener {
            exportCurrentMedicines()
        }

        cartFab.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadMedicines(searchInput.text?.toString().orEmpty())
    }

    private fun loadMedicines(query: String) {
        lifecycleScope.launch {
            repository.ensureInitialData()
            currentQuery = query.trim()
            val settings = repository.getSettings()
            currentCurrency = settings.currency
            currentPharmacyName = settings.pharmacyName
            val medicines = repository.getMedicines(query)
            currentMedicines = medicines
            adapter.submitList(medicines)
            emptyText.visibility = if (medicines.isEmpty()) View.VISIBLE else View.GONE
            updateCartBadge()
        }
    }

    private fun exportCurrentMedicines() {
        if (currentMedicines.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.export_empty_title)
                .setMessage(R.string.export_empty_message)
                .setPositiveButton(R.string.close_label, null)
                .show()
            return
        }

        val title = if (currentQuery.isBlank()) {
            getString(R.string.medicine_export_all_title)
        } else {
            getString(R.string.medicine_export_filtered_title, currentQuery.replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase() else char.toString()
            })
        }

        exportPdfButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    MedicinePdfExporter.export(
                        context = this@MedicineCatalogActivity,
                        title = title,
                        pharmacyName = currentPharmacyName,
                        currency = currentCurrency,
                        medicines = currentMedicines
                    )
                }

                val uri = FileProvider.getUriForFile(
                    this@MedicineCatalogActivity,
                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                    pdfFile
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, getString(R.string.export_success_message, pdfFile.name))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(Intent.createChooser(shareIntent, getString(R.string.export_share_title)))
            } catch (exception: Exception) {
                Snackbar.make(recyclerView, R.string.export_failed_message, Snackbar.LENGTH_LONG).show()
            } finally {
                exportPdfButton.isEnabled = true
            }
        }
    }

    private suspend fun updateCartBadge() {
        val cartCount = repository.getCartCount()
        if (cartCount <= 0) {
            cartBadgeText.visibility = View.GONE
            return
        }

        cartBadgeText.visibility = View.VISIBLE
        cartBadgeText.text = if (cartCount > 99) {
            getString(R.string.cart_badge_overflow)
        } else {
            cartCount.toString()
        }
    }

    private fun showMedicineDetails(medicine: MedicineEntity) {
        val detailMessage = buildString {
            appendLine(getString(R.string.medicine_detail_price, formatMoney(medicine.price)))
            appendLine(getString(R.string.medicine_detail_category, medicine.category))
            appendLine(getString(R.string.medicine_detail_dosage, medicine.dosage))
            appendLine(
                getString(
                    R.string.medicine_detail_prescription,
                    if (medicine.requiresPrescription) getString(R.string.required_label)
                    else getString(R.string.not_required_label)
                )
            )
            appendLine()
            append(medicine.description)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(medicine.name)
            .setMessage(detailMessage)
            .setPositiveButton(R.string.close_label, null)

        if (sessionManager.isAdmin()) {
            dialog.setNegativeButton(R.string.delete_label) { _, _ ->
                confirmDeleteMedicine(medicine)
            }
            dialog.setNeutralButton(R.string.edit_label) { _, _ ->
                openEditMedicine(medicine.id)
            }
        }

        dialog.show()
    }

    private fun openEditMedicine(medicineId: Int) {
        val intent = Intent(this, AddMedicineActivity::class.java).apply {
            putExtra(AddMedicineActivity.EXTRA_MEDICINE_ID, medicineId)
        }
        startActivity(intent)
    }

    private fun confirmDeleteMedicine(medicine: MedicineEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_medicine_title)
            .setMessage(getString(R.string.delete_medicine_message, medicine.name))
            .setNegativeButton(R.string.cancel_label, null)
            .setPositiveButton(R.string.delete_label) { _, _ ->
                lifecycleScope.launch {
                    val deleted = repository.deleteMedicine(medicine.id)
                    if (deleted) {
                        loadMedicines(searchInput.text?.toString().orEmpty())
                        Snackbar.make(
                            recyclerView,
                            getString(R.string.delete_medicine_success_message, medicine.name),
                            Snackbar.LENGTH_SHORT
                        ).show()
                    } else {
                        MaterialAlertDialogBuilder(this@MedicineCatalogActivity)
                            .setTitle(R.string.error_dialog_title)
                            .setMessage(R.string.medicine_not_found_message)
                            .setPositiveButton(R.string.close_label, null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%s %.2f", currentCurrency, value)
    }
}
