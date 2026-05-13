package com.dsd.m1.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dsd.m1.ui.adapter.AngleAdapter
import com.dsd.m1.ui.adapter.ErrorAdapter
import com.dsd.m1.ui.adapter.SampleAdapter
import com.dsd.s1.R
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet

class DataFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()
    private val sampleAdapter = SampleAdapter()
    private val angleAdapter = AngleAdapter()
    private val errorAdapter = ErrorAdapter()

    private val JOINT_COLORS = intArrayOf(
        Color.parseColor("#3498db"), Color.parseColor("#e74c3c"),
        Color.parseColor("#27ae60"), Color.parseColor("#f39c12"),
        Color.parseColor("#9b59b6"), Color.parseColor("#1abc9c"),
        Color.parseColor("#e67e22"), Color.parseColor("#2c3e50")
    )

    private lateinit var chart: LineChart

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_data, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val valSamples = view.findViewById<TextView>(R.id.valSamples)
        val valAngles = view.findViewById<TextView>(R.id.valAngles)
        val valErrors = view.findViewById<TextView>(R.id.valErrors)
        val jointAngleGrid = view.findViewById<RecyclerView>(R.id.jointAngleGrid)
        chart = view.findViewById(R.id.angleLineChart)
        val sampleList = view.findViewById<RecyclerView>(R.id.sampleList)
        val angleList = view.findViewById<RecyclerView>(R.id.angleList)
        val errorList = view.findViewById<RecyclerView>(R.id.errorList)

        // Setup RecyclerViews
        sampleList.layoutManager = LinearLayoutManager(context)
        sampleList.adapter = sampleAdapter
        angleList.layoutManager = LinearLayoutManager(context)
        angleList.adapter = angleAdapter
        errorList.layoutManager = LinearLayoutManager(context)
        errorList.adapter = errorAdapter
        jointAngleGrid.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        // Setup chart
        setupChart()

        // Observe counters
        viewModel.totalSamples.observe(viewLifecycleOwner) { valSamples.text = it.toString() }
        viewModel.totalAngles.observe(viewLifecycleOwner) { valAngles.text = it.toString() }
        viewModel.totalErrors.observe(viewLifecycleOwner) { valErrors.text = it.toString() }

        // Observe data
        viewModel.latestSamples.observe(viewLifecycleOwner) { sampleAdapter.submitList(it) }
        viewModel.latestAngles.observe(viewLifecycleOwner) { angleAdapter.submitList(it) }
        viewModel.latestErrors.observe(viewLifecycleOwner) { errorAdapter.submitList(it) }

        // Observe angle history for chart
        viewModel.angleHistoryUpdated.observe(viewLifecycleOwner) { updateChart() }

        // Observe current angles for cards
        viewModel.currentAngles.observe(viewLifecycleOwner) { angles ->
            updateJointCards(jointAngleGrid, angles)
        }
    }

    private fun setupChart() {
        chart.description.isEnabled = false
        chart.setTouchEnabled(true)
        chart.setScaleEnabled(true)
        chart.setPinchZoom(true)
        chart.xAxis.granularity = 1f
        chart.axisRight.isEnabled = false
        chart.legend.form = Legend.LegendForm.LINE
        chart.data = LineData()
    }

    private fun updateChart() {
        val lineData = LineData()
        var idx = 0
        for ((jointName, points) in viewModel.angleHistory) {
            val entries = points.map { Entry(it.first, it.second) }
            val dataSet = LineDataSet(entries, jointName)
            val color = JOINT_COLORS[idx % JOINT_COLORS.size]
            dataSet.color = color
            dataSet.setCircleColor(color)
            dataSet.lineWidth = 2f
            dataSet.circleRadius = 0f
            dataSet.setDrawCircles(false)
            dataSet.setDrawValues(false)
            lineData.addDataSet(dataSet)
            idx++
        }
        chart.data = lineData
        chart.notifyDataSetChanged()
        chart.invalidate()
    }

    private fun updateJointCards(rv: RecyclerView, angles: Map<String, Double>) {
        if (angles.isEmpty()) return
        rv.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            val joints = angles.keys.toList()
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val v = LayoutInflater.from(parent.context).inflate(R.layout.item_joint_card, parent, false)
                return object : RecyclerView.ViewHolder(v) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val joint = joints[position]
                val angle = angles[joint] ?: 0.0
                holder.itemView.findViewById<TextView>(R.id.angleValue).text = "%.1f\u00B0".format(angle)
                holder.itemView.findViewById<TextView>(R.id.jointName).text = joint
            }
            override fun getItemCount() = joints.size
        }
    }
}
