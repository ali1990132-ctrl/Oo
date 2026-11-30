package com.astv.player.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.astv.player.databinding.ItemChannelRowBinding
import com.astv.player.model.LiveStream
import com.bumptech.glide.Glide

class ChannelRowAdapter(
    private val items: List<LiveStream>,
    private val onClick: (LiveStream) -> Unit
) : RecyclerView.Adapter<ChannelRowAdapter.VH>() {

    class VH(val binding: ItemChannelRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemChannelRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.tvChannelIndex.text = (position + 1).toString()
        holder.binding.tvChannelName.text = item.name ?: "-"
        Glide.with(holder.itemView).load(item.streamIcon).into(holder.binding.ivChannelIcon)
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
