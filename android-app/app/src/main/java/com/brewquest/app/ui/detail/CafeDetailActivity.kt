package com.brewquest.app.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.R
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.databinding.ActivityCafeDetailBinding
import com.brewquest.app.databinding.DialogCheckinNoteBinding
import com.brewquest.app.location.DistanceCalculator
import com.brewquest.app.ui.common.AppViewModelFactory
import com.brewquest.app.ui.common.CafeImageMapper
import com.brewquest.app.ui.common.EdgeToEdgeHelper
import com.brewquest.app.ui.common.PriceTierFormatter
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class CafeDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCafeDetailBinding
    private val viewModel: CafeDetailViewModel by viewModels {
        AppViewModelFactory(application as BrewQuestApp)
    }

    private lateinit var cafe: Cafe

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val extraCafe = IntentCompat.getParcelableExtra(intent, EXTRA_CAFE, Cafe::class.java)
        if (extraCafe == null) {
            finish()
            return
        }
        cafe = extraCafe

        binding = ActivityCafeDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applySystemBarInsets(binding.appBar, applyTop = true, applyHorizontal = true)
        EdgeToEdgeHelper.applySystemBarInsets(binding.detailActions, applyBottom = true, applyHorizontal = true)

        binding.toolbar.title = cafe.name
        binding.toolbar.setNavigationOnClickListener { finish() }

        bindCafeStaticDetails()
        observeViewModel()
        viewModel.loadCafeState(cafe)

        binding.btnOpenMaps.setOnClickListener { openInMaps() }
        binding.btnShareCafe.setOnClickListener { shareCafe() }
        binding.btnCheckIn.setOnClickListener { handleCheckInClick() }
    }

    private fun bindCafeStaticDetails() {
        binding.ivCafeHero.setImageResource(CafeImageMapper.drawableFor(cafe.id))
        binding.tvCafeName.text = cafe.name
        binding.tvCafeCity.text = cafe.city
        binding.tvAddress.text = cafe.address
        binding.tvSignaturePairing.text = cafe.signaturePairing
        binding.tvWfcRating.text = "${getString(R.string.detail_wfc_label)}: ${cafe.wfcRating}/5"
        val priceLabel = PriceTierFormatter.format(cafe.priceTier)
        binding.tvPriceTier.text = "${getString(R.string.detail_price_label)}: $priceLabel"
        binding.tvDescription.text = cafe.description

        binding.chipGroupTags.removeAllViews()
        cafe.vibeTags.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag
                isClickable = false
            }
            binding.chipGroupTags.addView(chip)
        }
    }

    private fun observeViewModel() {
        viewModel.distanceMeters.observe(this) { meters ->
            binding.tvDistance.text = meters?.let {
                "${DistanceCalculator.formatDistance(it)} away"
            } ?: getString(R.string.detail_distance_unknown)
        }

        viewModel.stamp.observe(this) { stamp ->
            if (stamp != null) {
                binding.ivStampBadge.setImageResource(R.drawable.ic_stamp_unlocked)
                binding.tvStampStatus.text = getString(R.string.detail_stamp_unlocked)
                binding.btnCheckIn.setText(R.string.detail_update_note)
                if (stamp.tastingNote.isNotBlank()) {
                    binding.tvTastingNote.isVisible = true
                    binding.tvTastingNote.text = "Note: ${stamp.tastingNote}"
                } else {
                    binding.tvTastingNote.isVisible = false
                }
            } else {
                binding.ivStampBadge.setImageResource(R.drawable.ic_stamp_locked)
                binding.tvStampStatus.text = getString(R.string.detail_stamp_locked)
                binding.btnCheckIn.setText(R.string.detail_check_in)
                binding.tvTastingNote.isVisible = false
            }
        }
    }

    private fun handleCheckInClick() {
        val eval = viewModel.evaluateCheckIn()
        if (!eval.canUnlock) {
            val msgRes = if (eval.distanceMeters == null) {
                R.string.detail_checkin_no_location
            } else {
                R.string.detail_checkin_too_far
            }
            Snackbar.make(binding.root, msgRes, Snackbar.LENGTH_LONG).show()
            return
        }

        val dialogBinding = DialogCheckinNoteBinding.inflate(layoutInflater)
        dialogBinding.etTastingNote.setText(viewModel.stamp.value?.tastingNote.orEmpty())

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.detail_checkin_dialog_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.detail_checkin_cancel, null)
            .setPositiveButton(R.string.detail_checkin_save) { _, _ ->
                val note = dialogBinding.etTastingNote.text?.toString().orEmpty()
                viewModel.unlockStamp(cafe, note)
                val feedback = if (eval.usedDemoOverride) {
                    "Stamp unlocked (Debug Demo Mode)!"
                } else {
                    "Stamp unlocked for ${cafe.name}!"
                }
                Snackbar.make(binding.root, feedback, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun openInMaps() {
        val label = Uri.encode(cafe.name)
        val geoUri = Uri.parse("geo:${cafe.latitude},${cafe.longitude}?q=${cafe.latitude},${cafe.longitude}($label)")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        if (geoIntent.resolveActivity(packageManager) != null) {
            startActivity(geoIntent)
            return
        }
        val webUri = Uri.parse("https://maps.google.com/?q=${cafe.latitude},${cafe.longitude}")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri)
        if (webIntent.resolveActivity(packageManager) != null) {
            startActivity(webIntent)
        } else {
            Snackbar.make(binding.root, R.string.detail_maps_unavailable, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun shareCafe() {
        val shareText = "Found ${cafe.name} in ${cafe.city} on BrewQuest! Try: ${cafe.signaturePairing}."
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.detail_share)))
    }

    companion object {
        const val EXTRA_CAFE = "extra_cafe"
    }
}
