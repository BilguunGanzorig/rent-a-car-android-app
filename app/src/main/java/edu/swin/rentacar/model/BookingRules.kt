package edu.swin.rentacar.model

/** Booking rules shared by the detail screen (validation) and the ViewModel (enforcement). */
object BookingRules {
    const val STARTING_BALANCE = 500
    const val PER_BOOKING_LIMIT = 400
    const val MIN_DAYS = 1
    const val MAX_DAYS = 7

    enum class Result { OK, INVALID_DAYS, OVER_LIMIT, INSUFFICIENT_BALANCE, ALREADY_RENTED }

    fun totalCost(car: Car, days: Int): Int = car.dailyCost * days

    fun check(car: Car, days: Int, balance: Int): Result {
        if (days !in MIN_DAYS..MAX_DAYS) return Result.INVALID_DAYS
        val total = totalCost(car, days)
        return when {
            total > PER_BOOKING_LIMIT -> Result.OVER_LIMIT
            total > balance -> Result.INSUFFICIENT_BALANCE
            else -> Result.OK
        }
    }
}
