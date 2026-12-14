package com.brewquest.app.ui.barista

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.brewquest.app.R
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.ChatMessage
import com.brewquest.app.databinding.ItemChatAiBinding
import com.brewquest.app.databinding.ItemChatUserBinding
import com.google.android.material.chip.Chip

class ChatAdapter(
    private val resolveCafe: (String) -> Cafe?,
    private val onCafeSelected: (Cafe) -> Unit,
    private val onReportClick: (ChatMessage) -> Unit
) : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF) {

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).isUser) VIEW_TYPE_USER else VIEW_TYPE_AI
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_USER) {
            UserViewHolder(ItemChatUserBinding.inflate(inflater, parent, false))
        } else {
            AiViewHolder(ItemChatAiBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is UserViewHolder -> holder.bind(item)
            is AiViewHolder -> holder.bind(item)
        }
    }

    inner class UserViewHolder(
        private val binding: ItemChatUserBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(msg: ChatMessage) {
            binding.tvUserMessage.text = msg.text
        }
    }

    inner class AiViewHolder(
        private val binding: ItemChatAiBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(msg: ChatMessage) {
            binding.tvAiReply.text = msg.text
            binding.tvOfflineBadge.isVisible = msg.isOfflineFallback

            val drink = msg.recommendedDrink
            if (!drink.isNullOrBlank()) {
                binding.tvRecommendedDrink.isVisible = true
                binding.tvRecommendedDrink.text = "Recommended Drink: $drink"
            } else {
                binding.tvRecommendedDrink.isVisible = false
            }

            binding.chipGroupMatchedCafes.removeAllViews()
            val matchedCafes = msg.matchedCafeIds.mapNotNull(resolveCafe)
            binding.chipGroupMatchedCafes.isVisible = matchedCafes.isNotEmpty()
            matchedCafes.forEach { cafe ->
                val ctx = binding.root.context
                val chip = Chip(ctx).apply {
                    text = "${cafe.name} • ${cafe.city}"
                    setChipIconResource(
                        if (cafe.matchaSpecialty) R.drawable.ic_matcha_cup else R.drawable.ic_coffee_cup
                    )
                    isChipIconVisible = true
                    chipBackgroundColor = ContextCompat.getColorStateList(ctx, R.color.bq_surface)
                    chipStrokeColor = ContextCompat.getColorStateList(ctx, R.color.bq_outline)
                    chipStrokeWidth = ctx.resources.getDimension(R.dimen.bq_stroke_hairline)
                    setTextColor(ContextCompat.getColor(ctx, R.color.bq_text_primary))
                    ensureAccessibleTouchTarget(ctx.resources.getDimensionPixelSize(R.dimen.bq_touch_min))
                    setOnClickListener { onCafeSelected(cafe) }
                }
                binding.chipGroupMatchedCafes.addView(chip)
            }

            binding.btnReportAi.isEnabled = !msg.isReported
            binding.btnReportAi.alpha = if (msg.isReported) 0.4f else 1.0f
            binding.btnReportAi.setOnClickListener {
                if (!msg.isReported) {
                    onReportClick(msg)
                }
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_AI = 2

        private val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean =
                oldItem == newItem
        }
    }
}
