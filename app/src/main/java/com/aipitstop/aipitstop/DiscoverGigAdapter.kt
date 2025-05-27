/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/
package com.aipitstop.aipitstop

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.RowGigBinding
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID


class DiscoverGigAdapter(private var items: List<Gig>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var allGigs: List<Gig> = items // Initialize allGigs with the initial dataset
    companion object {
        private const val VIEW_TYPE_DISCOVER = 0
        private const val VIEW_TYPE_GIG = 1
    }
    private var showMyGigs = false

    fun setShowMyGigs(value: Boolean) {
        showMyGigs = value
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val binding = RowGigBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return when (viewType) {
            VIEW_TYPE_DISCOVER -> {
                DiscoverViewHolder(binding)
            }
            VIEW_TYPE_GIG -> {
                GigViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }


    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = items[position]
        when (holder) {
            is DiscoverViewHolder -> holder.bind(item, isGigOverdue(item))
            is GigViewHolder -> holder.bind(item, isGigOverdue(item))
        }
    }

    override fun getItemCount() = items.size

    class DiscoverViewHolder(private val binding: RowGigBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(gig: Gig, isOverdue: Boolean) {
            with(binding) {
                gigTitle.text = gig.title
                gigDescription.text = gig.description.take(50)
                gigTime.text = String.format("%s%s","This posted: ", gig.startDate.toDate().toString())
                overdueTextView.visibility = if (isOverdue) View.VISIBLE else View.GONE
                gigBudget.text = String.format("%s%s", "Rate: $", gig.gigBudget.toString())
                btnDelete.visibility = View.GONE
                catTagOne.text = gig.catTagOne
                catTagOne.visibility = if (gig.catTagOne.isEmpty()) View.GONE else View.VISIBLE

                catTagTwo.text = gig.catTagTwo
                catTagTwo.visibility = if (gig.catTagTwo.isEmpty()) View.GONE else View.VISIBLE

                catTagThree.text = gig.catTagThree
                catTagThree.visibility = if (gig.catTagThree.isEmpty()) View.GONE else View.VISIBLE

                catTagFour.text = gig.catTagFour
                catTagFour.visibility = if (gig.catTagFour.isEmpty()) View.GONE else View.VISIBLE
                txtMore.setOnClickListener {
                    val sharedPreferences = itemView.context.getSharedPreferences("GigPreferences", Context.MODE_PRIVATE)
                    Log.d("Gigs", "Title: " + gig.title + "Gig ID: " + gig.id)
                    sharedPreferences.edit().putString("gigId", gig.id).apply()
                    sharedPreferences.edit().putString("gigDescription", gig.description).apply()
                    sharedPreferences.edit().putString("gigTitle", gig.title).apply()

                    val gigAcceptanceFragment = GigAcceptanceFragment()
                    val fragmentManager = (itemView.context as AppCompatActivity).supportFragmentManager
                    fragmentManager.beginTransaction()
                        .setCustomAnimations(
                            R.anim.slide_in_right,
                            R.anim.slide_out_left,
                            R.anim.slide_in_left,
                            R.anim.slide_out_right
                        )
                        .replace(R.id.fragment_container, gigAcceptanceFragment)
                        .addToBackStack(null)
                        .commit()
                }
            }
        }
    }
    override fun getItemViewType(position: Int): Int {
        val currentUser = FirebaseAuth.getInstance().currentUser
        return if (showMyGigs && currentUser != null && items[position].userId == currentUser.uid) {
            VIEW_TYPE_GIG
        } else {
            VIEW_TYPE_DISCOVER
        }
    }
    inner class GigViewHolder(private val binding: RowGigBinding) : RecyclerView.ViewHolder(binding.root) {

        init {
            val deleteButton: ImageView = itemView.findViewById(R.id.btnDelete)
            deleteButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val gig = items[position]
                    val userId = FirebaseAuth.getInstance().currentUser?.uid
                    if(userId != null) {
                        deleteGig(position, UUID.fromString(gig.id))
                    }

                }
            }
        }
        fun bind(gig: Gig, isOverdue: Boolean) {
            with(binding) {
                gigTitle.text = gig.title
                gigDescription.text = gig.description.take(50)
                gigTime.text = String.format("%s%s","This posted: ", gig.startDate.toDate().toString())
                overdueTextView.visibility = if (isOverdue) View.VISIBLE else View.GONE
                gigBudget.text = String.format("%s%s", "Rate: $", gig.gigBudget.toString())
                btnDelete.visibility = View.VISIBLE
                catTagOne.text = gig.catTagOne
                catTagOne.visibility = if (gig.catTagOne.isEmpty()) View.GONE else View.VISIBLE

                catTagTwo.text = gig.catTagTwo
                catTagTwo.visibility = if (gig.catTagTwo.isEmpty()) View.GONE else View.VISIBLE

                catTagThree.text = gig.catTagThree
                catTagThree.visibility = if (gig.catTagThree.isEmpty()) View.GONE else View.VISIBLE

                catTagFour.text = gig.catTagFour
                catTagFour.visibility = if (gig.catTagFour.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }
    fun updateData(newItems: List<Gig>) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val userGigs = mutableListOf<Gig>()
        val otherGigs = mutableListOf<Gig>()

        for (gig in newItems) {
            if (currentUser != null && gig.userId == currentUser.uid) {
                userGigs.add(gig)
            } else {
                otherGigs.add(gig)
            }
        }

        val sortedItems = userGigs + otherGigs
        items = sortedItems
        allGigs = sortedItems.toMutableList()
        notifyDataSetChanged()
    }

    private fun deleteGig(position: Int, id: UUID) {
        val discoverController = DiscoverController()
        discoverController.deleteUserGigs(id)
            .addOnSuccessListener {
                // Gig deleted successfully from Firestore
                val updatedItems = items.toMutableList()
                updatedItems.removeAt(position)
                val updatedAllGigs = allGigs.toMutableList()
                updatedAllGigs.removeAt(position)
                allGigs = updatedAllGigs
                items = updatedItems
                notifyDataSetChanged()
            }
            .addOnFailureListener { exception ->
                ErrorAndValidation().checkCodeForError { Throwable("Error deleting gig") }
            }
    }
    private fun isGigOverdue(gig: Gig): Boolean {
        val currentTimestamp = Timestamp.now()
        val estimatedCompletionTimestamp = Timestamp(gig.startDate.seconds + gig.estimatedCompletionTime * 24 * 60 * 60, 0)
        return currentTimestamp.compareTo(estimatedCompletionTimestamp) > 0
    }
}
