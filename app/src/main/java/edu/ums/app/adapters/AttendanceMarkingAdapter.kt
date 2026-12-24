package edu.ums.app.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import edu.ums.app.databinding.ItemAttendanceMarkBinding
import edu.ums.app.models.AttendanceRecord

class AttendanceMarkingAdapter(
    initialItems: List<AttendanceRecord>
) : RecyclerView.Adapter<AttendanceMarkingAdapter.ViewHolder>() {

    private val items = initialItems.toMutableList()

    fun updateList(newItems: List<AttendanceRecord>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun getCurrentRecords(): List<AttendanceRecord> = items.toList()

    inner class ViewHolder(val binding: ItemAttendanceMarkBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceMarkBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val record = items[position]
        with(holder.binding) {
            tvStudentName.text = record.studentName
            tvRegNumber.text = record.registrationNumber
            rgAttendance.setOnCheckedChangeListener(null)
            when (record.status) {
                AttendanceRecord.STATUS_LATE -> rbLate.isChecked = true
                AttendanceRecord.STATUS_ABSENT -> rbAbsent.isChecked = true
                else -> rbPresent.isChecked = true
            }
            rgAttendance.setOnCheckedChangeListener { _, checkedId ->
                val newStatus = when (checkedId) {
                    rbLate.id -> AttendanceRecord.STATUS_LATE
                    rbAbsent.id -> AttendanceRecord.STATUS_ABSENT
                    else -> AttendanceRecord.STATUS_PRESENT
                }
                val idx = holder.bindingAdapterPosition
                if (idx != RecyclerView.NO_POSITION) {
                    items[idx] = items[idx].copy(status = newStatus)
                }
            }
        }
    }

    override fun getItemCount(): Int = items.size
}
