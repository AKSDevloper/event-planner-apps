package com.example.eventplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.eventplanner.databinding.ActivitySignupAcitivityBinding
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class SignupAcitivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupAcitivityBinding
    private lateinit var databaseReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignupAcitivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        databaseReference = FirebaseDatabase.getInstance().getReference("users")

        binding.signupButton.setOnClickListener {
            val username = binding.signupUsername.text.toString().trim()
            val password = binding.signupPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = databaseReference.push().key ?: username
            val userClass = UserData(userId, username, password)

            databaseReference.child(username).setValue(userClass)
                .addOnSuccessListener {
                    Toast.makeText(this, "Signup Successful", Toast.LENGTH_SHORT).show()

                    val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                    val editor = sharedPreferences.edit()
                    editor.putBoolean("IS_LOGGED_IN", true)
                    editor.putString("USER_NAME", username)
                    editor.apply()

                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("USER_NAME", username)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { error ->
                    Toast.makeText(this, "Signup Failed: ${error.message}", Toast.LENGTH_SHORT).show()
                }
        }

        binding.loginRedirect.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}