package com.astv.player.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivityContentListBinding
import com.astv.player.ui.home.HomeActivity
import com.astv.player.ui.player.PlayerActivity
import com.astv.player.util.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Grid of channels / movies / series posters for one chosen category. */
class ContentListActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SECTION = "section"
        const val EXTRA_CATEGORY_ID = "category_id"
        const val EXTRA_CATEGORY_NAME = "category_name"
    }

    private lateinit var binding: ActivityContentListBinding
    private lateinit var client: XtreamClient
    private var allItems: List<PosterItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContentListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = Session.host(this)
        val user = Session.username(this)
        val pass = Session.password(this)
        if (host == null || user == null || pass == null) { finish(); return }
        client = XtreamClient(host, user, pass)

        val section = HomeActivity.Section.valueOf(
            intent.getStringExtra(EXTRA_SECTION) ?: HomeActivity.Section.LIVE.name
        )
        val categoryId = intent.getStringExtra(EXTRA_CATEGORY_ID)
        binding.tvTitle.text = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: ""
        binding.btnBack.setOnClickListener { finish() }

        val spanCount = if (section == HomeActivity.Section.LIVE) 1 else 3
        binding.rvContent.layoutManager = GridLayoutManager(this, spanCount)

        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                filter(s?.toString().orEmpty(), section)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        loadContent(section, categoryId)
    }

    private fun loadContent(section: HomeActivity.Section, categoryId: String?) {
        binding.progress.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val items: List<PosterItem> = try {
                when (section) {
                    HomeActivity.Section.LIVE -> client.getLiveStreams(categoryId).map {
                        PosterItem(it.streamId ?: 0, it.name ?: "-", it.streamIcon)
                    }
                    HomeActivity.Section.MOVIES -> client.getVodStreams(categoryId).map {
                        PosterItem(it.streamId ?: 0, it.name ?: "-", it.streamIcon, it.containerExtension ?: "mp4")
                    }
                    HomeActivity.Section.SERIES -> client.getSeries(categoryId).map {
                        PosterItem(it.seriesId ?: 0, it.name ?: "-", it.cover, isSeries = true)
                    }
                }
            } catch (e: Exception) {
                emptyList()
            }
            withContext(Dispatchers.Main) {
                binding.progress.visibility = View.GONE
                allItems = items
                if (items.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    showItems(items, section)
                }
            }
        }
    }

    private fun filter(query: String, section: HomeActivity.Section) {
        val filtered = if (query.isBlank()) allItems
        else allItems.filter { it.title.contains(query, ignoreCase = true) }
        showItems(filtered, section)
    }

    private fun showItems(items: List<PosterItem>, section: HomeActivity.Section) {
        binding.rvContent.adapter = PosterAdapter(items) { item ->
            if (item.isSeries) {
                val intent = Intent(this, SeriesInfoActivity::class.java)
                intent.putExtra(SeriesInfoActivity.EXTRA_SERIES_ID, item.id)
                intent.putExtra(SeriesInfoActivity.EXTRA_SERIES_NAME, item.title)
                startActivity(intent)
            } else {
                val url = when (section) {
                    HomeActivity.Section.LIVE -> client.liveStreamUrl(item.id)
                    HomeActivity.Section.MOVIES -> client.vodStreamUrl(item.id, item.extension ?: "mp4")
                    else -> return@PosterAdapter
                }
                PlayerActivity.start(this, url, item.title)
            }
        }
    }
}
