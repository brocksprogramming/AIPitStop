package com.aipitstop.aipitstop

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class NotificationSpinnerAdapter(
    context: Context,
    private val notifications: List<NotificationItem>,
    private val viewModel: DiscoverViewModel
) : ArrayAdapter<NotificationItem>(context, 0, notifications) {

    override fun getItemId(position: Int): Long {
        return notifications[position].id.hashCode().toLong()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(android.R.layout.simple_spinner_item, parent, false)
        val notificationItem = notifications[position]

        val notificationText = view.findViewById<TextView>(android.R.id.text1)
        notificationText.text = notificationItem.username

        return view
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.notification_spinner, parent, false)
        val notificationBody = view.findViewById<LinearLayout>(R.id.notificationBody)
        val notificationItem = notifications[position]

        val deleteButton = view.findViewById<ImageButton>(R.id.deleteButton)
        deleteButton.setOnClickListener {
            viewModel.deleteNotification(notificationItem.id, notificationItem.gigId, notificationItem.freelancerId, notificationItem.type, notificationItem.timeStamp)
        }
        notificationBody.setOnClickListener {
            val chatFragment = ChatFragment(notificationItem.freelancerId)
            val fragmentManager = (context as AppCompatActivity).supportFragmentManager
            fragmentManager.beginTransaction()
                .replace(R.id.fragment_container, chatFragment)
                .commit()
        }
        val notificationText = view.findViewById<TextView>(R.id.notificationText)
        notificationText.text = notificationItem.username

        return view
    }
}