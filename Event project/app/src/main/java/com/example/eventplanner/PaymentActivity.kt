package com.example.eventplanner

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.*

class PaymentActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var servicesPriceContainer: LinearLayout
    private lateinit var txtTotalCheckoutAmount: TextView
    private lateinit var txtAdvanceRequiredAmount: TextView
    private var bookingId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_payment)

        servicesPriceContainer = findViewById(R.id.servicesPriceContainer)
        txtTotalCheckoutAmount = findViewById(R.id.txtTotalCheckoutAmount)
        txtAdvanceRequiredAmount = findViewById(R.id.txtAdvanceRequiredAmount)

        findViewById<View>(R.id.btnBackPayment).setOnClickListener { finish() }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.paymentRootLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        bookingId = intent.getStringExtra("BOOKING_ID") ?: ""

        if (bookingId.isNotEmpty()) {
            databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/")
                .getReference("bookings").child(bookingId)

            fetchDetailedServicePrices()
        } else {
            Toast.makeText(this, "Invalid Booking Record ID Reference", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun fetchDetailedServicePrices() {
        databaseReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                servicesPriceContainer.removeAllViews()
                val layoutContext = servicesPriceContainer.context

                var servicesSubTotal = 0.0
                val pricesMapSnapshot = snapshot.child("allottedPrices")

                // 1. Loop and Render each individual service item cost
                if (pricesMapSnapshot.exists() && pricesMapSnapshot.hasChildren()) {
                    for (priceChild in pricesMapSnapshot.children) {
                        val serviceCategoryName = priceChild.key ?: "Service Item"
                        val dynamicServiceCost = priceChild.getValue()?.toString()?.toDoubleOrNull() ?: 0.0

                        servicesSubTotal += dynamicServiceCost
                        addReceiptRow(layoutContext, serviceCategoryName, dynamicServiceCost, false)
                    }
                }

                // 2. 🔢 MATHEMATICAL FINANCIAL CALCULATIONS VALVE
                val serviceFeeTenPercent = servicesSubTotal * 0.10
                val grandTotalWithFees = servicesSubTotal + serviceFeeTenPercent
                val advancePayAmountThirtyPercent = grandTotalWithFees * 0.30

                // 3. Render the 10% Service Fee row item dynamically
                addReceiptRow(layoutContext, "Service Fee (10%)", serviceFeeTenPercent, false)

                // 4. Push aggregated calculation payloads back into native text views
                txtTotalCheckoutAmount.text = "₹${String.format("%.2f", grandTotalWithFees)}"
                txtAdvanceRequiredAmount.text = "₹${String.format("%.2f", advancePayAmountThirtyPercent)}"

                // Update the checkout action button text dynamically
                val btnFinalizePaymentGate = findViewById<TextView>(R.id.btnFinalizePaymentGate)
                btnFinalizePaymentGate.text = "PAY 30% ADVANCE: ₹${String.format("%.2f", advancePayAmountThirtyPercent)}"
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@PaymentActivity, "Data Stream Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Helper function to dynamically add cleanly structured pricing rows
    private fun addReceiptRow(context: android.content.Context, name: String, amount: Double, isBold: Boolean) {
        val rowLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 10, 0, 10) }
        }

        val txtServiceName = TextView(context).apply {
            text = name
            textSize = 14f
            setTextColor(Color.parseColor("#424242"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            if (isBold) setTypeface(null, Typeface.BOLD)
        }

        val txtServicePriceValue = TextView(context).apply {
            text = "₹${String.format("%.2f", amount)}"
            textSize = 14f
            setTextColor(Color.BLACK)
            if (isBold) setTypeface(null, Typeface.BOLD) else setTypeface(null, Typeface.NORMAL)
        }

        rowLayout.addView(txtServiceName)
        rowLayout.addView(txtServicePriceValue)
        servicesPriceContainer.addView(rowLayout)
    }
}