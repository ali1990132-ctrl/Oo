package com.astv.player.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.astv.player.databinding.ItemSidebarRowBinding

data class SidebarRow(val id: String?, val name: String, val count: Int)

/** Sidebar list used for both the category list (Movies/Series) and the live groups list. */
class SidebarAdapter(
    private val items: List<SidebarRow>,
    private var selectedIndex: Int = 0,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<SidebarAdapter.VH>() {

    class VH(val binding: ItemSidebarRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSidebarRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = items[position]
        holder.binding.tvRowName.text = row.name
        holder.binding.tvRowCount.text = row.count.toString()
        val selected = position == selectedIndex
        holder.binding.tvRowName.setTextColor(
            holder.itemView.context.getColor(
                if (selected) com.astv.player.R.color.brand_cyan else com.astv.player.R.color.text_primary
            )
        )
        holder.itemView.setOnClickListener {
            val previous = selectedIndex
            selectedIndex = holder.adapterPosition
            notifyItemChanged(previous)
            notifyItemChanged(selectedIndex)
            onClick(selectedIndex)
        }
    }

    override fun getItemCount(): Int = items.size
}
