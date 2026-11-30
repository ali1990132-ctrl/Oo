package com.astv.player.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivityCategoryBinding
import com.astv.player.model.Category
import com.astv.player.ui.home.HomeActivity
import com.astv.player.util.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shows the list of categories for Live / Movies / Series (first screen after picking a section). */
class CategoryActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SECTION = "section"
    }

    private lateinit var binding: ActivityCategoryBinding
    private lateinit var client: XtreamClient
    private var categories: List<Category> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = Session.host(this)
        val user = Session.username(this)
        val pass = Session.password(this)
        if (host == null || user == null || pass == null) {
            finish(); return
        }
        client = XtreamClient(host, user, pass)

        val section = HomeActivity.Section.valueOf(
            intent.getStringExtra(EXTRA_SECTION) ?: HomeActivity.Section.LIVE.name
        )
        binding.tvTitle.text = when (section) {
            HomeActivity.Section.LIVE -> getString(com.astv.player.R.string.nav_live)
            HomeActivity.Section.MOVIES -> getString(com.astv.player.R.string.nav_movies)
            HomeActivity.Section.SERIES -> getString(com.astv.player.R.string.nav_series)
        }
        binding.btnBack.setOnClickListener { finish() }
        binding.rvCategories.layoutManager = LinearLayoutManager(this)

        loadCategories(section)
    }

    private fun loadCategories(section: HomeActivity.Section) {
        binding.progress.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val result = try {
                when (section) {
                    HomeActivity.Section.LIVE -> client.getLiveCategories()
                    HomeActivity.Section.MOVIES -> client.getVodCategories()
                    HomeActivity.Section.SERIES -> client.getSeriesCategories()
                }
            } catch (e: Exception) {
                emptyList()
            }
            withContext(Dispatchers.Main) {
                binding.progress.visibility = View.GONE
                categories = result
                if (result.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    binding.rvCategories.adapter = SimpleTextAdapter(
                        result.map { it.categoryName ?: "-" }
                    ) { position ->
                        val cat = categories[position]
                        val intent = Intent(this@CategoryActivity, ContentListActivity::class.java)
                        intent.putExtra(ContentListActivity.EXTRA_SECTION, section.name)
                        intent.putExtra(ContentListActivity.EXTRA_CATEGORY_ID, cat.categoryId)
                        intent.putExtra(ContentListActivity.EXTRA_CATEGORY_NAME, cat.categoryName)
                        startActivity(intent)
                    }
                }
            }
        }
    }
}
