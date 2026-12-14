package com.brewquest.app.ui.quiz

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.R
import com.brewquest.app.databinding.ActivityTasteQuizBinding
import com.brewquest.app.ui.common.AppViewModelFactory
import com.brewquest.app.ui.common.EdgeToEdgeHelper
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

class TasteQuizActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasteQuizBinding
    private val viewModel: TasteQuizViewModel by viewModels {
        AppViewModelFactory(application as BrewQuestApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityTasteQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applySystemBarInsets(binding.appBar, applyTop = true, applyHorizontal = true)
        EdgeToEdgeHelper.applySystemBarInsets(binding.bottomBar, applyBottom = true, applyHorizontal = true, includeIme = true)

        prefillExistingProfile()

        binding.sliderSweetness.addOnChangeListener { _, value, _ ->
            binding.tvSweetnessValue.text = "${value.toInt()}%"
        }

        binding.btnSaveQuiz.setOnClickListener {
            validateAndSave()
        }
    }

    private fun prefillExistingProfile() {
        val existing = viewModel.loadExistingProfile()
        binding.sliderSweetness.value = existing.sweetnessLevel.coerceIn(0, 100).toFloat()
        binding.tvSweetnessValue.text = "${existing.sweetnessLevel}%"
        binding.etBudget.setText(existing.maxBudgetIdr.toString())

        val drinkChips = listOf(
            binding.chipDrinkMatcha,
            binding.chipDrinkHojicha,
            binding.chipDrinkPourOver,
            binding.chipDrinkEspresso
        )
        drinkChips.forEach { chip ->
            chip.isChecked = existing.preferredDrinks.any { it.equals(chip.text.toString(), ignoreCase = true) }
        }

        val vibeChips = listOf(
            binding.chipVibeWfc,
            binding.chipVibeGarden,
            binding.chipVibeSlowBar,
            binding.chipVibeAesthetic
        )
        vibeChips.forEach { chip ->
            if (chip.text.toString().equals(existing.vibePreference, ignoreCase = true)) {
                chip.isChecked = true
            }
        }
    }

    private fun validateAndSave() {
        val selectedDrinks = mutableListOf<String>()
        for (i in 0 until binding.chipGroupDrinks.childCount) {
            val chip = binding.chipGroupDrinks.getChildAt(i) as? Chip
            if (chip != null && chip.isChecked) {
                selectedDrinks.add(chip.text.toString())
            }
        }
        if (selectedDrinks.isEmpty()) {
            Snackbar.make(binding.root, R.string.quiz_error_drinks, Snackbar.LENGTH_SHORT).show()
            return
        }

        val budgetText = binding.etBudget.text?.toString()?.trim().orEmpty()
        val budget = budgetText.toIntOrNull()
        if (budget == null || budget < 15_000 || budget > 250_000) {
            binding.tilBudget.error = getString(R.string.quiz_error_budget)
            return
        }
        binding.tilBudget.error = null

        val checkedVibeId = binding.chipGroupVibe.checkedChipId
        val selectedVibe = findViewById<Chip>(checkedVibeId)?.text?.toString() ?: "Quiet WFC"

        viewModel.saveProfile(
            preferredDrinks = selectedDrinks,
            vibePreference = selectedVibe,
            sweetnessLevel = binding.sliderSweetness.value.toInt(),
            maxBudgetIdr = budget
        )
        setResult(RESULT_OK)
        finish()
    }
}
