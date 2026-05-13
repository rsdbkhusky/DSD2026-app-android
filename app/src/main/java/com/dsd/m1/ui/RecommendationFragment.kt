package com.dsd.m1.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dsd.m1.ui.adapter.RecommendationAdapter
import com.dsd.s1.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RecommendationFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()
    private val adapter = RecommendationAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_recommendation, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val btnLoad = view.findViewById<Button>(R.id.btnLoadReco)
        val recoList = view.findViewById<RecyclerView>(R.id.recoList)
        val recoStatus = view.findViewById<TextView>(R.id.recoStatus)

        recoList.layoutManager = LinearLayoutManager(context)
        recoList.adapter = adapter

        btnLoad.setOnClickListener {
            val token = viewModel.authToken.value
            val uid = viewModel.userId.value
            if (token == null || uid == null) {
                recoStatus.text = "Not logged in"
                return@setOnClickListener
            }

            viewModel.viewModelScope.launch(Dispatchers.IO) {
                try {
                    val result = viewModel.apiClient.getEngineRecommendations(uid, token)
                    @Suppress("UNCHECKED_CAST")
                    val suggestions = result["suggestions"] as? List<Map<String, Any?>> ?: emptyList()
                    activity?.runOnUiThread {
                        if (suggestions.isNotEmpty()) {
                            adapter.submitList(suggestions)
                            recoStatus.text = "Loaded ${suggestions.size} recommendation(s)"
                        } else {
                            recoStatus.text = "No recommendations available yet"
                        }
                    }
                    viewModel.addLog("Recommendations loaded")
                } catch (e: Exception) {
                    activity?.runOnUiThread {
                        recoStatus.text = "Failed: ${e.message}"
                    }
                    viewModel.addLog("Load recommendations failed: ${e.message}")
                }
            }
        }
    }
}
