package com.brewquest.app.ui.explore

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brewquest.app.R
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.databinding.ItemCafeBinding
import com.brewquest.app.location.DistanceCalculator

class CafeAdapter(
    private val onCafeClick: (Cafe) -> Unit
) : ListAdapter<CafeListItem, CafeAdapter.CafeViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CafeViewHolder {
        val binding = ItemCafeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CafeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CafeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CafeViewHolder(
        private val binding: ItemCafeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CafeListItem) {
            val cafe = item.cafe
            binding.tvCafeName.text = cafe.name
            binding.tvCafeCity.text = cafe.city
            binding.tvSignature.text = cafe.signaturePairing
            binding.tvVibeSummary.text = cafe.vibeTags.joinToString(" • ")
            val priceSymbols = "Rp".repeat(cafe.priceTier.coerceIn(1, 3))
            binding.tvWfcBadge.text = "WFC ${cafe.wfcRating} • $priceSymbols"

            binding.tvDistance.text = item.distanceMeters?.let {
                DistanceCalculator.formatDistance(it)
            } ?: "—"

            binding.ivTypeIcon.setImageResource(
                if (cafe.matchaSpecialty) R.drawable.ic_matcha_cup else R.drawable.ic_coffee_cup
            )

            binding.root.setOnClickListener { onCafeClick(cafe) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CafeListItem>() {
            override fun areItemsTheSame(oldItem: CafeListItem, newItem: CafeListItem): Boolean =
                oldItem.cafe.id == newItem.cafe.id

            override fun areContentsTheSame(oldItem: CafeListItem, newItem: CafeListItem): Boolean =
                oldItem == newItem
        }
    }
}
