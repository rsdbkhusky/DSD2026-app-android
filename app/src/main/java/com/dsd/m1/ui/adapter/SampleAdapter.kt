package com.dsd.m1.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dsd.m1.util.TimeUtil
import com.dsd.s1.R
import com.dsd.s1.model.SensorSample

class SampleAdapter : RecyclerView.Adapter<SampleAdapter.VH>() {
    private val items = mutableListOf<SensorSample>()

    fun submitList(list: List<SensorSample>) {
        items.clear()
        items.addAll(list.takeLast(20))
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_sensor_sample, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val s = items[items.size - 1 - position] // newest first
        holder.time.text = TimeUtil.msToTimeString(s.timestamp)
        holder.sensor.text = s.deviceName
        holder.roll.text = "%.1f".format(s.roll)
        holder.pitch.text = "%.1f".format(s.pitch)
        holder.yaw.text = "%.1f".format(s.yaw)
        holder.accX.text = "%.3f".format(s.accX)
        holder.accY.text = "%.3f".format(s.accY)
        holder.accZ.text = "%.3f".format(s.accZ)
        holder.gyroX.text = "%.1f".format(s.gyroX)
        holder.gyroY.text = "%.1f".format(s.gyroY)
        holder.gyroZ.text = "%.1f".format(s.gyroZ)
    }

    override fun getItemCount() = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val time: TextView = v.findViewById(R.id.colTime)
        val sensor: TextView = v.findViewById(R.id.colSensor)
        val roll: TextView = v.findViewById(R.id.colRoll)
        val pitch: TextView = v.findViewById(R.id.colPitch)
        val yaw: TextView = v.findViewById(R.id.colYaw)
        val accX: TextView = v.findViewById(R.id.colAccX)
        val accY: TextView = v.findViewById(R.id.colAccY)
        val accZ: TextView = v.findViewById(R.id.colAccZ)
        val gyroX: TextView = v.findViewById(R.id.colGyroX)
        val gyroY: TextView = v.findViewById(R.id.colGyroY)
        val gyroZ: TextView = v.findViewById(R.id.colGyroZ)
    }
}
