package com.brewquest.app.ui.passport

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brewquest.app.R
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.databinding.ItemStampBinding

class StampGridAdapter(
    private val onStampClick: (Cafe) -> Unit
) : ListAdapter<StampGridItem, StampGridAdapter.StampViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StampViewHolder {
        val binding = ItemStampBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StampViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StampViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StampViewHolder(
        private val binding: ItemStampBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StampGridItem) {
            binding.tvStampCafeName.text = item.cafe.name
            binding.tvStampCity.text = item.cafe.city
            binding.ivStamp.setImageResource(
                if (item.isUnlocked) R.drawable.ic_stamp_unlocked else R.drawable.ic_stamp_locked
            )
            binding.tvStampMeta.text = if (item.isUnlocked) {
                item.stamp?.tastingNote?.takeIf { it.isNotBlank() } ?: "Unlocked"
            } else {
                "Locked (200m)"
            }
            binding.root.alpha = if (item.isUnlocked) 1.0f else 0.72f
            binding.root.setOnClickListener { onStampClick(item.cafe) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<StampGridItem>() {
            override fun areItemsTheSame(oldItem: StampGridItem, newItem: StampGridItem): Boolean =
                oldItem.cafe.id == newItem.cafe.id

            override fun areContentsTheSame(oldItem: StampGridItem, newItem: StampGridItem): Boolean =
                oldItem == newItem
        }
    }
}
