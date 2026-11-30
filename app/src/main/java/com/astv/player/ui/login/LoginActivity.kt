package com.astv.player.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivityLoginBinding
import com.astv.player.ui.home.HomeActivity
import com.astv.player.util.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Auto-login if a remembered session already exists.
        if (Session.hasSession(this)) {
            binding.etHost.setText(Session.host(this))
            binding.etUsername.setText(Session.username(this))
            binding.etPassword.setText(Session.password(this))
            binding.cbRemember.isChecked = true
            attemptLogin()
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
    }

    private fun attemptLogin() {
        val host = binding.etHost.text.toString().trim()
        val user = binding.etUsername.text.toString().trim()
        val pass = binding.etPassword.text.toString().trim()

        if (host.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            showError(getString(com.astv.player.R.string.login_error_fields))
            return
        }

        setLoading(true)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val client = XtreamClient(host, user, pass)
                val response = client.login()
                val authOk = response.userInfo?.auth == 1
                val statusOk = response.userInfo?.status?.equals("Active", ignoreCase = true) != false

                withContext(Dispatchers.Main) {
                    setLoading(false)
                    if (authOk && statusOk) {
                        Session.save(this@LoginActivity, host, user, pass, binding.cbRemember.isChecked)
                        Session.saveSubscriptionInfo(
                            this@LoginActivity,
                            response.userInfo?.expDate,
                            response.userInfo?.maxConnections
                        )
                        startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                        finish()
                    } else {
                        showError(getString(com.astv.player.R.string.login_error_auth))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    setLoading(false)
                    showError(getString(com.astv.player.R.string.login_error_network))
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
        if (loading) binding.tvError.visibility = View.GONE
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }
}
