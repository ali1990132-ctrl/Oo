package com.astv.player.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivityHomeBinding
import com.astv.player.ui.list.CategoryActivity
import com.astv.player.ui.login.LoginActivity
import com.astv.player.util.Session

/**
 * Landing screen after login: a vertical side menu (Live / Movies / Series / Settings)
 * with the content area on the right — the common layout shape used across
 * most Xtream-based IPTV apps.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    lateinit var client: XtreamClient
        private set

    enum class Section { LIVE, MOVIES, SERIES }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = Session.host(this)
        val user = Session.username(this)
        val pass = Session.password(this)
        if (host == null || user == null || pass == null) {
            goToLogin()
            return
        }
        client = XtreamClient(host, user, pass)

        binding.navLive.setOnClickListener { openCategory(Section.LIVE) }
        binding.navMovies.setOnClickListener { openCategory(Section.MOVIES) }
        binding.navSeries.setOnClickListener { openCategory(Section.SERIES) }
        binding.navSettings.setOnClickListener { openSettings() }

        // Default landing section
        openCategory(Section.LIVE)
    }

    private fun openCategory(section: Section) {
        val intent = Intent(this, CategoryActivity::class.java)
        intent.putExtra(CategoryActivity.EXTRA_SECTION, section.name)
        startActivity(intent)
    }

    private fun openSettings() {
        startActivity(Intent(this, com.astv.player.ui.list.SettingsActivity::class.java))
    }

    private fun goToLogin() {
        Session.clear(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
