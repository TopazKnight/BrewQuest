package com.brewquest.app.ui.barista

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.R
import com.brewquest.app.data.model.ChatMessage
import com.brewquest.app.databinding.FragmentAiBaristaBinding
import com.brewquest.app.ui.common.AppViewModelFactory
import com.brewquest.app.ui.detail.CafeDetailActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class AiBaristaFragment : Fragment() {

    private var _binding: FragmentAiBaristaBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AiBaristaViewModel by viewModels {
        AppViewModelFactory(requireActivity().application as BrewQuestApp)
    }

    private lateinit var adapter: ChatAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiBaristaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ChatAdapter(
            resolveCafe = { cafeId -> viewModel.findCafeById(cafeId) },
            onCafeSelected = { cafe ->
                startActivity(
                    Intent(requireContext(), CafeDetailActivity::class.java)
                        .putExtra(CafeDetailActivity.EXTRA_CAFE, cafe)
                )
            },
            onReportClick = { message -> showReportDialog(message) }
        )

        binding.rvChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.rvChat.adapter = adapter

        binding.chipQuick1.setOnClickListener { submitPrompt(getString(R.string.barista_quick_1)) }
        binding.chipQuick2.setOnClickListener { submitPrompt(getString(R.string.barista_quick_2)) }
        binding.chipQuick3.setOnClickListener { submitPrompt(getString(R.string.barista_quick_3)) }

        binding.btnSendPrompt.setOnClickListener {
            val text = binding.etPrompt.text?.toString().orEmpty()
            if (submitPrompt(text)) {
                binding.etPrompt.setText("")
            }
        }

        viewModel.messages.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list) {
                if (list.isNotEmpty()) {
                    binding.rvChat.scrollToPosition(list.lastIndex)
                }
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBarista.isVisible = loading
            binding.btnSendPrompt.isEnabled = !loading
        }

        viewModel.reportFeedback.observe(viewLifecycleOwner) { sentToServer ->
            if (sentToServer != null) {
                val msgRes = if (sentToServer) {
                    R.string.barista_report_sent
                } else {
                    R.string.barista_report_saved_offline
                }
                Snackbar.make(binding.root, msgRes, Snackbar.LENGTH_SHORT).show()
                viewModel.clearReportFeedback()
            }
        }
    }

    private fun submitPrompt(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            binding.tilPrompt.error = getString(R.string.barista_prompt_empty)
            return false
        }
        if (trimmed.length > 400) {
            binding.tilPrompt.error = getString(R.string.barista_prompt_too_long)
            return false
        }
        binding.tilPrompt.error = null
        viewModel.sendPrompt(trimmed)
        return true
    }

    private fun showReportDialog(message: ChatMessage) {
        val reasons = arrayOf("Inaccurate", "Inappropriate", "Spam")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.barista_report_dialog_title)
            .setItems(reasons) { _, which ->
                viewModel.reportMessage(message, reasons[which])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
