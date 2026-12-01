package edu.swin.rentacar

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SearchView
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.materialswitch.MaterialSwitch
import edu.swin.rentacar.model.BookingRules
import edu.swin.rentacar.model.Car

class MainActivity : AppCompatActivity() {

    /** All screen state lives here so it survives rotation and the dark-mode toggle. */
    private val vm: RentalViewModel by viewModels()

    private lateinit var tvBalance: TextView
    private lateinit var switchTheme: MaterialSwitch
    private lateinit var searchView: SearchView

    private lateinit var imgCar: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvModelYear: TextView
    private lateinit var ratingBar: RatingBar
    private lateinit var tvKm: TextView
    private lateinit var tvCost: TextView
    private lateinit var btnFavorite: ImageButton
    private lateinit var btnNext: Button
    private lateinit var btnRent: Button

    private lateinit var favAdapter: FavoriteAdapter
    private lateinit var rentedAdapter: RentedAdapter

    private val detailLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(), ::onDetailResult
    )

    companion object {
        const val EXTRA_CAR = "extra_car"
        const val EXTRA_DAYS = "extra_days"
        const val EXTRA_BALANCE = "extra_balance"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).applySystemBarPadding()

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))

        tvBalance = findViewById(R.id.tvBalance)
        switchTheme = findViewById(R.id.switchTheme)
        searchView = findViewById(R.id.searchView)

        imgCar = findViewById(R.id.imgCar)
        tvName = findViewById(R.id.tvName)
        tvModelYear = findViewById(R.id.tvModelYear)
        ratingBar = findViewById(R.id.ratingBar)
        tvKm = findViewById(R.id.tvKm)
        tvCost = findViewById(R.id.tvCost)

        btnFavorite = findViewById(R.id.btnFavorite)
        btnNext = findViewById(R.id.btnNext)
        btnRent = findViewById(R.id.btnRent)

        setUpFavorites()
        setUpRentals()
        setUpSearch()
        setUpThemeSwitch()

        btnNext.setOnClickListener {
            vm.next()
            render()
        }

        // Heart toggles favourites (add/remove)
        btnFavorite.setOnClickListener {
            val car = vm.currentCar ?: return@setOnClickListener
            val added = vm.toggleFavorite(car.id)
            toast(if (added) R.string.added_to_favorites else R.string.removed_from_favorites)
            render()
        }

        btnRent.setOnClickListener {
            val car = vm.currentCar ?: return@setOnClickListener
            detailLauncher.launch(
                Intent(this, DetailActivity::class.java)
                    .putExtra(EXTRA_CAR, car)
                    .putExtra(EXTRA_BALANCE, vm.balance)
            )
        }

        render()
    }

    private fun setUpFavorites() {
        val rvFavorites = findViewById<RecyclerView>(R.id.rvFavorites)
        favAdapter = FavoriteAdapter { car ->
            if (vm.focusCar(car.id)) syncSearchField()
            render()
        }
        rvFavorites.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvFavorites.adapter = favAdapter

        // The list scrolls horizontally, so swipe UP/DOWN to remove (left/right would fight scrolling).
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.UP or ItemTouchHelper.DOWN
        ) {
            override fun onMove(
                rv: RecyclerView, vh: RecyclerView.ViewHolder, tgt: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(vh: RecyclerView.ViewHolder, dir: Int) {
                val car = favAdapter.carAt(vh.bindingAdapterPosition)
                if (car != null) {
                    vm.removeFavorite(car.id)
                    toast(R.string.removed_from_favorites)
                }
                render()
            }
        }).attachToRecyclerView(rvFavorites)
    }

    private fun setUpRentals() {
        val rvRentals = findViewById<RecyclerView>(R.id.rvRentals)
        rentedAdapter = RentedAdapter()
        rvRentals.layoutManager = LinearLayoutManager(this)
        rvRentals.adapter = rentedAdapter

        // Swipe to cancel a rental, with refund
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                rv: RecyclerView, vh: RecyclerView.ViewHolder, tgt: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(vh: RecyclerView.ViewHolder, dir: Int) {
                val rental = vm.cancelRental(vh.bindingAdapterPosition)
                if (rental != null) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.refunded_fmt, rental.totalCost),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                render()
            }
        }).attachToRecyclerView(rvRentals)
    }

    private fun setUpSearch() {
        syncSearchField()
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                vm.updateQuery(newText.orEmpty())
                render()
                return true
            }
        })
    }

    /** Make the search box match the ViewModel (e.g. after the query is cleared in code). */
    private fun syncSearchField() {
        if (searchView.query.toString() != vm.query) searchView.setQuery(vm.query, false)
    }

    private fun setUpThemeSwitch() {
        val nightMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        switchTheme.isChecked = nightMask == Configuration.UI_MODE_NIGHT_YES
        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            // Recreates the activity; state is safe in the ViewModel.
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    /** Pushes ViewModel state to every view. Called after each change. */
    private fun render() {
        tvBalance.text = getString(R.string.balance_fmt, vm.balance)

        val car = vm.currentCar
        if (car != null) showCar(car) else clearCard()
        btnRent.isEnabled = car != null
        btnNext.isEnabled = car != null
        btnFavorite.isEnabled = car != null

        favAdapter.submitList(vm.favorites)
        rentedAdapter.submitList(vm.rentals)
    }

    private fun showCar(car: Car) {
        imgCar.setImageResource(car.imageRes)
        imgCar.contentDescription = getString(R.string.car_full_fmt, car.name, car.model, car.year)
        tvName.text = car.name
        tvModelYear.text = getString(R.string.model_year_fmt, car.model, car.year)
        ratingBar.rating = car.rating
        tvKm.text = getString(R.string.km_fmt, car.kilometres)
        tvCost.text = getString(R.string.cost_per_day_fmt, car.dailyCost)

        val fav = vm.isFavorite(car.id)
        btnFavorite.setImageResource(if (fav) R.drawable.ic_heart else R.drawable.ic_heart_outline)
        btnFavorite.contentDescription =
            getString(if (fav) R.string.remove_from_favorites else R.string.add_to_favorites)
    }

    private fun clearCard() {
        imgCar.setImageResource(R.drawable.car_placeholder)
        imgCar.contentDescription = null
        tvName.text = getString(R.string.no_cars)
        tvModelYear.text = ""
        ratingBar.rating = 0f
        tvKm.text = ""
        tvCost.text = ""
        btnFavorite.setImageResource(R.drawable.ic_heart_outline)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val checkedId = when (vm.sort) {
            RentalViewModel.Sort.NONE -> R.id.action_sort_default
            RentalViewModel.Sort.RATING -> R.id.action_sort_rating
            RentalViewModel.Sort.YEAR -> R.id.action_sort_year
            RentalViewModel.Sort.COST -> R.id.action_sort_cost
        }
        menu.findItem(checkedId)?.isChecked = true
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val sort = when (item.itemId) {
            R.id.action_sort_default -> RentalViewModel.Sort.NONE
            R.id.action_sort_rating -> RentalViewModel.Sort.RATING
            R.id.action_sort_year -> RentalViewModel.Sort.YEAR
            R.id.action_sort_cost -> RentalViewModel.Sort.COST
            else -> return super.onOptionsItemSelected(item)
        }
        vm.updateSort(sort)
        render()
        return true
    }

    private fun onDetailResult(result: ActivityResult) {
        val data = result.data
        val car = data?.let { IntentCompat.getParcelableExtra(it, EXTRA_CAR, Car::class.java) }
        if (result.resultCode != RESULT_OK || car == null) {
            toast(R.string.not_booked)
            return
        }
        val days = data.getIntExtra(EXTRA_DAYS, BookingRules.MIN_DAYS)
        val message = when (vm.book(car.id, days)) {
            BookingRules.Result.OK -> R.string.booked
            BookingRules.Result.OVER_LIMIT -> R.string.err_limit_400
            BookingRules.Result.INSUFFICIENT_BALANCE -> R.string.err_insufficient
            BookingRules.Result.ALREADY_RENTED -> R.string.err_already_rented
            BookingRules.Result.INVALID_DAYS -> R.string.not_booked
        }
        toast(message)
        render()
    }

    private fun toast(resId: Int) = Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
}
