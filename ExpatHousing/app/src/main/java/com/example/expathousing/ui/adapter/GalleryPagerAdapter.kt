package com.example.expathousing.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.expathousing.databinding.ItemGalleryImageBinding
import com.example.expathousing.util.ImageStorageHelper

class GalleryPagerAdapter(
    private val imagePaths: List<String>
) : RecyclerView.Adapter<GalleryPagerAdapter.SlideViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideViewHolder {
        val binding = ItemGalleryImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SlideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SlideViewHolder, position: Int) {
        ImageStorageHelper.loadApartmentImage(
            holder.itemView.context,
            holder.binding.ivGallerySlide,
            imagePaths[position]
        )
    }

    override fun getItemCount(): Int = imagePaths.size

    class SlideViewHolder(val binding: ItemGalleryImageBinding) :
        RecyclerView.ViewHolder(binding.root)
}
