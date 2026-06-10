package com.example.eventpartners

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.database.*

class CompletedActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var completedOrdersContainer: LinearLayout
    private var loggedInVendor: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_completed)

        completedOrdersContainer = findViewById(R.id.completedOrdersContainer)
        findViewById<View>(R.id.btnBackArchive).setOnClickListener { finish() }

        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        loggedInVendor = intent.getStringExtra("USER_NAME") ?: sharedPreferences.getString("USER_NAME", "") ?: ""

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        if (loggedInVendor.isNotEmpty()) {
            fetchCompletedOrders()
        }
    }

    private fun fetchCompletedOrders() {
        databaseReference.child("vendor_bookings").child(loggedInVendor)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    completedOrdersContainer.removeAllViews()
                    val layoutContext = completedOrdersContainer.context

                    if (snapshot.exists() && snapshot.hasChildren()) {
                        for (orderSnapshot in snapshot.children) {
                            val acceptanceStatus = orderSnapshot.child("vendorAcceptanceStatus").getValue(String::class.java) ?: "pending"

                            // ❌ EXCLUSIVITY VALVE: Capture ONLY completed history items here
                            if (acceptanceStatus.lowercase().trim() != "completed") continue

                            val eventName = orderSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                            val eventDate = orderSnapshot.child("eventDate").getValue(String::class.java) ?: "Not Set"
                            val eventLocation = orderSnapshot.child("eventLocation").getValue(String::class.java) ?: "Not Set"
                            val assignedService = orderSnapshot.child("assignedService").getValue(String::class.java) ?: "Service"
                            val allocatedPrice = orderSnapshot.child("allocatedPrice").getValue()?.toString() ?: "0"

                            val cardView = CardView(layoutContext).apply {
                                radius = 16f
                                cardElevation = 4f
                                setCardBackgroundColor(Color.WHITE)
                                layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                ).apply { setMargins(0, 0, 0, 20) }
                            }

                            val innerLayout = LinearLayout(layoutContext).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(24, 24, 24, 24)
                            }

                            val titleView = TextView(layoutContext).apply {
                                text = "COMPLETED: ${eventName.uppercase()}"
                                textSize = 15f
                                setTextColor(Color.parseColor("#4CAF50"))
                                setTypeface(null, Typeface.BOLD)
                            }

                            val detailsView = TextView(layoutContext).apply {
                                text = """
                                    Assigned Service: $assignedService
                                    Received Pay: INR $allocatedPrice
                                    Completed Date: $eventDate
                                    Venue Destination: $eventLocation
                                """.trimIndent()
                                textSize = 13f
                                setTextColor(Color.parseColor("#424242"))
                                setPadding(0, 12, 0, 4)
                                setLineSpacing(0f, 1.3f)
                            }

                            innerLayout.addView(titleView)
                            innerLayout.addView(detailsView)
                            cardView.addView(innerLayout)
                            completedOrdersContainer.addView(cardView)
                        }
                    }

                    if (completedOrdersContainer.childCount == 0) {
                        val txtEmpty = TextView(layoutContext).apply {
                            text = "No completed assignments yet."
                            textSize = 14f
                            setTextColor(Color.GRAY)
                            gravity = Gravity.CENTER
                            setPadding(0, 48, 0, 0)
                        }
                        completedOrdersContainer.addView(txtEmpty)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }
}