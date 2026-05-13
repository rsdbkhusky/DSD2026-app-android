package com.dsd.m1.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.dsd.s1.R
import org.json.JSONObject

class SessionFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_session, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val btnModeSim = view.findViewById<Button>(R.id.btnModeSim)
        val btnModeReal = view.findViewById<Button>(R.id.btnModeReal)
        val modeStatus = view.findViewById<TextView>(R.id.modeStatus)
        val bleAddresses = view.findViewById<EditText>(R.id.bleAddresses)
        val btnApply = view.findViewById<Button>(R.id.btnApplySensors)
        val bleConfigStatus = view.findViewById<TextView>(R.id.bleConfigStatus)
        val exerciseType = view.findViewById<EditText>(R.id.exerciseType)
        val bindMode = view.findViewById<Spinner>(R.id.bindMode)
        val sensorMapping = view.findViewById<EditText>(R.id.sensorMapping)
        val btnStart = view.findViewById<Button>(R.id.btnStart)
        val btnStop = view.findViewById<Button>(R.id.btnStop)
        val sessionStatus = view.findViewById<TextView>(R.id.sessionStatus)

        // Binding mode spinner
        val bindModes = arrayOf(
            "Back-mount: mounting face on limb (roll+pitch)",
            "Connector-mount: connector edge along limb (roll+pitch+yaw)",
            "Screen-mount: component-face normal along limb (roll+pitch)"
        )
        val bindValues = arrayOf("back", "port", "screen")
        bindMode.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, bindModes)

        // Mode buttons
        btnModeSim.setOnClickListener {
            viewModel.setMode(true)
        }
        btnModeReal.setOnClickListener {
            viewModel.setMode(false)
        }

        viewModel.useSimulator.observe(viewLifecycleOwner) { sim ->
            btnModeSim.alpha = if (sim) 1f else 0.5f
            btnModeReal.alpha = if (sim) 0.5f else 1f
            modeStatus.text = if (sim) "Mode: Simulator" else "Mode: Real BLE"
        }
        viewModel.realAvailable.observe(viewLifecycleOwner) { available ->
            btnModeReal.isEnabled = available
        }

        // BLE config
        btnApply.setOnClickListener {
            val text = bleAddresses.text.toString().trim()
            val addrs = text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (addrs.isEmpty()) {
                bleConfigStatus.text = "Enter at least one MAC address"
                return@setOnClickListener
            }
            viewModel.configureSensors(addrs)
            bleConfigStatus.text = "Configured ${addrs.size} sensor(s)"
        }

        // Start/Stop
        btnStart.setOnClickListener {
            val mappingJson = sensorMapping.text.toString().trim()
            val mapping = try {
                val json = JSONObject(mappingJson)
                val map = mutableMapOf<String, String>()
                for (key in json.keys()) { map[key] = json.getString(key) }
                map
            } catch (_: Exception) {
                viewModel.addLog("Invalid sensor mapping JSON")
                emptyMap()
            }

            val payloadStatus = exerciseType.text.toString().trim() + "-" + bindValues[bindMode.selectedItemPosition]
            viewModel.startSession(mapping, payloadStatus)
        }

        btnStop.setOnClickListener {
            viewModel.stopSession()
        }

        viewModel.isSessionActive.observe(viewLifecycleOwner) { active ->
            btnStart.isEnabled = !active
            btnStop.isEnabled = active
        }

        viewModel.sessionStatusText.observe(viewLifecycleOwner) { text ->
            sessionStatus.text = text
        }
    }
}
