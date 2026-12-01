package edu.swin.rentacar

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import com.google.android.material.slider.Slider
import edu.swin.rentacar.model.BookingRules
import edu.swin.rentacar.model.Car

/**
 * Lets the user pick 1–7 days for a car. Returns RESULT_OK with the car and days on Save;
 * Back (button or system back) returns RESULT_CANCELED, which MainActivity treats as "not booked".
 */
class DetailActivity : AppCompatActivity() {

    private lateinit var tvSummary: TextView
    private lateinit var sliderDays: Slider

    private lateinit var car: Car
    private var balance: Int = BookingRules.STARTING_BALANCE

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val passedCar = IntentCompat.getParcelableExtra(intent, MainActivity.EXTRA_CAR, Car::class.java)
        if (passedCar == null) {
            // Launched without a car: nothing to show.
            finish()
            return
        }
        car = passedCar
        balance = intent.getIntExtra(MainActivity.EXTRA_BALANCE, BookingRules.STARTING_BALANCE)

        setContentView(R.layout.activity_detail)
        findViewById<View>(R.id.root).applySystemBarPadding()

        findViewById<ImageView>(R.id.imgCarDetail).apply {
            setImageResource(car.imageRes)
            contentDescription = getString(R.string.car_full_fmt, car.name, car.model, car.year)
        }
        findViewById<TextView>(R.id.tvTitle).text =
            getString(R.string.car_title_fmt, car.name, car.model)
        findViewById<TextView>(R.id.tvSubtitle).text = getString(R.string.year_fmt, car.year)
        findViewById<RatingBar>(R.id.ratingBarDetail).rating = car.rating
        findViewById<TextView>(R.id.tvKmDetail).text = getString(R.string.km_fmt, car.kilometres)
        findViewById<TextView>(R.id.tvDailyCost).text =
            getString(R.string.cost_per_day_fmt, car.dailyCost)

        tvSummary = findViewById(R.id.tvDays)
        sliderDays = findViewById(R.id.sliderDays)
        sliderDays.valueFrom = BookingRules.MIN_DAYS.toFloat()
        sliderDays.valueTo = BookingRules.MAX_DAYS.toFloat()
        // The slider restores its own value after rotation; the listener keeps the summary in sync.
        sliderDays.addOnChangeListener { _, _, _ -> updateSummary() }
        updateSummary()

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { save() }
    }

    private fun selectedDays() = sliderDays.value.toInt()

    private fun updateSummary() {
        val days = selectedDays()
        tvSummary.text = getString(
            R.string.rental_meta_fmt,
            resources.getQuantityString(R.plurals.days, days, days),
            BookingRules.totalCost(car, days)
        )
    }

    private fun save() {
        val days = selectedDays()
        val error = when (BookingRules.check(car, days, balance)) {
            BookingRules.Result.OK -> null
            BookingRules.Result.OVER_LIMIT -> R.string.err_limit_400
            BookingRules.Result.INSUFFICIENT_BALANCE -> R.string.err_insufficient
            BookingRules.Result.ALREADY_RENTED -> R.string.err_already_rented
            BookingRules.Result.INVALID_DAYS -> R.string.not_booked
        }
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            return
        }
        setResult(RESULT_OK, Intent().apply {
            putExtra(MainActivity.EXTRA_CAR, car)
            putExtra(MainActivity.EXTRA_DAYS, days)
        })
        finish()
    }
}
