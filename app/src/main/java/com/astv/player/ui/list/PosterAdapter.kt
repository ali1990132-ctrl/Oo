package com.astv.player.ui.list

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.astv.player.R
import com.astv.player.databinding.ItemPosterBinding
import com.bumptech.glide.Glide

data class PosterItem(
    val id: Int,
    val title: String,
    val iconUrl: String?,
    val extension: String? = null,
    val isSeries: Boolean = false
)

class PosterAdapter(
    private val items: List<PosterItem>,
    private val onClick: (PosterItem) -> Unit
) : RecyclerView.Adapter<PosterAdapter.VH>() {

    class VH(val binding: ItemPosterBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemPosterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.tvName.text = item.title
        Glide.with(holder.itemView)
            .load(item.iconUrl)
            .placeholder(R.drawable.bg_card)
            .error(R.drawable.bg_card)
            .into(holder.binding.ivPoster)
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
