package com.dsd.m1.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.dsd.s1.R

class LogFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_log, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val logText = view.findViewById<TextView>(R.id.logTextView)
        val scrollView = view.findViewById<ScrollView>(R.id.logScrollView)
        val btnClear = view.findViewById<Button>(R.id.btnClearLog)

        viewModel.logMessages.observe(viewLifecycleOwner) { msgs ->
            logText.text = msgs.joinToString("\n")
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        }

        btnClear.setOnClickListener {
            viewModel.logMessages.value?.clear()
            logText.text = ""
        }
    }
}
