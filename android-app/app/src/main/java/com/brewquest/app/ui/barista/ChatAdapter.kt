package com.brewquest.app.ui.barista

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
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
                val chip = Chip(binding.root.context).apply {
                    text = cafe.name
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
