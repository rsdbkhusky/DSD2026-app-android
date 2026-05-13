package com.dsd.m1.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.dsd.s1.R

class RecommendationAdapter : RecyclerView.Adapter<RecommendationAdapter.VH>() {
    private val items = mutableListOf<Map<String, Any?>>()

    fun submitList(list: List<Map<String, Any?>>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_recommendation, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        holder.joint.text = r["joint"]?.toString() ?: ""
        holder.accuracy.text = "${r["accuracy_percent"]}%"
        holder.priority.text = r["priority"]?.toString() ?: ""
        holder.suggestion.text = r["suggestion"]?.toString() ?: ""
    }

    override fun getItemCount() = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val joint: TextView = v.findViewById(R.id.colJoint)
        val accuracy: TextView = v.findViewById(R.id.colAccuracy)
        val priority: TextView = v.findViewById(R.id.colPriority)
        val suggestion: TextView = v.findViewById(R.id.colSuggestion)
    }
}
