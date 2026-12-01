package edu.swin.rentacar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import edu.swin.rentacar.data.CarRepository
import edu.swin.rentacar.model.BookingRules
import edu.swin.rentacar.model.Car
import edu.swin.rentacar.model.Rental

/**
 * Holds all main-screen state so it survives configuration changes (rotation,
 * dark-mode toggle) and, through [SavedStateHandle], process death.
 *
 * The car catalogue itself is fixed; which cars are available is derived from
 * the active rentals, and which are visible from the search query and sort order.
 */
class RentalViewModel(private val state: SavedStateHandle) : ViewModel() {

    enum class Sort { NONE, RATING, YEAR, COST }

    var balance: Int
        get() = state[KEY_BALANCE] ?: BookingRules.STARTING_BALANCE
        private set(value) { state[KEY_BALANCE] = value }

    /** Newest rental first. */
    val rentals: List<Rental>
        get() = state.get<ArrayList<Rental>>(KEY_RENTALS).orEmpty()

    var query: String
        get() = state[KEY_QUERY] ?: ""
        private set(value) { state[KEY_QUERY] = value }

    var sort: Sort
        get() = state.get<String>(KEY_SORT)?.let { Sort.valueOf(it) } ?: Sort.NONE
        private set(value) { state[KEY_SORT] = value.name }

    private var index: Int
        get() = state[KEY_INDEX] ?: 0
        set(value) { state[KEY_INDEX] = value }

    private val favoriteIds: List<String>
        get() = state.get<ArrayList<String>>(KEY_FAVORITES).orEmpty()

    // ---- Derived state ----

    /** Cars not currently rented, filtered by [query] and ordered by [sort]. */
    val visibleCars: List<Car>
        get() {
            val rentedIds = rentals.mapTo(HashSet()) { it.car.id }
            val q = query.trim().lowercase()
            val filtered = CarRepository.cars.filter { car ->
                car.id !in rentedIds && (q.isEmpty() ||
                    car.name.lowercase().contains(q) || car.model.lowercase().contains(q))
            }
            return when (sort) {
                Sort.NONE -> filtered
                Sort.RATING -> filtered.sortedByDescending { it.rating }
                Sort.YEAR -> filtered.sortedByDescending { it.year }
                Sort.COST -> filtered.sortedBy { it.dailyCost }
            }
        }

    val currentCar: Car?
        get() {
            val cars = visibleCars
            if (cars.isEmpty()) return null
            return cars[index.coerceIn(0, cars.lastIndex)]
        }

    val favorites: List<Car>
        get() = favoriteIds.mapNotNull { CarRepository.byId(it) }

    fun isFavorite(carId: String): Boolean = carId in favoriteIds

    // ---- Browsing ----

    fun next() {
        val size = visibleCars.size
        if (size == 0) return
        index = (index.coerceIn(0, size - 1) + 1) % size
    }

    fun updateQuery(newQuery: String) {
        if (newQuery == query) return
        query = newQuery
        index = 0
    }

    fun updateSort(newSort: Sort) {
        sort = newSort
        index = 0
    }

    /**
     * Shows [carId] on the card. If the current search hides it, the search is cleared
     * so the car can be shown. Returns false if the car isn't available (e.g. rented).
     */
    fun focusCar(carId: String): Boolean {
        var pos = visibleCars.indexOfFirst { it.id == carId }
        if (pos < 0 && query.isNotEmpty()) {
            query = ""
            pos = visibleCars.indexOfFirst { it.id == carId }
        }
        if (pos < 0) return false
        index = pos
        return true
    }

    // ---- Favourites ----

    /** Returns true if the car is now a favourite, false if it was removed. */
    fun toggleFavorite(carId: String): Boolean {
        val ids = ArrayList(favoriteIds)
        val added = if (carId in ids) { ids.remove(carId); false } else { ids.add(carId); true }
        state[KEY_FAVORITES] = ids
        return added
    }

    fun removeFavorite(carId: String) {
        state[KEY_FAVORITES] = ArrayList(favoriteIds - carId)
    }

    // ---- Rentals ----

    fun book(carId: String, days: Int): BookingRules.Result {
        val car = CarRepository.byId(carId) ?: return BookingRules.Result.ALREADY_RENTED
        if (rentals.any { it.car.id == carId }) return BookingRules.Result.ALREADY_RENTED

        val result = BookingRules.check(car, days, balance)
        if (result != BookingRules.Result.OK) return result

        val total = BookingRules.totalCost(car, days)
        balance -= total
        state[KEY_RENTALS] = ArrayList(listOf(Rental(car, days, total)) + rentals)
        removeFavorite(carId)
        // Keep the same slot, which now holds the next car; wrap if the last car was booked.
        val size = visibleCars.size
        index = if (size == 0) 0 else index % size
        return BookingRules.Result.OK
    }

    /** Cancels the rental at [position] and refunds it. Returns the cancelled rental. */
    fun cancelRental(position: Int): Rental? {
        val current = rentals
        val rental = current.getOrNull(position) ?: return null
        state[KEY_RENTALS] = ArrayList(current.filterIndexed { i, _ -> i != position })
        balance += rental.totalCost

        // Show the returned car if the current search/sort includes it.
        val pos = visibleCars.indexOfFirst { it.id == rental.car.id }
        if (pos >= 0) index = pos
        return rental
    }

    private companion object {
        const val KEY_BALANCE = "balance"
        const val KEY_RENTALS = "rentals"
        const val KEY_QUERY = "query"
        const val KEY_SORT = "sort"
        const val KEY_INDEX = "index"
        const val KEY_FAVORITES = "favorites"
    }
}
