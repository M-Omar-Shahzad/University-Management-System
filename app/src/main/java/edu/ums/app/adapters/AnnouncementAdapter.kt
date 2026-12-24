package edu.ums.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.ums.app.databinding.ItemAnnouncementBinding
import edu.ums.app.models.Announcement
import edu.ums.app.utils.DateTimeUtils

class AnnouncementAdapter(
    private val onLongClick: ((Announcement) -> Unit)? = null
) : ListAdapter<Announcement, AnnouncementAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(val binding: ItemAnnouncementBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAnnouncementBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvTitle.text = item.title
            tvMessage.text = item.message
            tvPriority.text = item.priority
            val tone = when (item.priority) {
                Announcement.PRIORITY_URGENT -> BadgeTone.ERROR
                Announcement.PRIORITY_IMPORTANT -> BadgeTone.WARNING
                else -> BadgeTone.INFO
            }
            tvPriority.applyBadgeTone(tone)
            val audience = if (item.targetAudience == Announcement.AUDIENCE_DEPARTMENT) {
                item.departmentName.ifBlank { "Department" }
            } else {
                item.targetAudience
            }
            tvMeta.text = "By ${item.authorName} • $audience • ${DateTimeUtils.formatDateTime(item.createdAt)}"
            root.setOnLongClickListener {
                onLongClick?.invoke(item)
                onLongClick != null
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Announcement>() {
            override fun areItemsTheSame(oldItem: Announcement, newItem: Announcement) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Announcement, newItem: Announcement) =
                oldItem == newItem
        }
    }
}
