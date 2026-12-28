package com.brewquest.app.ui.passport

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.BuildConfig
import com.brewquest.app.R
import com.brewquest.app.databinding.FragmentPassportBinding
import com.brewquest.app.ui.common.AppViewModelFactory
import com.brewquest.app.ui.detail.CafeDetailActivity
import com.brewquest.app.ui.quiz.TasteQuizActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class PassportFragment : Fragment() {

    private var _binding: FragmentPassportBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PassportViewModel by viewModels {
        AppViewModelFactory(requireActivity().application as BrewQuestApp)
    }

    private lateinit var adapter: StampGridAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPassportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = StampGridAdapter { cafe ->
            startActivity(
                Intent(requireContext(), CafeDetailActivity::class.java)
                    .putExtra(CafeDetailActivity.EXTRA_CAFE, cafe)
            )
        }
        binding.rvStamps.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvStamps.adapter = adapter

        // Play Store guard: Demo mode card is visible ONLY in debug builds
        binding.cardDebugDemo.isVisible = BuildConfig.DEBUG
        binding.switchDemoMode.setOnCheckedChangeListener { _, isChecked ->
            if (BuildConfig.DEBUG) {
                viewModel.setDemoModeEnabled(isChecked)
            }
        }

        binding.btnEditTaste.setOnClickListener {
            startActivity(Intent(requireContext(), TasteQuizActivity::class.java))
        }

        binding.btnShareMilestone.setOnClickListener {
            shareMilestone()
        }

        binding.btnExportLog.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val file = viewModel.exportVisitLogTxt()
                _binding?.let { currentBinding ->
                    Snackbar.make(currentBinding.root, "Saved visit log to ${file.name}", Snackbar.LENGTH_LONG).show()
                }
            }
        }

        binding.btnPrivacyPolicy.setOnClickListener {
            openPrivacyPolicy()
        }

        binding.btnClearLocalData.setOnClickListener {
            confirmClearData()
        }

        viewModel.stamps.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
        }

        viewModel.summary.observe(viewLifecycleOwner) { summary ->
            binding.tvPassportProgress.text = "${summary.unlockedCount} / ${summary.totalCount} collected"
            binding.tvPassportStreak.text = "${summary.streakDays}-day check-in streak"
            binding.progressPassport.max = summary.totalCount.coerceAtLeast(1)
            binding.progressPassport.progress = summary.unlockedCount
            binding.tvTasteSummary.text =
                "Taste: ${summary.tasteProfile.preferredDrinks.joinToString(", ")} • " +
                    "${summary.tasteProfile.vibePreference} • " +
                    "Sweetness ${summary.tasteProfile.sweetnessLevel}% • " +
                    "Max Rp ${summary.tasteProfile.maxBudgetIdr}"
            if (BuildConfig.DEBUG && binding.switchDemoMode.isChecked != summary.demoModeEnabled) {
                binding.switchDemoMode.isChecked = summary.demoModeEnabled
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun shareMilestone() {
        val summary = viewModel.summary.value ?: return
        val shareText = "I unlocked ${summary.unlockedCount}/${summary.totalCount} cafe & matcha stamps on BrewQuest " +
            "(Streak: ${summary.streakDays} day(s))!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.passport_share_milestone)))
    }

    private fun openPrivacyPolicy() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))
        if (intent.resolveActivity(requireContext().packageManager) != null) {
            startActivity(intent)
        } else {
            Snackbar.make(binding.root, R.string.passport_browser_unavailable, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun confirmClearData() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.passport_clear_confirm_title)
            .setMessage(R.string.passport_clear_confirm_msg)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.passport_clear_confirm_btn) { _, _ ->
                viewModel.clearAllLocalData()
                Snackbar.make(binding.root, R.string.passport_cleared, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
