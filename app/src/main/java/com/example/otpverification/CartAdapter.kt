package com.example.otpverification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.CartItemWithMedicine
import com.google.android.material.button.MaterialButton
import java.util.Locale

class CartAdapter(
    private val currencyProvider: () -> String,
    private val onIncrease: (CartItemWithMedicine) -> Unit,
    private val onDecrease: (CartItemWithMedicine) -> Unit,
    private val onRemove: (CartItemWithMedicine) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    private var items: List<CartItemWithMedicine> = emptyList()

    fun submitList(newItems: List<CartItemWithMedicine>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.cartMedicineNameText)
        private val detailText: TextView = itemView.findViewById(R.id.cartMedicineDetailText)
        private val quantityText: TextView = itemView.findViewById(R.id.quantityText)
        private val lineTotalText: TextView = itemView.findViewById(R.id.lineTotalText)
        private val increaseButton: MaterialButton = itemView.findViewById(R.id.increaseButton)
        private val decreaseButton: MaterialButton = itemView.findViewById(R.id.decreaseButton)
        private val removeButton: MaterialButton = itemView.findViewById(R.id.removeButton)

        fun bind(item: CartItemWithMedicine) {
            nameText.text = item.medicine.name
            detailText.text = itemView.context.getString(
                R.string.cart_item_detail,
                item.medicine.category,
                item.medicine.dosage
            )
            quantityText.text = item.cartItem.quantity.toString()
            lineTotalText.text = String.format(Locale.US, "%s %.2f", currencyProvider(), item.lineTotal)

            increaseButton.setOnClickListener { onIncrease(item) }
            decreaseButton.setOnClickListener { onDecrease(item) }
            removeButton.setOnClickListener { onRemove(item) }
        }
    }
}
