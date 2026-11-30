package com.astv.player.ui.list

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.astv.player.databinding.ActivitySettingsBinding
import com.astv.player.ui.login.LoginActivity
import com.astv.player.util.Session

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.tvUsername.text = "${getString(com.astv.player.R.string.login_username_hint)}: ${Session.username(this) ?: "-"}"
        binding.tvExpire.text = "${getString(com.astv.player.R.string.settings_expire_date)}: ${Session.expireDate(this) ?: "-"}"
        binding.tvMaxConn.text = "${getString(com.astv.player.R.string.settings_max_connections)}: ${Session.maxConnections(this) ?: "-"}"

        binding.btnLogout.setOnClickListener {
            Session.clear(this)
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}
