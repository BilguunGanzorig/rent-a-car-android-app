package edu.swin.rentacar

import androidx.lifecycle.SavedStateHandle
import edu.swin.rentacar.data.CarRepository
import edu.swin.rentacar.model.BookingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RentalViewModelTest {

    private val handle = SavedStateHandle()
    private val vm = RentalViewModel(handle)

    private fun visibleIds() = vm.visibleCars.map { it.id }

    @Test
    fun startsWithAllCarsAndFullBalance() {
        assertEquals(CarRepository.cars.map { it.id }, visibleIds())
        assertEquals(BookingRules.STARTING_BALANCE, vm.balance)
        assertEquals("1", vm.currentCar?.id)
    }

    @Test
    fun booking_deductsBalance_hidesCar_andRemovesFavourite() {
        vm.toggleFavorite("1")
        assertEquals(BookingRules.Result.OK, vm.book("1", 2))

        assertEquals(500 - 110, vm.balance)
        assertFalse("1" in visibleIds())
        assertFalse(vm.isFavorite("1"))
        assertEquals(listOf("1"), vm.rentals.map { it.car.id })
        assertEquals("2", vm.currentCar?.id) // next car takes its place
    }

    @Test
    fun bookingSameCarTwice_isRejected() {
        vm.book("1", 1)
        assertEquals(BookingRules.Result.ALREADY_RENTED, vm.book("1", 1))
        assertEquals(500 - 55, vm.balance)
    }

    @Test
    fun bookingOverLimit_changesNothing() {
        assertEquals(BookingRules.Result.OVER_LIMIT, vm.book("5", 5))
        assertEquals(500, vm.balance)
        assertTrue(vm.rentals.isEmpty())
    }

    @Test
    fun cancellingRental_refunds_andRestoresCarInOriginalOrder() {
        vm.book("3", 2)
        val cancelled = vm.cancelRental(0)

        assertEquals("3", cancelled?.car?.id)
        assertEquals(500, vm.balance)
        assertEquals(CarRepository.cars.map { it.id }, visibleIds())
        assertEquals("3", vm.currentCar?.id)
    }

    @Test
    fun cancellingRental_doesNotBypassActiveSearch() {
        vm.book("5", 2) // Tesla
        vm.updateQuery("toyota")
        vm.cancelRental(0)

        assertEquals(listOf("1", "4"), visibleIds())
    }

    @Test
    fun cancelRental_withBadPosition_returnsNull() {
        assertNull(vm.cancelRental(-1))
        assertNull(vm.cancelRental(0))
    }

    @Test
    fun searchAndSort_combine() {
        vm.updateQuery("TOYOTA")
        vm.updateSort(RentalViewModel.Sort.COST)
        assertEquals(listOf("4", "1"), visibleIds()) // Camry 48, Corolla 55

        vm.updateQuery("")
        assertEquals(listOf("4", "2", "1", "3", "5"), visibleIds()) // sort kept after clearing search
    }

    @Test
    fun next_wrapsAround() {
        repeat(CarRepository.cars.size) { vm.next() }
        assertEquals("1", vm.currentCar?.id)
    }

    @Test
    fun focusCar_clearsSearchWhenItHidesTheCar() {
        vm.toggleFavorite("3") // Honda
        vm.updateQuery("toyota")

        assertTrue(vm.focusCar("3"))
        assertEquals("", vm.query)
        assertEquals("3", vm.currentCar?.id)
    }

    @Test
    fun focusCar_onRentedCar_returnsFalse() {
        vm.book("2", 1)
        assertFalse(vm.focusCar("2"))
    }

    @Test
    fun toggleFavorite_addsThenRemoves() {
        assertTrue(vm.toggleFavorite("2"))
        assertEquals(listOf("2"), vm.favorites.map { it.id })
        assertFalse(vm.toggleFavorite("2"))
        assertTrue(vm.favorites.isEmpty())
    }

    @Test
    fun stateIsRestoredFromSavedStateHandle() {
        vm.toggleFavorite("4")
        vm.book("1", 3)
        vm.updateQuery("o")
        vm.updateSort(RentalViewModel.Sort.YEAR)

        // Simulates process death: a new ViewModel built from the same saved state.
        val restored = RentalViewModel(handle)
        assertEquals(vm.balance, restored.balance)
        assertEquals(vm.rentals, restored.rentals)
        assertEquals(vm.favorites, restored.favorites)
        assertEquals(vm.visibleCars, restored.visibleCars)
        assertEquals(vm.currentCar, restored.currentCar)
    }
}
