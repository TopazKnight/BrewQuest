package com.brewquest.app.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.R
import com.brewquest.app.databinding.ActivityMainBinding
import com.brewquest.app.ui.barista.AiBaristaFragment
import com.brewquest.app.ui.common.EdgeToEdgeHelper
import com.brewquest.app.ui.explore.ExploreFragment
import com.brewquest.app.ui.passport.PassportFragment
import com.brewquest.app.ui.quiz.TasteQuizActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, com.brewquest.app.ui.login.LoginActivity::class.java))
            finish()
            return
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.menu.add("Logout").apply {
            setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener { menuItem ->
                if (!menuItem.isEnabled) return@setOnMenuItemClickListener true
                menuItem.isEnabled = false
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        (application as BrewQuestApp).repository.clearAllLocalData()
                    }
                    runCatching {
                        androidx.credentials.CredentialManager.create(this@MainActivity)
                            .clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
                    }
                    startActivity(Intent(this@MainActivity, com.brewquest.app.ui.login.LoginActivity::class.java))
                    finish()
                }
                true
            }
        }

        EdgeToEdgeHelper.applySystemBarInsets(binding.appBar, applyTop = true, applyHorizontal = true)
        EdgeToEdgeHelper.applySystemBarInsets(binding.bottomNav, applyBottom = true, applyHorizontal = true)

        val app = application as BrewQuestApp
        if (!app.repository.hasCompletedQuiz() && savedInstanceState == null) {
            startActivity(Intent(this, TasteQuizActivity::class.java))
        }

        if (savedInstanceState == null) {
            switchTab(R.id.nav_explore)
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            switchTab(item.itemId)
            true
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        binding.toolbar.setTitle(titleResForTab(binding.bottomNav.selectedItemId))
    }

    private fun titleResForTab(itemId: Int): Int = when (itemId) {
        R.id.nav_barista -> R.string.barista_title
        R.id.nav_passport -> R.string.passport_title
        else -> R.string.explore_title
    }

    private fun switchTab(itemId: Int) {
        val (tag, fragmentFactory) = when (itemId) {
            R.id.nav_barista -> "barista" to { AiBaristaFragment() }
            R.id.nav_passport -> "passport" to { PassportFragment() }
            else -> "explore" to { ExploreFragment() }
        }

        binding.toolbar.setTitle(titleResForTab(itemId))
        val existing = supportFragmentManager.findFragmentByTag(tag)
        val tx = supportFragmentManager.beginTransaction()
        supportFragmentManager.fragments.forEach { current ->
            if (current != existing) tx.hide(current)
        }
        if (existing != null) {
            tx.show(existing)
        } else {
            val created: Fragment = fragmentFactory()
            tx.add(R.id.fragmentContainer, created, tag)
        }
        tx.commit()
    }
}
