package edu.swin.rentacar.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** Parcelable so rentals survive process death via SavedStateHandle. */
@Parcelize
data class Rental(
    val car: Car,
    val days: Int,
    val totalCost: Int
) : Parcelable
