package com.brewquest.app.ui.explore

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.R
import com.brewquest.app.databinding.FragmentExploreBinding
import com.brewquest.app.ui.common.AppViewModelFactory
import com.brewquest.app.ui.detail.CafeDetailActivity

class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExploreViewModel by viewModels {
        AppViewModelFactory(requireActivity().application as BrewQuestApp)
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refresh()
    }

    private lateinit var adapter: CafeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = CafeAdapter { cafe ->
            val intent = Intent(requireContext(), CafeDetailActivity::class.java)
                .putExtra(CafeDetailActivity.EXTRA_CAFE, cafe)
            startActivity(intent)
        }
        binding.rvCafes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCafes.adapter = adapter

        binding.btnGrantLocation.setOnClickListener {
            requestForegroundLocation()
        }

        binding.chipGroupFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chipMatcha -> "Matcha"
                R.id.chipCoffee -> "Coffee"
                R.id.chipQuietWfc -> "Quiet WFC"
                R.id.chipGarden -> "Garden"
                R.id.chipBudget -> "Budget"
                else -> "All"
            }
            viewModel.setFilter(filter)
        }

        viewModel.hasLocationPermission.observe(viewLifecycleOwner) { granted ->
            binding.cardLocationBanner.isVisible = !granted
        }

        viewModel.items.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.tvEmptyExplore.isVisible = list.isEmpty()
        }

        if (viewModel.hasLocationPermission.value != true) {
            requestForegroundLocation()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            viewModel.refresh()
        }
    }

    private fun requestForegroundLocation() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
