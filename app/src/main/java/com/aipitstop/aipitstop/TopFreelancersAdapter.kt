package com.aipitstop.aipitstop

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.RowFreelancerBinding

class TopFreelancersAdapter(private var freelancers: List<TopFreelancerModel>,private val onItemClick: (String) -> Unit) : RecyclerView.Adapter<TopFreelancersAdapter.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = RowFreelancerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val freelancer = freelancers[position]
        holder.bind(freelancer)
    }

    override fun getItemCount(): Int {
        return freelancers.size
    }

    fun updateData(newFreelancers: List<TopFreelancerModel>) {
        freelancers = newFreelancers
        notifyDataSetChanged()
    }


    inner class ViewHolder(private val binding: RowFreelancerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(freelancer: TopFreelancerModel) {
            binding.freelancerName.text = freelancer.name
            binding.completionTime.text = "${freelancer.completionTime} days"
            binding.rating.text = freelancer.rating.toString()
            binding.rate.text = "$${freelancer.rate}/hour"
            binding.projectsCompleted.text = freelancer.projectsCompleted.toString()
            binding.reviewsAmount.text = freelancer.reviewsAmount.toString()

            itemView.setOnClickListener {
                onItemClick(freelancer.id)
            }
            // Load the profile picture using an image loading library like Glide or Picasso
            // Example using Glide:
            // Glide.with(binding.root.context)
            //     .load(freelancer.profileImageUrl)
            //     .into(binding.profilePicture)
        }
    }
}