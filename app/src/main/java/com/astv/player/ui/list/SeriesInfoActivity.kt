package com.astv.player.ui.list

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.astv.player.api.XtreamClient
import com.astv.player.databinding.ActivitySeriesInfoBinding
import com.astv.player.model.Episode
import com.astv.player.ui.player.PlayerActivity
import com.astv.player.util.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shows seasons and episodes for one series, grouped the way Xtream panels return them. */
class SeriesInfoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SERIES_ID = "series_id"
        const val EXTRA_SERIES_NAME = "series_name"
    }

    private lateinit var binding: ActivitySeriesInfoBinding
    private lateinit var client: XtreamClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySeriesInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = Session.host(this)
        val user = Session.username(this)
        val pass = Session.password(this)
        if (host == null || user == null || pass == null) { finish(); return }
        client = XtreamClient(host, user, pass)

        val seriesId = intent.getIntExtra(EXTRA_SERIES_ID, 0)
        binding.tvTitle.text = intent.getStringExtra(EXTRA_SERIES_NAME) ?: ""
        binding.btnBack.setOnClickListener { finish() }
        binding.rvSeasons.layoutManager = LinearLayoutManager(this)

        loadEpisodes(seriesId)
    }

    private fun loadEpisodes(seriesId: Int) {
        binding.progress.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val episodesBySeason = try {
                client.getSeriesInfo(seriesId).episodes ?: emptyMap()
            } catch (e: Exception) {
                emptyMap()
            }
            withContext(Dispatchers.Main) {
                binding.progress.visibility = View.GONE
                showSeasons(episodesBySeason)
            }
        }
    }

    private fun showSeasons(episodesBySeason: Map<String, List<Episode>>) {
        // Flatten into "Season N" header rows + episode rows, same arrangement Xtream clients use.
        val rows = mutableListOf<String>()
        val rowToEpisode = mutableMapOf<Int, Episode>()
        var index = 0
        for ((season, episodes) in episodesBySeason) {
            rows.add("الموسم $season")
            index++
            for (ep in episodes) {
                rows.add("   ${ep.episodeNum ?: ""} - ${ep.title ?: ""}")
                rowToEpisode[index] = ep
                index++
            }
        }
        binding.rvSeasons.adapter = SimpleTextAdapter(rows) { position ->
            val ep = rowToEpisode[position] ?: return@SimpleTextAdapter
            val url = client.seriesEpisodeUrl(ep.id ?: "", ep.containerExtension ?: "mp4")
            PlayerActivity.start(this, url, ep.title ?: "")
        }
    }
}
