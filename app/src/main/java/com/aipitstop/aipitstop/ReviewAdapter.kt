package com.aipitstop.aipitstop

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReviewAdapter(private val reviews: List<Review>) : RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.row_review, parent, false)
        return ReviewViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = reviews[position]
        holder.bind(review)
    }

    override fun getItemCount(): Int = reviews.size

    inner class ReviewViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val reviewerName: TextView = itemView.findViewById(R.id.reviewerName)
        private val reviewRatingBar: RatingBar = itemView.findViewById(R.id.reviewRatingBar)
        private val reviewComment: TextView = itemView.findViewById(R.id.reviewComment)
        private val reviewTimestamp: TextView = itemView.findViewById(R.id.reviewTimestamp)

        fun bind(review: Review) {
            // Bind the review data to the views
            reviewerName.text = review.reviewerName // Replace with actual reviewer name
            reviewRatingBar.rating = review.rating.toFloat()
            reviewComment.text = review.comment
            reviewTimestamp.text = formatTimestamp(review.timestamp)
        }

        private fun formatTimestamp(timestamp: Long): String {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = Date(timestamp)
            return dateFormat.format(date)
        }
    }
}