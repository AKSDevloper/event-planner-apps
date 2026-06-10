package com.example.eventplanner

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// CHANGED: Formatted class definition signature matching file descriptor target 'PortActivity'
class PortActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        val vendorName = intent.getStringExtra("VENDOR_NAME") ?: "Vendor Partner"
        val vendorPrice = intent.getStringExtra("VENDOR_PRICE") ?: "0"
        val packageName = intent.getStringExtra("PACKAGE_NAME") ?: "Custom Event Package"
        val dynamicInclusions = intent.getStringArrayListExtra("INCLUSIONS") ?: ArrayList<String>()

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.parseColor("#F5F7FA"))
        }

        val titleView = TextView(this).apply {
            text = "Quote from $vendorName"
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#673AB7"))
            setPadding(32, 28, 32, 28)
            gravity = Gravity.CENTER_HORIZONTAL
            setTypeface(null, Typeface.BOLD)
        }
        rootLayout.addView(titleView)

        val detailsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 36)
            setBackgroundColor(Color.WHITE)
            elevation = 4f
        }

        val packageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }
        val labelPkg = TextView(this).apply {
            text = "Package"
            textSize = 14f
            setTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valuePkg = TextView(this).apply {
            text = packageName
            textSize = 14f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.END
        }
        packageRow.addView(labelPkg)
        packageRow.addView(valuePkg)
        detailsCard.addView(packageRow)

        val inclusionsHeader = TextView(this).apply {
            text = "Inclusions"
            textSize = 14f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 12)
        }
        detailsCard.addView(inclusionsHeader)

        // FIXED: Replaced standard DKGRAY references with safe color parse strings
        if (dynamicInclusions.isEmpty()) {
            val emptyBullet = TextView(this).apply {
                text = " • Standard service items included"
                textSize = 13f
                setTextColor(Color.parseColor("#555555"))
                setPadding(16, 4, 0, 6)
            }
            detailsCard.addView(emptyBullet)
        } else {
            for (item in dynamicInclusions) {
                val bulletView = TextView(this).apply {
                    text = " • $item"
                    textSize = 13f
                    setTextColor(Color.parseColor("#424242"))
                    setPadding(16, 4, 0, 6)
                }
                detailsCard.addView(bulletView)
            }
        }

        val divider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2).apply { setMargins(0, 24, 0, 24) }
            setBackgroundColor(Color.parseColor("#E0E0E0"))
        }
        detailsCard.addView(divider)

        val cleanPriceString = vendorPrice.replace(",", "").replace("₹", "").trim()
        val totalAmount = cleanPriceString.toDoubleOrNull() ?: 0.0
        val advanceValue = totalAmount * 0.30
        val balanceValue = totalAmount * 0.70

        fun createInvoiceRow(label: String, valStr: String, isBold: Boolean) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 8, 0, 8) }
            val lbl = TextView(this).apply {
                text = label; textSize = 14f; setTextColor(if (isBold) Color.BLACK else Color.parseColor("#555555"))
                if (isBold) setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val vTxt = TextView(this).apply {
                text = "₹$valStr"; textSize = 14f; setTextColor(Color.BLACK); setTypeface(null, Typeface.BOLD); gravity = Gravity.END
            }
            row.addView(lbl)
            row.addView(vTxt)
            detailsCard.addView(row)
        }

        createInvoiceRow("Total Price", vendorPrice, true)
        createInvoiceRow("Advance (30%)", String.format("%,.0f", advanceValue), false)
        createInvoiceRow("Balance", String.format("%,.0f", balanceValue), false)

        rootLayout.addView(detailsCard)

        val btnApproveQuote = Button(this).apply {
            text = "Approve Quote"
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 32, 0, 0) }
            layoutParams = params

            setOnClickListener {
                val intent = Intent(this@PortActivity, PaymentActivity::class.java).apply {
                    putExtra("BOOKING_ID", bookingId)
                    putExtra("VENDOR_NAME", vendorName)
                    putExtra("ADVANCE_CHARGE", String.format("%,.0f", advanceValue))
                }
                startActivity(intent)
            }
        }
        rootLayout.addView(btnApproveQuote)

        setContentView(rootLayout)
    }
}