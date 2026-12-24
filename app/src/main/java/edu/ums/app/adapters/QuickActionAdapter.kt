package edu.ums.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import edu.ums.app.databinding.ItemQuickActionBinding
import edu.ums.app.models.QuickAction

class QuickActionAdapter(
    private val actions: List<QuickAction>,
    private val onClick: (QuickAction) -> Unit
) : RecyclerView.Adapter<QuickActionAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemQuickActionBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemQuickActionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = actions[position]
        with(holder.binding) {
            tvTitle.text = item.title
            tvSubtitle.text = item.subtitle
            ivIcon.setImageResource(item.iconRes)
            ivIcon.setColorFilter(ContextCompat.getColor(root.context, item.accentColorRes))
            root.setOnClickListener { onClick(item) }
        }
    }

    override fun getItemCount(): Int = actions.size
}
