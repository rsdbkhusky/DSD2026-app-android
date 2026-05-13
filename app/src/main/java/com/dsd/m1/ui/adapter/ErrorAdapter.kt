package com.dsd.m1.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dsd.m1.util.TimeUtil
import com.dsd.s1.R
import com.dsd.s2.model.ErrorEvent

class ErrorAdapter : RecyclerView.Adapter<ErrorAdapter.VH>() {
    private val items = mutableListOf<ErrorEvent>()

    fun submitList(list: List<ErrorEvent>) {
        items.addAll(0, list)
        if (items.size > 30) items.subList(30, items.size).clear()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_error_event, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val e = items[position]
        holder.time.text = TimeUtil.msToTimeString(e.timestamp)
        holder.sensor.text = e.sensorId ?: "-"
        holder.type.text = e.errorType
        holder.message.text = e.message
    }

    override fun getItemCount() = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val time: TextView = v.findViewById(R.id.colTime)
        val sensor: TextView = v.findViewById(R.id.colSensor)
        val type: TextView = v.findViewById(R.id.colType)
        val message: TextView = v.findViewById(R.id.colMessage)
    }
}
