package com.dsd.m1.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dsd.m1.util.TimeUtil
import com.dsd.s1.R
import com.dsd.s2.model.TargetAngle

class AngleAdapter : RecyclerView.Adapter<AngleAdapter.VH>() {
    private val items = mutableListOf<TargetAngle>()

    fun submitList(list: List<TargetAngle>) {
        items.addAll(0, list)
        if (items.size > 15) items.subList(15, items.size).clear()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_target_angle, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = items[position]
        holder.time.text = TimeUtil.msToTimeString(a.timestamp)
        holder.joint.text = a.angleID
        holder.angle.text = "%.1f\u00B0".format(a.angle)
    }

    override fun getItemCount() = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val time: TextView = v.findViewById(R.id.colTime)
        val joint: TextView = v.findViewById(R.id.colJoint)
        val angle: TextView = v.findViewById(R.id.colAngle)
    }
}
