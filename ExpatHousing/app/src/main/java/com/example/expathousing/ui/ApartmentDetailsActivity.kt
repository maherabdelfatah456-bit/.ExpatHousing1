package com.example.expathousing.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ActivityApartmentDetailsBinding
import com.example.expathousing.model.Apartment
import com.example.expathousing.ui.adapter.GalleryPagerAdapter
import com.example.expathousing.ui.adapter.ReviewAdapter
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.SessionManager
import com.example.expathousing.util.ValidationUtils
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

class ApartmentDetailsActivity : BaseRtlActivity() {

    private lateinit var binding: ActivityApartmentDetailsBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var reviewAdapter: ReviewAdapter

    private var apartmentId: Long = -1L
    private var currentApartment: Apartment? = null

    private val priceFormatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApartmentDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        apartmentId = intent.getLongExtra(EXTRA_APARTMENT_ID, -1L)
        if (apartmentId <= 0L) {
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }

        reviewAdapter = ReviewAdapter()
        binding.rvReviews.layoutManager = LinearLayoutManager(this)
        binding.rvReviews.adapter = reviewAdapter

        binding.btnDetailsFavorite.setOnClickListener { toggleFavorite() }
        binding.btnWhatsapp.setOnClickListener { openWhatsApp() }
        binding.btnCall.setOnClickListener { openDialer() }
        binding.btnSubmitReview.setOnClickListener { submitReview() }

        loadDetailsAndReviews()
    }

    private fun loadDetailsAndReviews() {
        val userId = sessionManager.getUserId()
        AppExecutors.runOnDiskIO {
            val apt = dbHelper.getApartmentById(apartmentId, userId)
            val reviews = dbHelper.getReviewsForApartment(apartmentId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                if (apt == null) {
                    finish()
                    return@runOnMain
                }
                currentApartment = apt
                bindApartment(apt)
                reviewAdapter.submitList(reviews)
                binding.tvNoReviews.visibility = if (reviews.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun bindApartment(apt: Apartment) {
        val images = apt.imagePaths.ifEmpty { listOf("drawable://apt_interior_living") }
        binding.viewPagerGallery.adapter = GalleryPagerAdapter(images)
        binding.tvGalleryCounter.text = getString(R.string.gallery_counter, 1, images.size)
        binding.viewPagerGallery.registerOnPageChangeCallback(object :
            ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                binding.tvGalleryCounter.text =
                    getString(R.string.gallery_counter, position + 1, images.size)
            }
        })

        binding.tvDetailsTitle.text = apt.title
        binding.tvDetailsUniversity.text = apt.university
        binding.tvDetailsRating.text = String.format(Locale.US, "%.1f", apt.avgRating)
        binding.tvDetailsPrice.text =
            getString(R.string.price_per_month, priceFormatter.format(apt.price))
        binding.tvDetailsBeds.text = if (apt.beds == 1) {
            getString(R.string.single_bed)
        } else {
            getString(R.string.beds_count, apt.beds)
        }
        binding.tvDetailsDescription.text = apt.description

        if (apt.isAvailable) {
            binding.tvDetailsStatusBadge.text = getString(R.string.status_available)
            binding.tvDetailsStatusBadge.setTextColor(
                ContextCompat.getColor(this, R.color.status_available_text)
            )
            binding.tvDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_available)
        } else {
            binding.tvDetailsStatusBadge.text = getString(R.string.status_unavailable)
            binding.tvDetailsStatusBadge.setTextColor(
                ContextCompat.getColor(this, R.color.status_unavailable_text)
            )
            binding.tvDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_unavailable)
        }

        binding.badgeWifi.alpha = if (apt.hasWifi) 1.0f else 0.35f
        binding.badgeAc.alpha = if (apt.hasAc) 1.0f else 0.35f
        binding.badgeWasher.alpha = if (apt.hasWasher) 1.0f else 0.35f

        binding.btnDetailsFavorite.setImageResource(
            if (apt.isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
        )
    }

    private fun toggleFavorite() {
        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) return
        AppExecutors.runOnDiskIO {
            val isFav = dbHelper.toggleFavorite(userId, apartmentId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                currentApartment = currentApartment?.copy(isFavorite = isFav)
                binding.btnDetailsFavorite.setImageResource(
                    if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
                )
            }
        }
    }

    private fun openWhatsApp() {
        val apt = currentApartment ?: return
        val intlPhone = ValidationUtils.formatWhatsAppInternational(apt.landlordPhone)
        val message = getString(R.string.whatsapp_message_template, apt.title)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$intlPhone?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.error_no_whatsapp, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openDialer() {
        val apt = currentApartment ?: return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${apt.landlordPhone}"))
        startActivity(intent)
    }

    private fun submitReview() {
        val comment = binding.etReviewComment.text?.toString()?.trim().orEmpty()
        val rating = binding.ratingBarInput.rating.toInt().coerceIn(1, 5)
        if (comment.isEmpty()) {
            binding.etReviewComment.error = getString(R.string.error_empty_review)
            return
        }

        val userId = sessionManager.getUserId()
        val userName = sessionManager.getFullName().ifBlank { sessionManager.getUsername() }
        if (userId == SessionManager.NO_USER_ID) return

        binding.btnSubmitReview.isEnabled = false
        AppExecutors.runOnDiskIO {
            val newAvg = dbHelper.addReview(apartmentId, userId, userName, rating, comment)
            val updatedReviews = dbHelper.getReviewsForApartment(apartmentId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.btnSubmitReview.isEnabled = true
                binding.etReviewComment.setText("")
                binding.tvDetailsRating.text = String.format(Locale.US, "%.1f", newAvg)
                reviewAdapter.submitList(updatedReviews)
                binding.tvNoReviews.visibility = View.GONE
                Toast.makeText(this, R.string.msg_review_added, Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        const val EXTRA_APARTMENT_ID = "extra_apartment_id"
    }
}
