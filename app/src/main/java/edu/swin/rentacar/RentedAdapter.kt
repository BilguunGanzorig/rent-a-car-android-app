package edu.swin.rentacar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.swin.rentacar.model.Rental

/** "My Rentals" list. Data comes from [RentalViewModel.rentals]. */
class RentedAdapter : ListAdapter<Rental, RentedAdapter.VH>(DIFF) {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgRent)
        val title: TextView = v.findViewById(R.id.tvRentTitle)
        val meta: TextView = v.findViewById(R.id.tvRentMeta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rental, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = getItem(pos)
        val c = r.car
        val res = h.itemView.resources
        h.img.setImageResource(c.imageRes)
        h.title.text = res.getString(R.string.rental_title_fmt, c.name, c.model, c.year)
        h.meta.text = res.getString(
            R.string.rental_meta_fmt,
            res.getQuantityString(R.plurals.days, r.days, r.days),
            r.totalCost
        )
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Rental>() {
            override fun areItemsTheSame(a: Rental, b: Rental) = a.car.id == b.car.id
            override fun areContentsTheSame(a: Rental, b: Rental) = a == b
        }
    }
}
