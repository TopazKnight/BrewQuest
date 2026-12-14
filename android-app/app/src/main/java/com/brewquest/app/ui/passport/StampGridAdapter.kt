package com.brewquest.app.ui.passport

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brewquest.app.R
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.databinding.ItemStampBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            val ctx = binding.root.context
            binding.tvStampCafeName.text = item.cafe.name
            binding.tvStampCity.text = item.cafe.city
            binding.stampCardRoot.setCardBackgroundColor(
                ContextCompat.getColor(
                    ctx,
                    if (item.isUnlocked) R.color.bq_matcha_container else R.color.bq_surface
                )
            )
            binding.ivStamp.setImageResource(
                if (item.isUnlocked) R.drawable.ic_stamp_unlocked else R.drawable.ic_stamp_locked
            )

            val unlockedStamp = item.stamp
            if (unlockedStamp != null) {
                val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.US)
                binding.tvStampMeta.text = dateFmt.format(Date(unlockedStamp.unlockedAtMillis))
                binding.tvStampNote.isVisible = unlockedStamp.tastingNote.isNotBlank()
                binding.tvStampNote.text = unlockedStamp.tastingNote
            } else {
                binding.tvStampMeta.text = "Within 200m"
                binding.tvStampNote.isVisible = false
            }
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
