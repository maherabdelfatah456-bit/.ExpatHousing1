package com.example.expathousing.ui.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.expathousing.databinding.ItemSelectedPhotoBinding

class SelectedPhotosAdapter : RecyclerView.Adapter<SelectedPhotosAdapter.PhotoViewHolder>() {

    private val uris = mutableListOf<Uri>()

    fun submitList(newUris: List<Uri>) {
        uris.clear()
        uris.addAll(newUris)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val binding = ItemSelectedPhotoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PhotoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        Glide.with(holder.itemView.context)
            .load(uris[position])
            .centerCrop()
            .into(holder.binding.ivSelectedPhoto)
    }

    override fun getItemCount(): Int = uris.size

    class PhotoViewHolder(val binding: ItemSelectedPhotoBinding) :
        RecyclerView.ViewHolder(binding.root)
}
