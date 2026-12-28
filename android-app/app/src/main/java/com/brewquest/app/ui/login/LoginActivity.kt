package com.brewquest.app.ui.login

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.lifecycleScope
import com.brewquest.app.R
import com.brewquest.app.databinding.ActivityLoginBinding
import com.brewquest.app.ui.common.EdgeToEdgeHelper
import com.brewquest.app.ui.main.MainActivity
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.applySystemBarInsets(
            binding.loginRoot,
            applyTop = true,
            applyBottom = true,
            applyHorizontal = true
        )
        binding.btnGoogle.setOnClickListener { signIn() }
    }

    private fun signIn() {
        if (!binding.btnGoogle.isEnabled) return
        binding.btnGoogle.isEnabled = false
        lifecycleScope.launch {
            try {
                val option = GetSignInWithGoogleOption
                    .Builder(getString(R.string.default_web_client_id))
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val credential = CredentialManager.create(this@LoginActivity)
                    .getCredential(this@LoginActivity, request)
                    .credential

                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    FirebaseAuth.getInstance()
                        .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                        .addOnSuccessListener(this@LoginActivity) {
                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                            finish()
                        }
                        .addOnFailureListener(this@LoginActivity) {
                            binding.btnGoogle.isEnabled = true
                            showError(it)
                        }
                        .addOnCanceledListener(this@LoginActivity) {
                            binding.btnGoogle.isEnabled = true
                        }
                } else {
                    binding.btnGoogle.isEnabled = true
                    showError(IllegalStateException("Unsupported credential type: ${credential.type}"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                binding.btnGoogle.isEnabled = true
            } catch (e: Exception) {
                binding.btnGoogle.isEnabled = true
                showError(e)
            }
        }
    }

    private fun showError(e: Exception) {
        Log.e("Login", "Login gagal: $e")
        Toast.makeText(this, "Sign-in failed", Toast.LENGTH_SHORT).show()
    }
}