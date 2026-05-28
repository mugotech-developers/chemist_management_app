package com.example.otpverification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.otpverification.data.MedicineEntity
import com.google.android.material.button.MaterialButton
import java.util.Locale

class MedicineAdapter(
    private val currencyProvider: () -> String,
    private val onAddToCart: (MedicineEntity) -> Unit,
    private val onMoreInfo: (MedicineEntity) -> Unit,
    private val onMedicineClick: (MedicineEntity) -> Unit
) : RecyclerView.Adapter<MedicineAdapter.MedicineViewHolder>() {

    private var items: List<MedicineEntity> = emptyList()

    fun submitList(newItems: List<MedicineEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicineViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_medicine, parent, false)
        return MedicineViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicineViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class MedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.medicineNameText)
        private val categoryText: TextView = itemView.findViewById(R.id.medicineCategoryText)
        private val dosageText: TextView = itemView.findViewById(R.id.medicineDosageText)
        private val priceText: TextView = itemView.findViewById(R.id.medicinePriceText)
        private val addButton: MaterialButton = itemView.findViewById(R.id.addToCartButton)
        private val infoButton: MaterialButton = itemView.findViewById(R.id.moreInfoButton)

        fun bind(item: MedicineEntity) {
            nameText.text = item.name
            categoryText.text = item.category
            dosageText.text = item.dosage
            priceText.text = String.format(Locale.US, "%s %.2f", currencyProvider(), item.price)

            addButton.setOnClickListener { onAddToCart(item) }
            infoButton.setOnClickListener { onMoreInfo(item) }
            itemView.setOnClickListener { onMedicineClick(item) }
        }
    }
}
