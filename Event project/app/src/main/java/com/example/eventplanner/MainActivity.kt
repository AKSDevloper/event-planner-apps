package com.example.eventplanner

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import com.google.firebase.database.*
import java.util.HashSet

class MainActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("bookings")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainScrollView)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val greetingText = findViewById<TextView>(R.id.greetingText)
        val bookingsContainer = findViewById<LinearLayout>(R.id.bookingsContainer)

        val sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val loggedInUser = intent.getStringExtra("USER_NAME") ?: sharedPreferences.getString("USER_NAME", "") ?: ""

        if (loggedInUser.isNotEmpty()) {
            greetingText.text = "Hi, $loggedInUser! 👋"
            fetchAllUserBookings(loggedInUser, bookingsContainer)
        } else {
            greetingText.text = "Hi! 👋"
        }

        // Action Bindings for Dashboard Hero Button Taps
        findViewById<MaterialCardView>(R.id.planEventButton).setOnClickListener { openPlanEventScreen(loggedInUser) }
        findViewById<LinearLayout>(R.id.navPlanEvent).setOnClickListener { openPlanEventScreen(loggedInUser) }

        // BROWSE CATEGORIES "VIEW ALL" ACTION CLICK HOOK
        val viewAllCategoriesText = findViewById<TextView>(R.id.viewAllCategoriesText)
        viewAllCategoriesText.setOnClickListener {
            val intent = Intent(this, AllCategoriesActivity::class.java).apply {
                putExtra("USER_NAME", loggedInUser)
            }
            startActivity(intent)
        }

        // INDIVIDUAL CATEGORY CAPSULE TAPS REDIRECTING TO BOOKING FORM
        findViewById<CardView>(R.id.cardPhotography).setOnClickListener { openPlanEventScreen(loggedInUser) }
        findViewById<CardView>(R.id.cardCatering).setOnClickListener { openPlanEventScreen(loggedInUser) }
        findViewById<CardView>(R.id.cardDecoration).setOnClickListener { openPlanEventScreen(loggedInUser) }
        findViewById<CardView>(R.id.cardEntertainment).setOnClickListener { openPlanEventScreen(loggedInUser) }

        // BOTTOM NAV ROUTE HOOKS
        findViewById<LinearLayout>(R.id.navBookings).setOnClickListener {
            val intent = Intent(this, BookingsActivity::class.java).apply {
                putExtra("USER_NAME", loggedInUser)
            }
            startActivity(intent)
        }

        findViewById<LinearLayout>(R.id.navProfile).setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                putExtra("USER_NAME", loggedInUser)
            }
            startActivity(intent)
        }
    }

    private fun openPlanEventScreen(user: String) {
        val intent = Intent(this, BookingActivity::class.java).apply { putExtra("USER_NAME", user) }
        startActivity(intent)
    }

    private fun fetchAllUserBookings(username: String, container: LinearLayout) {
        databaseReference.orderByChild("username").equalTo(username)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    container.removeAllViews()
                    val layoutContext = container.context

                    // FIXED STABILITY SHIELD: Explicitly clear screen instantly if snapshot goes blank from a cancellation
                    if (!snapshot.exists() || !snapshot.hasChildren()) {
                        return
                    }

                    for (bookingSnapshot in snapshot.children) {
                        val dbStatus = bookingSnapshot.child("status").getValue(String::class.java) ?: "pending"

                        if (dbStatus.lowercase() == "completed") continue

                        val bookingId = bookingSnapshot.key ?: continue
                        val eventName = bookingSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                        val eventDate = bookingSnapshot.child("eventDate").getValue(String::class.java) ?: ""
                        val eventLocation = bookingSnapshot.child("eventLocation").getValue(String::class.java) ?: ""
                        val isPaid = bookingSnapshot.child("isPaid").getValue(Boolean::class.java) ?: false
                        val adminSetPrice = bookingSnapshot.child("price").getValue()?.toString() ?: "0"

                        val cardView = CardView(layoutContext).apply {
                            radius = 28f
                            cardElevation = 6f
                            setCardBackgroundColor(Color.WHITE)
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 32) }
                        }

                        val cardInnerBaseLayout = LinearLayout(layoutContext).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(36, 36, 36, 36)
                        }

                        val customHeaderContainer = RelativeLayout(layoutContext).apply {
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT)
                        }

                        val titleView = TextView(layoutContext).apply {
                            text = eventName
                            textSize = 16f
                            setTextColor(Color.BLACK)
                            setTypeface(null, Typeface.BOLD)
                            layoutParams = RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT).apply { addRule(RelativeLayout.ALIGN_PARENT_LEFT); addRule(RelativeLayout.CENTER_VERTICAL); setMargins(0, 0, 32, 0) }
                        }
                        customHeaderContainer.addView(titleView)

                        val actionBadgeView = TextView(layoutContext).apply {
                            textSize = 12f
                            setTypeface(null, Typeface.BOLD_ITALIC)
                            setPadding(16, 8, 16, 8)
                            visibility = View.GONE
                            layoutParams = RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT).apply { addRule(RelativeLayout.ALIGN_PARENT_RIGHT); addRule(RelativeLayout.CENTER_VERTICAL) }
                        }
                        customHeaderContainer.addView(actionBadgeView)

                        val detailsView = TextView(layoutContext).apply { text = "$eventDate | $eventLocation"; textSize = 13f; setTextColor(Color.parseColor("#757575")); setPadding(0, 6, 0, 12) }
                        val statusView = TextView(layoutContext).apply { textSize = 12f; setTypeface(null, Typeface.BOLD) }

                        when (dbStatus.lowercase()) {
                            "pending" -> {
                                statusView.text = "Status: Pending Approval"
                                statusView.setTextColor(Color.parseColor("#FF9800"))

                                // CANCEL DESIGN LAYOUT VALVE
                                actionBadgeView.visibility = View.VISIBLE
                                actionBadgeView.text = "Cancel Request ❌"
                                actionBadgeView.setTextColor(Color.parseColor("#D32F2F"))
                                actionBadgeView.setBackgroundColor(Color.parseColor("#FFEBEE"))

                                actionBadgeView.setOnClickListener {
                                    databaseReference.child(bookingId).removeValue()
                                        .addOnSuccessListener {
                                            Toast.makeText(layoutContext, "Booking request canceled successfully.", Toast.LENGTH_SHORT).show()
                                        }
                                        .addOnFailureListener {
                                            Toast.makeText(layoutContext, "Failed to drop request.", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            }
                            "approved", "vendor_accepted" -> {
                                statusView.text = "Status: Approved! Total Cost: ₹$adminSetPrice 🎉"
                                statusView.setTextColor(Color.parseColor("#4CAF50"))

                                actionBadgeView.visibility = View.VISIBLE
                                if (!isPaid) {
                                    actionBadgeView.text = "Tap to Pay 💳"
                                    actionBadgeView.setTextColor(Color.parseColor("#EF5350"))
                                    actionBadgeView.setBackgroundColor(Color.parseColor("#FFEBEE"))
                                    actionBadgeView.setOnClickListener {
                                        val intent = Intent(layoutContext, PaymentActivity::class.java).apply {
                                            putExtra("BOOKING_ID", bookingId)
                                            putExtra("VENDOR_NAME", "Event Operations Team")
                                            putExtra("ADVANCE_CHARGE", adminSetPrice)
                                        }
                                        layoutContext.startActivity(intent)
                                    }
                                } else {
                                    actionBadgeView.text = "Paid ✓"
                                    actionBadgeView.setTextColor(Color.parseColor("#2E7D32"))
                                    actionBadgeView.setBackgroundColor(Color.parseColor("#E8F5E9"))
                                    actionBadgeView.setOnClickListener(null)
                                }

                                val summaryLayout = LinearLayout(layoutContext).apply {
                                    orientation = LinearLayout.VERTICAL
                                    setPadding(24, 24, 24, 24)
                                    setBackgroundColor(Color.parseColor("#E8F5E9"))
                                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 16, 0, 4) }
                                }

                                val vendorHeader = TextView(layoutContext).apply { text = "🤝 ALLOTTED EVENT PARTNER TEAMS"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#2E7D32")); setPadding(0, 0, 0, 12) }
                                summaryLayout.addView(vendorHeader)

                                val vendorsMapSnapshot = bookingSnapshot.child("allottedVendors")
                                if (vendorsMapSnapshot.exists() && vendorsMapSnapshot.hasChildren()) {
                                    val renderedCategoriesList = HashSet<String>()

                                    val allocationCountMap = HashMap<String, Int>()
                                    for (child in vendorsMapSnapshot.children) {
                                        val name = child.getValue(String::class.java) ?: ""
                                        if (name.isNotEmpty()) {
                                            allocationCountMap[name] = allocationCountMap.getOrDefault(name, 0) + 1
                                        }
                                    }

                                    for (serviceChild in vendorsMapSnapshot.children) {
                                        val serviceCategory = serviceChild.key ?: "Service"
                                        val assignedVendorName = serviceChild.getValue(String::class.java) ?: "Unknown"

                                        val localPoolSnapshot = bookingSnapshot.child("suggestedVendorsPool").child(assignedVendorName)
                                        val vendorPhone = localPoolSnapshot.child("phone").getValue(String::class.java) ?: "No Direct Line"

                                        val isMultiTaskVendor = (allocationCountMap[assignedVendorName] ?: 0) > 1
                                        val dynamicScope = if (isMultiTaskVendor) {
                                            "$serviceCategory Field Operations"
                                        } else {
                                            localPoolSnapshot.child("package").getValue(String::class.java) ?: "$serviceCategory Field"
                                        }

                                        if (!renderedCategoriesList.contains(serviceCategory)) {
                                            renderedCategoriesList.add(serviceCategory)

                                            val serviceRowText = TextView(layoutContext).apply {
                                                text = "🛠️ Task: $serviceCategory\n👤 Team: $assignedVendorName\n📞 Contact: $vendorPhone\n📦 Scope: Admin Assigned: $dynamicScope"
                                                textSize = 12.5f
                                                setTextColor(Color.BLACK)
                                                setTypeface(null, Typeface.BOLD)
                                                setPadding(0, 6, 0, 6)
                                                setLineSpacing(0f, 1.2f)
                                            }
                                            summaryLayout.addView(serviceRowText)
                                        }
                                    }
                                }
                                cardInnerBaseLayout.addView(summaryLayout)
                            }
                        }

                        cardInnerBaseLayout.addView(customHeaderContainer, 0)
                        cardInnerBaseLayout.addView(detailsView, 1)
                        cardInnerBaseLayout.addView(statusView, 2)
                        cardView.addView(cardInnerBaseLayout)
                        container.addView(cardView)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }
}