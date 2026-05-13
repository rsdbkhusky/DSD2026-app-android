package com.dsd.m1.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.dsd.s1.R
import com.google.android.material.textfield.TextInputEditText

class AuthFragment : Fragment() {

    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_auth, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val loginEmail = view.findViewById<TextInputEditText>(R.id.loginEmail)
        val loginPassword = view.findViewById<TextInputEditText>(R.id.loginPassword)
        val btnLogin = view.findViewById<Button>(R.id.btnLogin)
        val regName = view.findViewById<TextInputEditText>(R.id.regName)
        val regEmail = view.findViewById<TextInputEditText>(R.id.regEmail)
        val regPassword = view.findViewById<TextInputEditText>(R.id.regPassword)
        val btnRegister = view.findViewById<Button>(R.id.btnRegister)
        val authStatus = view.findViewById<TextView>(R.id.authStatus)

        btnLogin.setOnClickListener {
            viewModel.login(
                loginEmail.text.toString().trim(),
                loginPassword.text.toString()
            )
        }

        btnRegister.setOnClickListener {
            viewModel.register(
                regName.text.toString().trim(),
                regEmail.text.toString().trim(),
                regPassword.text.toString()
            )
        }

        viewModel.userName.observe(viewLifecycleOwner) { name ->
            val uid = viewModel.userId.value
            if (name != null) {
                authStatus.text = "Logged in as $name (ID: $uid)"
                authStatus.setBackgroundColor(0xFFD5F5E3.toInt())
                authStatus.setTextColor(0xFF27AE60.toInt())
            }
        }
    }
}
