package com.example.otpverification

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.PharmacyRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Locale

class CartActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }
    private lateinit var toolbar: Toolbar
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var itemCountText: TextView
    private lateinit var totalValueText: TextView
    private lateinit var checkoutButton: MaterialButton
    private lateinit var adapter: CartAdapter
    private var currentCurrency = "KES"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        toolbar = findViewById(R.id.cartToolbar)
        recyclerView = findViewById(R.id.cartRecyclerView)
        emptyText = findViewById(R.id.emptyCartText)
        itemCountText = findViewById(R.id.itemCountText)
        totalValueText = findViewById(R.id.totalValueText)
        checkoutButton = findViewById(R.id.checkoutButton)

        toolbar.setNavigationOnClickListener { finish() }

        adapter = CartAdapter(
            currencyProvider = { currentCurrency },
            onIncrease = { item ->
                lifecycleScope.launch {
                    repository.updateCartQuantity(item.medicine.id, item.cartItem.quantity + 1)
                    loadCart()
                }
            },
            onDecrease = { item ->
                lifecycleScope.launch {
                    repository.updateCartQuantity(item.medicine.id, item.cartItem.quantity - 1)
                    loadCart()
                }
            },
            onRemove = { item ->
                lifecycleScope.launch {
                    repository.removeFromCart(item.medicine.id)
                    loadCart()
                }
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        checkoutButton.setOnClickListener {
            lifecycleScope.launch {
                val total = repository.getCartTotal()
                if (total <= 0.0) {
                    MaterialAlertDialogBuilder(this@CartActivity)
                        .setTitle(R.string.cart_empty_title)
                        .setMessage(R.string.cart_empty_message)
                        .setPositiveButton(R.string.close_label, null)
                        .show()
                } else {
                    showCheckoutDialog(total)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadCart()
    }

    private fun loadCart() {
        lifecycleScope.launch {
            repository.ensureInitialData()
            currentCurrency = repository.getSettings().currency
            val items = repository.getCartItems()
            val totalItems = items.sumOf { it.cartItem.quantity }
            val total = items.sumOf { it.lineTotal }

            adapter.submitList(items)
            emptyText.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            itemCountText.text = getString(R.string.cart_items_count, totalItems)
            totalValueText.text = formatMoney(total)
        }
    }

    private fun showCheckoutDialog(total: Double) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.checkout_title)
            .setMessage(getString(R.string.checkout_message, formatMoney(total)))
            .setNegativeButton(R.string.close_label, null)
            .setPositiveButton(R.string.complete_payout) { _, _ ->
                lifecycleScope.launch {
                    repository.clearCart()
                    loadCart()
                }
            }
            .show()
    }

    private fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%s %.2f", currentCurrency, value)
    }
}
