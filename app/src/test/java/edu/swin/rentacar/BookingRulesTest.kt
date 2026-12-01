package edu.swin.rentacar

import edu.swin.rentacar.data.CarRepository
import edu.swin.rentacar.model.BookingRules
import edu.swin.rentacar.model.BookingRules.Result
import org.junit.Assert.assertEquals
import org.junit.Test

class BookingRulesTest {

    private val corolla = CarRepository.byId("1")!! // 55 cr/day
    private val tesla = CarRepository.byId("5")!!   // 85 cr/day

    @Test
    fun bookingWithinLimitAndBalance_isOk() {
        assertEquals(Result.OK, BookingRules.check(corolla, 7, 500)) // 385
    }

    @Test
    fun bookingOverPerBookingLimit_isRejected() {
        assertEquals(Result.OVER_LIMIT, BookingRules.check(tesla, 5, 500)) // 425
    }

    @Test
    fun mostExpensiveCar_justUnderLimit_isOk() {
        assertEquals(Result.OK, BookingRules.check(tesla, 4, 500)) // 340
    }

    @Test
    fun bookingOverBalance_isRejected() {
        assertEquals(Result.INSUFFICIENT_BALANCE, BookingRules.check(corolla, 3, 100)) // 165
    }

    @Test
    fun daysOutsideRange_areRejected() {
        assertEquals(Result.INVALID_DAYS, BookingRules.check(corolla, 0, 500))
        assertEquals(Result.INVALID_DAYS, BookingRules.check(corolla, 8, 500))
    }
}
