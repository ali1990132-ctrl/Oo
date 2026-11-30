package com.astv.player.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.astv.player.R
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivityHomeBinding
import com.astv.player.model.LiveStream
import com.astv.player.model.SeriesItem
import com.astv.player.model.VodStream
import com.astv.player.ui.list.PosterAdapter
import com.astv.player.ui.list.PosterItem
import com.astv.player.ui.list.SeriesInfoActivity
import com.astv.player.ui.login.LoginActivity
import com.astv.player.ui.player.PlayerActivity
import com.astv.player.util.Session
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Main screen after login: a top tab bar (الواجهة / بث مباشر / أفلام / مسلسلات) with search,
 * and a content area that switches between:
 *  - a two-pane view (category sidebar with item counts + poster grid) for Movies/Series
 *  - a three-pane view (groups + channel list + live preview) for Live
 *  - a dashboard (subscription info + logout) for الواجهة
 */
class HomeActivity : AppCompatActivity() {

    enum class Tab { HOME, LIVE, MOVIES, SERIES }

    private lateinit var binding: ActivityHomeBinding
    private lateinit var client: XtreamClient
    private var currentTab: Tab = Tab.LIVE
    private var livePlayer: ExoPlayer? = null

    // Full (unfiltered) data for the current tab, kept so search can filter client-side.
    private var liveAll: List<LiveStream> = emptyList()
    private var liveFiltered: List<LiveStream> = emptyList()
    private var moviesAll: List<VodStream> = emptyList()
    private var moviesFiltered: List<VodStream> = emptyList()
    private var seriesAll: List<SeriesItem> = emptyList()
    private var seriesFiltered: List<SeriesItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = Session.host(this)
        val user = Session.username(this)
        val pass = Session.password(this)
        if (host == null || user == null || pass == null) {
            goToLogin(); return
        }
        client = XtreamClient(host, user, pass)

        binding.tabHome.setOnClickListener { selectTab(Tab.HOME) }
        binding.tabLive.setOnClickListener { selectTab(Tab.LIVE) }
        binding.tabMovies.setOnClickListener { selectTab(Tab.MOVIES) }
        binding.tabSeries.setOnClickListener { selectTab(Tab.SERIES) }
        binding.btnDashLogout.setOnClickListener { logout() }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = applySearch(s?.toString().orEmpty())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        selectTab(Tab.LIVE)
    }

    private fun selectTab(tab: Tab) {
        currentTab = tab
        binding.etSearch.setText("")
        highlightTab(tab)

        binding.twoPane.visibility = View.GONE
        binding.threePane.visibility = View.GONE
        binding.dashboardPane.visibility = View.GONE
        releaseLivePlayer()

        when (tab) {
            Tab.HOME -> {
                binding.dashboardPane.visibility = View.VISIBLE
                binding.tvDashUsername.text =
                    "${getString(R.string.login_username_hint)}: ${Session.username(this) ?: "-"}"
                binding.tvDashExpire.text =
                    "${getString(R.string.settings_expire_date)}: ${Session.expireDate(this) ?: "-"}"
            }
            Tab.LIVE -> {
                binding.threePane.visibility = View.VISIBLE
                binding.rvGroups.layoutManager = LinearLayoutManager(this)
                binding.rvChannels.layoutManager = LinearLayoutManager(this)
                loadLive()
            }
            Tab.MOVIES -> {
                binding.twoPane.visibility = View.VISIBLE
                binding.rvSidebar.layoutManager = LinearLayoutManager(this)
                binding.rvGrid.layoutManager = GridLayoutManager(this, 3)
                loadMovies()
            }
            Tab.SERIES -> {
                binding.twoPane.visibility = View.VISIBLE
                binding.rvSidebar.layoutManager = LinearLayoutManager(this)
                binding.rvGrid.layoutManager = GridLayoutManager(this, 3)
                loadSeries()
            }
        }
    }

    private fun highlightTab(tab: Tab) {
        val active = R.color.brand_cyan
        val inactive = R.color.text_secondary
        binding.tabHome.setTextColor(getColor(if (tab == Tab.HOME) active else inactive))
        binding.tabLive.setTextColor(getColor(if (tab == Tab.LIVE) active else inactive))
        binding.tabMovies.setTextColor(getColor(if (tab == Tab.MOVIES) active else inactive))
        binding.tabSeries.setTextColor(getColor(if (tab == Tab.SERIES) active else inactive))
    }

    // ---------------- LIVE ----------------

    private fun loadLive() {
        binding.progressChannels.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val categories = try { client.getLiveCategories() } catch (e: Exception) { emptyList() }
            val all = try { client.getLiveStreams() } catch (e: Exception) { emptyList() }
            withContext(Dispatchers.Main) {
                binding.progressChannels.visibility = View.GONE
                liveAll = all
                val counts = all.groupingBy { it.categoryId ?: "" }.eachCount()
                val rows = mutableListOf(SidebarRow(null, "ALL", all.size))
                rows += categories.map { SidebarRow(it.categoryId, it.categoryName ?: "-", counts[it.categoryId] ?: 0) }
                binding.rvGroups.adapter = SidebarAdapter(rows) { index ->
                    val row = rows[index]
                    showLiveChannels(if (row.id == null) all else all.filter { it.categoryId == row.id })
                }
                showLiveChannels(all)
            }
        }
    }

    private fun showLiveChannels(list: List<LiveStream>) {
        liveFiltered = list
        binding.rvChannels.adapter = ChannelRowAdapter(list) { stream ->
            binding.tvLiveChannelName.text = stream.name ?: ""
            playLive(client.liveStreamUrl(stream.streamId ?: 0))
        }
    }

    private fun playLive(url: String) {
        releaseLivePlayer()
        livePlayer = ExoPlayer.Builder(this).build().also { exo ->
            binding.livePreview.player = exo
            exo.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            exo.prepare()
            exo.playWhenReady = true
        }
    }

    private fun releaseLivePlayer() {
        livePlayer?.release()
        livePlayer = null
        binding.livePreview.player = null
    }

    // ---------------- MOVIES ----------------

    private fun loadMovies() {
        binding.progressGrid.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val categories = try { client.getVodCategories() } catch (e: Exception) { emptyList() }
            val all = try { client.getVodStreams() } catch (e: Exception) { emptyList() }
            withContext(Dispatchers.Main) {
                binding.progressGrid.visibility = View.GONE
                moviesAll = all
                val counts = all.groupingBy { it.categoryId ?: "" }.eachCount()
                val rows = mutableListOf(SidebarRow(null, "ALL", all.size))
                rows += categories.map { SidebarRow(it.categoryId, it.categoryName ?: "-", counts[it.categoryId] ?: 0) }
                binding.rvSidebar.adapter = SidebarAdapter(rows) { index ->
                    val row = rows[index]
                    showMoviesGrid(if (row.id == null) all else all.filter { it.categoryId == row.id })
                }
                showMoviesGrid(all)
            }
        }
    }

    private fun showMoviesGrid(list: List<VodStream>) {
        moviesFiltered = list
        binding.tvGridEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.rvGrid.adapter = PosterAdapter(list.map {
            PosterItem(it.streamId ?: 0, it.name ?: "-", it.streamIcon, it.containerExtension ?: "mp4")
        }) { item ->
            PlayerActivity.start(this, client.vodStreamUrl(item.id, item.extension ?: "mp4"), item.title)
        }
    }

    // ---------------- SERIES ----------------

    private fun loadSeries() {
        binding.progressGrid.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val categories = try { client.getSeriesCategories() } catch (e: Exception) { emptyList() }
            val all = try { client.getSeries() } catch (e: Exception) { emptyList() }
            withContext(Dispatchers.Main) {
                binding.progressGrid.visibility = View.GONE
                seriesAll = all
                val counts = all.groupingBy { it.categoryId ?: "" }.eachCount()
                val rows = mutableListOf(SidebarRow(null, "ALL", all.size))
                rows += categories.map { SidebarRow(it.categoryId, it.categoryName ?: "-", counts[it.categoryId] ?: 0) }
                binding.rvSidebar.adapter = SidebarAdapter(rows) { index ->
                    val row = rows[index]
                    showSeriesGrid(if (row.id == null) all else all.filter { it.categoryId == row.id })
                }
                showSeriesGrid(all)
            }
        }
    }

    private fun showSeriesGrid(list: List<SeriesItem>) {
        seriesFiltered = list
        binding.tvGridEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.rvGrid.adapter = PosterAdapter(list.map {
            PosterItem(it.seriesId ?: 0, it.name ?: "-", it.cover, isSeries = true)
        }) { item ->
            val intent = Intent(this, SeriesInfoActivity::class.java)
            intent.putExtra(SeriesInfoActivity.EXTRA_SERIES_ID, item.id)
            intent.putExtra(SeriesInfoActivity.EXTRA_SERIES_NAME, item.title)
            startActivity(intent)
        }
    }

    // ---------------- SEARCH ----------------

    private fun applySearch(query: String) {
        when (currentTab) {
            Tab.LIVE -> showLiveChannels(
                if (query.isBlank()) liveAll else liveAll.filter { it.name?.contains(query, true) == true }
            )
            Tab.MOVIES -> showMoviesGrid(
                if (query.isBlank()) moviesAll else moviesAll.filter { it.name?.contains(query, true) == true }
            )
            Tab.SERIES -> showSeriesGrid(
                if (query.isBlank()) seriesAll else seriesAll.filter { it.name?.contains(query, true) == true }
            )
            Tab.HOME -> {}
        }
    }

    // ---------------- misc ----------------

    private fun logout() {
        Session.clear(this)
        goToLogin()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onStop() {
        super.onStop()
        releaseLivePlayer()
    }
}
