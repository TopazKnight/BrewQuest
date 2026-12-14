package com.brewquest.app.ui.explore

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.databinding.ItemCafeBinding
import com.brewquest.app.location.DistanceCalculator
import com.brewquest.app.ui.common.CafeImageMapper
import com.brewquest.app.ui.common.PriceTierFormatter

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
            val priceLabel = PriceTierFormatter.format(cafe.priceTier)
            binding.ivCafePhoto.setImageResource(CafeImageMapper.drawableFor(cafe.id))
            binding.tvCafeName.text = cafe.name
            binding.tvCafeCity.text = "${cafe.city} · $priceLabel · Wi-Fi ${cafe.wfcRating}"
            binding.tvStampedBadge.isVisible = item.isStamped

            binding.tvDistance.text = item.distanceMeters?.let {
                DistanceCalculator.formatDistance(it)
            } ?: ""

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
