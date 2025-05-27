/*
Copyright Brock Lynch 2023-2024

This file is part of AIPitStop.

AIPitStop is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

AIPitStop is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with AIPitStop. If not, see <https://www.gnu.org/licenses/>.
*/

package com.aipitstop.aipitstop

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aipitstop.aipitstop.databinding.RowChatReceiverBinding
import com.aipitstop.aipitstop.databinding.RowChatSentBinding
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatAdapter(var chatMessages: List<ChatDataModel>, private val currentUserId: String) :
RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        const val VIEW_TYPE_SENT = 1
        const val VIEW_TYPE_RECEIVED = 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SENT -> {
                val binding = RowChatSentBinding.inflate(layoutInflater, parent, false)
                SentMessageViewHolder(binding)
            }
            VIEW_TYPE_RECEIVED -> {
                val binding = RowChatReceiverBinding.inflate(layoutInflater, parent, false)
                ReceivedMessageViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }


    override fun getItemCount(): Int = chatMessages.size

    override fun getItemViewType(position: Int): Int {
        return if (chatMessages[position].userId == currentUserId) {
            VIEW_TYPE_SENT
        } else {
            VIEW_TYPE_RECEIVED
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val chatMessage = chatMessages[position]
        when (holder) {
            is SentMessageViewHolder -> holder.bind(chatMessage)
            is ReceivedMessageViewHolder -> holder.bind(chatMessage)
        }
    }
    class SentMessageViewHolder(private val binding: RowChatSentBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(chatMessage: ChatDataModel) {
                binding.apply {
                    // Assuming RowChatBinding has these fields. Adjust according to your layout.
                    txtSenderMessage.text = chatMessage.txtSenderMessage
                    chatSenderName.text = chatMessage.chatSenderName
                    if (chatMessage.profileImageUri.isNullOrEmpty() || chatMessage.profileImageUri == "anonymous") {
                        binding.senderImage.setImageResource(R.drawable.anonymous)
                    } else {
                        // Load the image from URI (e.g., using Glide or Picasso)
                        Glide.with(binding.senderImage.context)
                            .load(chatMessage.profileImageUri)
                            .into(binding.senderImage)
                    }
                    val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                    val date = Date(chatMessage.timestamp.toString())
                    val dateString = dateFormat.format(date)
                    dateSender.text = dateString
                }
            }
    }

    class ReceivedMessageViewHolder(private val binding: RowChatReceiverBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(chatMessage: ChatDataModel) {
            binding.apply {
                // Bind your received message data here
                chatReceiverName.text = chatMessage.chatReceiverName
                txtReceiverMessage.text = chatMessage.txtReceiverMessage
                if (chatMessage.profileImageUri.isNullOrEmpty() || chatMessage.profileImageUri == "anonymous") {
                    binding.receiverImage.setImageResource(R.drawable.anonymous)
                } else {
                    // Load the image from URI (e.g., using Glide or Picasso)
                    Glide.with(binding.receiverImage.context)
                        .load(chatMessage.profileImageUri)
                        .into(binding.receiverImage)
                }
                val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                val date = Date(chatMessage.timestamp.toString())
                val dateString = dateFormat.format(date)
                dateReceiver.text = dateString
            }
        }
    }
    // Optionally, add a method to update the dataset of the adapter
    // Function to update the dataset of the adapter
    // Method to update data
    fun updateData(newMessages: List<ChatDataModel>) {
        chatMessages = newMessages.toList()
        notifyDataSetChanged()
    }
    // Function to add a message
}