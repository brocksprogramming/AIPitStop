package com.aipitstop.aipitstop

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp

class ChatGPTMessageAdapter(private var messages: List<ChatGPTMessage>) : RecyclerView.Adapter<ChatGPTMessageAdapter.ChatMessageViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatMessageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.row_chatgpt_message, parent, false)
        return ChatMessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatMessageViewHolder, position: Int) {
        val message = messages[position]
        holder.bind(message)
    }

    override fun getItemCount(): Int = messages.size

    fun setMessages(newMessages: List<ChatGPTMessage>) {
        messages = newMessages
        notifyDataSetChanged()
    }

    inner class ChatMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMessage: TextView = itemView.findViewById(R.id.tv_message)
        private val tvTime: TextView = itemView.findViewById(R.id.tv_timestamp)
        init {
            tvMessage.setOnLongClickListener {
                val clipboardManager =
                    itemView.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clipData = ClipData.newPlainText("text", tvMessage.text)
                clipboardManager.setPrimaryClip(clipData)
                Toast.makeText(itemView.context, "Text copied to clipboard", Toast.LENGTH_SHORT)
                    .show()
                true
            }
        }


        fun bind(message: ChatGPTMessage) {
            tvMessage.text = ErrorAndValidation().sanitizeString(message.content)
            tvTime.text = String.format("%s%s","This posted: ", Timestamp.now().toDate().toString())
        }
    }
}