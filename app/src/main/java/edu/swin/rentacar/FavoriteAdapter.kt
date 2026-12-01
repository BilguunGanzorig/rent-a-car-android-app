package edu.swin.rentacar

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.swin.rentacar.model.Car

/** Horizontal list of favourite cars. Data comes from [RentalViewModel.favorites]. */
class FavoriteAdapter(
    private val onClick: (Car) -> Unit
) : ListAdapter<Car, FavoriteAdapter.VH>(DIFF) {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgFav)
        val title: TextView = v.findViewById(R.id.tvFavTitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_favorite, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val car = getItem(position)
        val ctx = holder.itemView.context
        holder.img.setImageResource(car.imageRes)
        holder.title.text = ctx.getString(R.string.car_title_fmt, car.name, car.model)
        holder.itemView.contentDescription = holder.title.text
        holder.itemView.setOnClickListener { onClick(car) }
    }

    /** Car at an adapter position, or null if out of range (used by swipe). */
    fun carAt(position: Int): Car? = currentList.getOrNull(position)

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Car>() {
            override fun areItemsTheSame(a: Car, b: Car) = a.id == b.id
            override fun areContentsTheSame(a: Car, b: Car) = a == b
        }
    }
}
