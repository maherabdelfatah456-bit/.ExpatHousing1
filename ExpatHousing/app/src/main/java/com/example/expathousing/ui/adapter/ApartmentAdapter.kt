package com.example.expathousing.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.expathousing.R
import com.example.expathousing.databinding.ItemApartmentBinding
import com.example.expathousing.model.Apartment
import com.example.expathousing.util.ImageStorageHelper
import java.text.NumberFormat
import java.util.Locale

class ApartmentAdapter(
    private val onCardClick: (Apartment) -> Unit,
    private val onFavoriteClick: (Apartment) -> Unit
) : RecyclerView.Adapter<ApartmentAdapter.ApartmentViewHolder>() {

    private val items = mutableListOf<Apartment>()
    private val priceFormatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }

    fun submitList(newItems: List<Apartment>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ApartmentViewHolder {
        val binding = ItemApartmentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ApartmentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ApartmentViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ApartmentViewHolder(private val binding: ItemApartmentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(apartment: Apartment) {
            val ctx = binding.root.context
            binding.tvApartmentTitle.text = apartment.title
            binding.tvApartmentUniversity.text = apartment.university
            binding.tvApartmentRating.text = String.format(Locale.US, "%.1f", apartment.avgRating)
            binding.tvApartmentPrice.text =
                ctx.getString(R.string.price_per_month, priceFormatter.format(apartment.price))
            binding.tvApartmentBeds.text = if (apartment.beds == 1) {
                ctx.getString(R.string.single_bed)
            } else {
                ctx.getString(R.string.beds_count, apartment.beds)
            }

            if (apartment.isAvailable) {
                binding.tvStatusBadge.text = ctx.getString(R.string.status_available)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(ctx, R.color.status_available_text)
                )
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_available)
            } else {
                binding.tvStatusBadge.text = ctx.getString(R.string.status_unavailable)
                binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(ctx, R.color.status_unavailable_text)
                )
                binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_unavailable)
            }

            binding.btnFavorite.setImageResource(
                if (apartment.isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
            )

            ImageStorageHelper.loadApartmentImage(
                ctx,
                binding.ivApartmentThumb,
                apartment.imagePaths.firstOrNull()
            )

            binding.root.setOnClickListener { onCardClick(apartment) }
            binding.btnFavorite.setOnClickListener { onFavoriteClick(apartment) }
        }
    }
}
