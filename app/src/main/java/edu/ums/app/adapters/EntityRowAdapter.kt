package edu.ums.app.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.ums.app.R
import edu.ums.app.databinding.ItemEntityRowBinding

data class EntityRowItem(
    val id: String,
    val primary: String,
    val secondary: String,
    val tertiary: String = "",
    val badge: String = "",
    val badgeTone: BadgeTone = BadgeTone.INFO
)

enum class BadgeTone { SUCCESS, WARNING, ERROR, INFO }

fun TextView.applyBadgeTone(tone: BadgeTone) {
    val (bgRes, fgRes) = when (tone) {
        BadgeTone.SUCCESS -> R.color.status_success_bg to R.color.status_success
        BadgeTone.WARNING -> R.color.status_warning_bg to R.color.status_warning
        BadgeTone.ERROR -> R.color.status_error_bg to R.color.status_error
        BadgeTone.INFO -> R.color.status_info_bg to R.color.status_info
    }
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
    setTextColor(ContextCompat.getColor(context, fgRes))
}

class EntityRowAdapter(
    private val onClick: (EntityRowItem) -> Unit,
    private val onLongClick: ((EntityRowItem) -> Unit)? = null
) : ListAdapter<EntityRowItem, EntityRowAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(val binding: ItemEntityRowBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEntityRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvPrimary.text = item.primary
            tvSecondary.text = item.secondary
            tvTertiary.text = item.tertiary
            tvTertiary.visibility = if (item.tertiary.isBlank()) View.GONE else View.VISIBLE
            tvBadge.text = item.badge
            tvBadge.visibility = if (item.badge.isBlank()) View.GONE else View.VISIBLE
            if (item.badge.isNotBlank()) {
                tvBadge.applyBadgeTone(item.badgeTone)
            }
            root.setOnClickListener { onClick(item) }
            root.setOnLongClickListener {
                onLongClick?.invoke(item)
                onLongClick != null
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<EntityRowItem>() {
            override fun areItemsTheSame(oldItem: EntityRowItem, newItem: EntityRowItem) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: EntityRowItem, newItem: EntityRowItem) =
                oldItem == newItem
        }
    }
}
